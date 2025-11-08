package com.example.eduappocr.core


import android.util.Base64
import android.util.Log
import com.example.eduappocr.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class CloudflareAI {

    companion object {
        private const val MODEL = "@cf/meta/llama-3.2-11b-vision-instruct"
        private const val API_BASE_URL = "https://api.cloudflare.com/client/v4/accounts/"
        private const val TAG = "CloudflareAI"
    }

    private val authToken = BuildConfig.CLOUDFLARE_AI_TOKEN
    private val accountId = BuildConfig.CLOUDFLARE_ACCOUNT_ID
    private val apiUrl = "${API_BASE_URL}${accountId}/ai/run/${MODEL}"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun extractTextFromImage(imagePath: String, prompt: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                // Basic config validation
                if (authToken.isBlank() || accountId.isBlank()) {
                    Log.e(TAG, "Missing Cloudflare AI token or account id in BuildConfig")
                    return@withContext null
                }

                val imageFile = File(imagePath)
                if (!imageFile.exists()) {
                    Log.e(TAG, "Image file not found at: $imagePath")
                    return@withContext null
                }

                val imageBytes = imageFile.readBytes()
                val imageBase64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

                // Build a payload that is more likely to match vision endpoints:
                // provide the prompt as "input" and include an images array containing base64.
                val imagesArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("data", imageBase64)
                        put("mime", "image/jpeg")
                        // put additional metadata if needed
                    })
                }

                val payload = JSONObject().apply {
                    put("input", prompt)
                    put("images", imagesArray)
                }

                val requestBody = payload.toString().toRequestBody("application/json".toMediaType())

                val request = Request.Builder()
                    .url(apiUrl)
                    .addHeader("Authorization", "Bearer $authToken")
                    .addHeader("Content-Type", "application/json")
                    .post(requestBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    Log.d(TAG, "Response status code: ${response.code}")

                    // Read body once
                    val bodyStr = response.body?.string().orEmpty()
                    Log.d(TAG, "Response body: $bodyStr")

                    if (!response.isSuccessful) {
                        Log.e(TAG, "API call failed with status: ${response.code}")
                        return@withContext null
                    }

                    if (bodyStr.isBlank()) {
                        Log.e(TAG, "Empty response body")
                        return@withContext null
                    }

                    val jsonResponse = JSONObject(bodyStr)

                    // Common Cloudflare pattern: check success boolean
                    val success = jsonResponse.optBoolean("success", false)
                    if (!success && !jsonResponse.has("result") && !jsonResponse.has("outputs")) {
                        Log.e(TAG, "API returned success=false or no result/outputs")
                        return@withContext null
                    }

                    // Try to extract text from multiple possible locations
                    // 1) result object with various fields
                    jsonResponse.optJSONObject("result")?.let { resultObj ->
                        val candidates = listOf("response", "content", "text", "description", "output_text")
                        for (key in candidates) {
                            val v = resultObj.optString(key, null)
                            if (!v.isNullOrBlank()) return@withContext v
                        }
                        // sometimes result may contain nested outputs
                        resultObj.optJSONArray("outputs")?.let { outs ->
                            if (outs.length() > 0) {
                                val first = outs.optJSONObject(0)
                                first?.optString("text")?.takeIf { it.isNotBlank() }?.let { return@withContext it }
                                first?.optString("content")?.takeIf { it.isNotBlank() }?.let { return@withContext it }
                            }
                        }
                    }

                    // 2) top-level outputs array
                    jsonResponse.optJSONArray("outputs")?.let { outputs ->
                        if (outputs.length() > 0) {
                            val first = outputs.optJSONObject(0)
                            first?.optString("text")?.takeIf { it.isNotBlank() }?.let { return@withContext it }
                            first?.optString("content")?.takeIf { it.isNotBlank() }?.let { return@withContext it }
                        }
                    }

                    // 3) some endpoints return a top-level "result" string
                    jsonResponse.optString("result", null)?.takeIf { it.isNotBlank() }?.let { return@withContext it }

                    // 4) fallback to common single-field keys
                    val fallbackCandidates = listOf("response", "content", "text", "description")
                    for (k in fallbackCandidates) {
                        jsonResponse.optString(k, null)?.takeIf { it.isNotBlank() }?.let { return@withContext it }
                    }

                    // If nothing extracted, return the whole response for debugging
                    Log.d(TAG, "Could not extract a specific field from response, returning raw result")
                    return@withContext bodyStr
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in extractTextFromImage", e)
                return@withContext null
            }
        }
    }
}
