package com.mecburiders.data.remote

import android.util.Base64
import com.mecburiders.data.local.entity.QuestionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    private val fallbackModels = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite"
    )

    suspend fun generateQuestionsFromPdfChunk(
        apiKey: String,
        preferredModel: String,
        pdfBytes: ByteArray,
        sourceKey: String,
        topicName: String,
        chunkStartPage: Int,
        chunkEndPage: Int,
        targetCount: Int,
        onStatus: (String) -> Unit = {}
    ): List<QuestionEntity> = withContext(Dispatchers.IO) {
        // 1. Önce Gemini File API'ye yükle (büyük fotoğraflı slayt PDF'lerinde Base64 şişmesini önler)
        var uploadedFileName: String? = null
        var uploadedFileUri: String? = null
        try {
            val uploaded = uploadPdfToFileApi(apiKey, pdfBytes)
            uploadedFileName = uploaded.first
            uploadedFileUri = uploaded.second
            waitForFileActive(apiKey, uploadedFileName)
        } catch (_: Exception) {
            // File API başarısız olursa ve blok 14 MB altındaysa inline_data ile devam et
            if (pdfBytes.size > 14 * 1024 * 1024) {
                throw IllegalStateException("PDF bölümü çok büyük ve File API'ye yüklenemedi.")
            }
        }

        val modelsToTry = buildList {
            val cleanPreferred = preferredModel.trim()
            if (cleanPreferred.isNotEmpty()) add(cleanPreferred)
            fallbackModels.forEach { if (!contains(it)) add(it) }
        }

        var lastError: Exception? = null
        try {
            for ((idx, modelName) in modelsToTry.withIndex()) {
                try {
                    if (idx > 0) {
                        onStatus("Yoğunluk nedeniyle yedek modele geçiliyor ($modelName)...")
                        delay(1200L)
                    }
                    return@withContext callGenerateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        fileUri = uploadedFileUri,
                        inlinePdfBytes = if (uploadedFileUri == null) pdfBytes else null,
                        sourceKey = sourceKey,
                        topicName = topicName,
                        chunkStartPage = chunkStartPage,
                        chunkEndPage = chunkEndPage,
                        targetCount = targetCount
                    )
                } catch (e: Exception) {
                    lastError = e
                    val msg = e.message.orEmpty().lowercase()
                    val isRetryable = e is IOException ||
                        msg.contains("high demand") ||
                        msg.contains("overloaded") ||
                        msg.contains("timeout") ||
                        msg.contains("timed out") ||
                        msg.contains("unavailable") ||
                        msg.contains("429") ||
                        msg.contains("500") ||
                        msg.contains("503") ||
                        msg.contains("not found") ||
                        msg.contains("404")
                    if (!isRetryable) throw e
                }
            }
            throw lastError ?: IllegalStateException("Tüm Gemini modellerinde istek başarısız oldu.")
        } finally {
            uploadedFileName?.let { deleteFileQuietly(apiKey, it) }
        }
    }

    private fun uploadPdfToFileApi(apiKey: String, pdfBytes: ByteArray): Pair<String, String> {
        val url = "https://generativelanguage.googleapis.com/upload/v1beta/files?uploadType=media&key=$apiKey"
        val body = pdfBytes.toRequestBody("application/pdf".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("File API yükleme hatası: HTTP ${response.code}")
            }
            val fileObj = JSONObject(text).optJSONObject("file") ?: JSONObject(text)
            val name = fileObj.optString("name")
            val uri = fileObj.optString("uri")
            if (name.isBlank() || uri.isBlank()) {
                throw IllegalStateException("File API geçersiz yanıt döndü.")
            }
            return name to uri
        }
    }

    private suspend fun waitForFileActive(apiKey: String, fileName: String) {
        repeat(20) {
            val url = "https://generativelanguage.googleapis.com/v1beta/$fileName?key=$apiKey"
            val req = Request.Builder().url(url).get().build()
            val state = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                val obj = JSONObject(resp.body?.string().orEmpty())
                obj.optString("state", "ACTIVE")
            }
            if (state == "ACTIVE") return
            if (state == "FAILED") throw IllegalStateException("PDF sunucuda işlenemedi.")
            delay(1500L)
        }
    }

    private fun deleteFileQuietly(apiKey: String, fileName: String) {
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/$fileName?key=$apiKey"
            val req = Request.Builder().url(url).delete().build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {
        }
    }

    private fun callGenerateContent(
        apiKey: String,
        modelName: String,
        fileUri: String?,
        inlinePdfBytes: ByteArray?,
        sourceKey: String,
        topicName: String,
        chunkStartPage: Int,
        chunkEndPage: Int,
        targetCount: Int
    ): List<QuestionEntity> {
        val systemInstruction = """
            Sen NotebookLM mantığıyla çalışan, yalnızca yüklenen ders slaytı PDF'ine %100 sadık kalan bir tıp fakültesi doğrulama sınavı uzmanısın.
            Bu PDF çoğunlukla slayt fotoğrafları, metin kutuları, oklarla gösterilmiş şemalar ve karşılaştırma tablolarından oluşur.

            KESİN KURALLAR:
            1. ÖNCE KANIT, SONRA SORU: Her soru için önce 'sourceSnippet' alanına slayttaki başlığı, metin kutusunu, şema etiketini veya tablo bilgisini kısa ve somut biçimde yaz. Ardından soruyu ve doğru cevabı YALNIZCA bu kanıttan üret.
            2. DIŞ BİLGİ YASAK: Slaytta açıkça yer almayan genel ders kitabı tanımlarını veya dış tıbbi bilgileri ASLA sorma.
            3. SLAYT GÖRSELLERİNE ODAKLAN: Fotoğrafların içindeki metin kutularını, vurgulanmış/renkli ifadeleri, ok yönlerini, mekanizma şemalarını ve karşılaştırma tablolarını önceliklendir.
            4. YORUM VE KARŞILAŞTIRMA: Kuru ezberden ziyade slayttaki iki kavramın farkı, neden-sonuç ilişkisi veya şemadaki/tablodaki bilginin yorumu üzerine sorular kur.
            5. TAM KAPSAMA: Soruları ekteki belgenin tüm sayfalarına ($chunkStartPage-$chunkEndPage) dengeli dağıt; sadece ilk birkaç sayfaya yığma.
            6. DİL VE FORMAT: Soru dili Türkçe; tıbbi terimler (Latince/İngilizce/Türkçe) slayttaki haliyle korunsun. Her soru tam 4 şıklı (options dizisinde 4 eleman) ve tek doğru cevaplı (correctIndex: 0..3) olsun.
            7. SAYFA NUMARASI: 'sourcePageNumber' alanı orijinal belgedeki gerçek sayfa numarası olsun (ekli 1. sayfa = orijinal $chunkStartPage. sayfa, son sayfa = $chunkEndPage. sayfa).
            8. Tam olarak $targetCount adet birbirinden farklı soru üret.
        """.trimIndent()

        val userPrompt = "Konu: $topicName. Bu ekli PDF bölümü orijinal belgenin $chunkStartPage ile $chunkEndPage arasındaki sayfalarını içerir. Tüm sayfaları (fotoğraflar ve metin kutuları dahil) tarayarak tam $targetCount adet kanıta dayalı çoktan seçmeli soru üret."

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                put("questions", JSONObject().apply {
                    put("type", "ARRAY")
                    put("items", JSONObject().apply {
                        put("type", "OBJECT")
                        put("properties", JSONObject().apply {
                            put("sourcePageNumber", JSONObject().put("type", "INTEGER"))
                            put("sourceSnippet", JSONObject().put("type", "STRING"))
                            put("questionText", JSONObject().put("type", "STRING"))
                            put("options", JSONObject().apply {
                                put("type", "ARRAY")
                                put("items", JSONObject().put("type", "STRING"))
                            })
                            put("correctIndex", JSONObject().put("type", "INTEGER"))
                        })
                        put(
                            "required",
                            JSONArray(listOf("sourcePageNumber", "sourceSnippet", "questionText", "options", "correctIndex"))
                        )
                    })
                })
            })
            put("required", JSONArray(listOf("questions")))
        }

        val pdfPart = JSONObject().apply {
            if (fileUri != null) {
                put("file_data", JSONObject().apply {
                    put("mime_type", "application/pdf")
                    put("file_uri", fileUri)
                })
            } else if (inlinePdfBytes != null) {
                put("inline_data", JSONObject().apply {
                    put("mime_type", "application/pdf")
                    put("data", Base64.encodeToString(inlinePdfBytes, Base64.NO_WRAP))
                })
            }
        }

        val requestJson = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(pdfPart)
                    put(JSONObject().put("text", userPrompt))
                })
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.25)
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

        return client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = try {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                } catch (_: Exception) {
                    null
                } ?: "HTTP ${response.code}"
                throw IllegalStateException("Gemini API hatası ($modelName): $errMsg")
            }

            parseQuestions(
                responseText = responseText,
                sourceKey = sourceKey,
                chunkStartPage = chunkStartPage,
                chunkEndPage = chunkEndPage
            )
        }
    }

    private fun parseQuestions(
        responseText: String,
        sourceKey: String,
        chunkStartPage: Int,
        chunkEndPage: Int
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
            val snippet = item.optString("sourceSnippet").trim()
            val opts = item.optJSONArray("options") ?: continue
            if (qText.isEmpty() || opts.length() < 4) continue

            val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, 3)
            val rawPage = item.optInt("sourcePageNumber", chunkStartPage)
            val safePage = rawPage.coerceIn(chunkStartPage, chunkEndPage.coerceAtLeast(chunkStartPage))

            result.add(
                QuestionEntity(
                    sourceKey = sourceKey,
                    questionText = qText,
                    optionA = opts.optString(0).trim(),
                    optionB = opts.optString(1).trim(),
                    optionC = opts.optString(2).trim(),
                    optionD = opts.optString(3).trim(),
                    correctIndex = correctIdx,
                    sourcePageNumber = safePage,
                    sourceSnippet = snippet
                )
            )
        }

        if (result.isEmpty()) {
            throw IllegalStateException("Geçerli soru üretilemedi.")
        }
        return result
    }
}
