package com.bryan.ia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private fun postJson(path: String, body: JSONObject): Request {
    if (Settings.baseUrl.isBlank()) error("URL da API não configurada")
    return Request.Builder()
        .url(Settings.baseUrl.trimEnd('/') + path)
        .header("Authorization", "Bearer ${Settings.apiKey}")
        .post(body.toString().toRequestBody("application/json".toMediaType()))
        .build()
}

/** Voz da própria API: POST /v1/audio/speech (freeLLMAPI). */
object ApiTts {
    suspend fun synth(text: String): ByteArray = withContext(Dispatchers.IO) {
        val body = JSONObject().put("model", Settings.ttsModel).put("input", text)
            .put("response_format", "mp3")
        if (Settings.apiVoice.isNotBlank()) body.put("voice", Settings.apiVoice)
        Http.client.newCall(postJson("/audio/speech", body)).execute().use { r ->
            if (!r.isSuccessful) error("Voz HTTP ${r.code}: ${(r.body?.string() ?: "").take(160)}")
            val b = r.body?.bytes() ?: ByteArray(0)
            if (b.isEmpty()) error("Voz vazia")
            b
        }
    }
}

/** Imagem da própria API: POST /v1/images/generations (freeLLMAPI). */
object ImageApi {
    suspend fun generate(prompt: String): Bitmap = withContext(Dispatchers.IO) {
        val body = JSONObject().put("model", Settings.imageModel).put("prompt", prompt)
            .put("n", 1).put("response_format", "b64_json")
        val txt = Http.client.newCall(postJson("/images/generations", body)).execute().use { r ->
            val t = r.body?.string() ?: ""
            if (!r.isSuccessful) error("Imagem HTTP ${r.code}: ${t.take(160)}")
            t
        }
        val item = JSONObject(txt).getJSONArray("data").getJSONObject(0)
        val bytes: ByteArray =
            if (item.has("b64_json") && !item.isNull("b64_json")) {
                Base64.decode(item.getString("b64_json"), Base64.DEFAULT)
            } else {
                val u = item.getString("url")
                if (u.startsWith("data:")) Base64.decode(u.substringAfter("base64,"), Base64.DEFAULT)
                else Http.client.newCall(Request.Builder().url(u).build()).execute().use { it.body?.bytes() ?: ByteArray(0) }
            }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("Imagem inválida")
    }
}
