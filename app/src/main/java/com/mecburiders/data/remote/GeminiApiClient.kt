package com.mecburiders.data.remote

import android.util.Base64
import com.mecburiders.data.local.entity.QuestionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generateQuestionsFromPdf(
        apiKey: String,
        modelName: String,
        pdfBytes: ByteArray,
        sourceKey: String,
        topicName: String,
        originalStartPage: Int,
        originalEndPage: Int,
        targetCount: Int = 16
    ): List<QuestionEntity> = withContext(Dispatchers.IO) {
        val base64Pdf = Base64.encodeToString(pdfBytes, Base64.NO_WRAP)

        val systemInstruction = """
            Sen NotebookLM mantığıyla çalışan, yalnızca yüklenen kaynak PDF'e %100 sadık kalan bir tıp fakültesi sınav asistanısın.
            KURALLAR:
            1. Soruları ve doğru cevapları SADECE ekteki PDF sayfalarındaki metin, şema, görsel ve tablolardan üret. Kendi dış bilgini ASLA kullanma.
            2. Ezberden çok kavramsal yorum, karşılaştırma ve klinik/fizyolojik mantık soruları yaz ("X ile Y arasındaki temel fark nedir?", "Tabloya göre hangisi...?" gibi).
            3. Soru dili Türkçe olsun; tıbbi terimler (Latince/İngilizce/Türkçe) PDF notlarındaki haliyle korunsun.
            4. Her soru tam 4 şıklı (options dizisinde 4 eleman) ve tek doğru cevaplı (correctIndex: 0..3) olsun.
            5. sourcePageNumber alanı, ekteki PDF'in 1'den başlayan sayfa indeksi değil, orijinal belgedeki gerçek sayfa numarası olsun (ekli sayfalar orijinal belgenin $originalStartPage ile $originalEndPage arasındaki sayfalarıdır; yani ekteki 1. sayfa = $originalStartPage).
            6. Tam olarak $targetCount adet birbirinden farklı soru üret.
        """.trimIndent()

        val userPrompt = "Konu: $topicName. Orijinal sayfa aralığı: $originalStartPage-$originalEndPage. Sadece bu belgeden $targetCount adet çoktan seçmeli doğrulama sorusu üret."

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                put("questions", JSONObject().apply {
                    put("type", "ARRAY")
                    put("items", JSONObject().apply {
                        put("type", "OBJECT")
                        put("properties", JSONObject().apply {
                            put("questionText", JSONObject().put("type", "STRING"))
                            put("options", JSONObject().apply {
                                put("type", "ARRAY")
                                put("items", JSONObject().put("type", "STRING"))
                            })
                            put("correctIndex", JSONObject().put("type", "INTEGER"))
                            put("sourcePageNumber", JSONObject().put("type", "INTEGER"))
                        })
                        put("required", JSONArray(listOf("questionText", "options", "correctIndex", "sourcePageNumber")))
                    })
                })
            })
            put("required", JSONArray(listOf("questions")))
        }

        val requestJson = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("inline_data", JSONObject().apply {
                            put("mime_type", "application/pdf")
                            put("data", base64Pdf)
                        })
                    })
                    put(JSONObject().put("text", userPrompt))
                })
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.3)
                put("responseMimeType", "application/json")
                put("responseSchema", responseSchema)
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
        val body = requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = try {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                } catch (_: Exception) {
                    null
                } ?: "HTTP ${response.code}"
                throw IllegalStateException("Gemini API hatası: $errMsg")
            }

            parseQuestions(
                responseText = responseText,
                sourceKey = sourceKey,
                originalStartPage = originalStartPage,
                originalEndPage = originalEndPage
            )
        }
    }

    private fun parseQuestions(
        responseText: String,
        sourceKey: String,
        originalStartPage: Int,
        originalEndPage: Int
    ): List<QuestionEntity> {
        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Gemini yanıtında soru bulunamadı.")
        val firstCandidate = candidates.optJSONObject(0)
            ?: throw IllegalStateException("Gemini boş yanıt döndü.")
        val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
            ?: throw IllegalStateException("Gemini içerik parçası boş.")
        val rawJsonText = parts.optJSONObject(0)?.optString("text").orEmpty().trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val payload = JSONObject(rawJsonText)
        val arr = payload.optJSONArray("questions")
            ?: throw IllegalStateException("Soru listesi çözümlenemedi.")

        val result = mutableListOf<QuestionEntity>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val qText = item.optString("questionText").trim()
            val opts = item.optJSONArray("options") ?: continue
            if (qText.isEmpty() || opts.length() < 4) continue

            val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, 3)
            val rawPage = item.optInt("sourcePageNumber", originalStartPage)
            val safePage = rawPage.coerceIn(originalStartPage, originalEndPage.coerceAtLeast(originalStartPage))

            result.add(
                QuestionEntity(
                    sourceKey = sourceKey,
                    questionText = qText,
                    optionA = opts.optString(0).trim(),
                    optionB = opts.optString(1).trim(),
                    optionC = opts.optString(2).trim(),
                    optionD = opts.optString(3).trim(),
                    correctIndex = correctIdx,
                    sourcePageNumber = safePage
                )
            )
        }

        if (result.isEmpty()) {
            throw IllegalStateException("Geçerli soru üretilemedi.")
        }
        return result
    }
}
