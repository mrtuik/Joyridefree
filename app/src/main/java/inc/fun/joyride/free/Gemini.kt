package inc.`fun`.joyride.free

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Blocking client for the Gemini API free tier. Call off the main thread. */
internal object Gemini {
    class Failed(val status: Int, message: String) : IOException(message)

    fun generate(key: String, model: String, system: String, prompt: String, jpeg: String?): String {
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        if (jpeg != null) parts.put(JSONObject().put("inlineData",
            JSONObject().put("mimeType", "image/jpeg").put("data", jpeg)))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        val request = url.openConnection() as HttpsURLConnection
        try {
            request.instanceFollowRedirects = false
            request.connectTimeout = 15000
            request.readTimeout = 60000
            request.requestMethod = "POST"
            request.doOutput = true
            request.setRequestProperty("Content-Type", "application/json")
            request.setRequestProperty("x-goog-api-key", key)
            request.outputStream.use { it.write(body.toString().toByteArray()) }
            val status = request.responseCode
            if (status != 200) {
                val text = request.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val message = runCatching { JSONObject(text).getJSONObject("error").getString("message") }
                    .getOrDefault("request failed")
                throw Failed(status, message.take(200))
            }
            val result = JSONObject(request.inputStream.bufferedReader().use { it.readText() })
            val out = result.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
            val answer = StringBuilder()
            for (i in 0 until out.length()) {
                val part = out.getJSONObject(i)
                if (!part.optBoolean("thought")) answer.append(part.optString("text"))
            }
            return answer.toString()
        } finally {
            request.disconnect()
        }
    }
}
