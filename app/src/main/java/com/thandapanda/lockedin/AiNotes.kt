package com.thandapanda.lockedin

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiNotes {
    // Short coach-style chat call. Run on a background thread.
    fun ask(key: String, system: String, user: String): Result<String> = runCatching {
        val body = JSONObject()
            .put("model", "claude-sonnet-5-5")
            .put("max_tokens", 700)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
        val conn = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("x-api-key", key)
        conn.setRequestProperty("anthropic-version", "2023-06-01")
        conn.setRequestProperty("content-type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 20_000
        conn.readTimeout = 60_000
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) error("API error $code: ${text.take(200)}")
        JSONObject(text).getJSONArray("content").getJSONObject(0).getString("text").trim()
    }

    // Calls the Anthropic Messages API with the key pasted in the Notes screen. Run on a background thread.
    fun generate(key: String, subject: String, chapter: String): Result<String> = runCatching {
        val prompt = """
            You are a friendly Class 10 teacher. Write SHORT revision notes for the chapter "$chapter" (subject: $subject).
            Output ONLY an HTML fragment (no <html>, <head> or <body> tags, no markdown, no code fences).
            Use <h2> for headings, <ul><li> for points and <b> for key terms.
            Include: key definitions, important formulas or dates, and 3 likely board-exam questions.
            Include exactly ONE simple inline <svg> diagram (viewBox="0 0 400 260", transparent background,
            strokes #FFFFFF, secondary strokes #9AA0AA, text fill #FFFFFF, font-size 14) that explains the core idea.
            No scripts and no external resources. Keep it concise - students will read this on a phone.
        """.trimIndent()

        val body = JSONObject()
            .put("model", "claude-sonnet-5-5")
            .put("max_tokens", 2500)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))

        val conn = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("x-api-key", key)
        conn.setRequestProperty("anthropic-version", "2023-06-01")
        conn.setRequestProperty("content-type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 20_000
        conn.readTimeout = 90_000
        conn.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) error("API error $code: ${text.take(200)}")

        JSONObject(text).getJSONArray("content").getJSONObject(0).getString("text")
            .removePrefix("```html").removePrefix("```").removeSuffix("```").trim()
    }
}
