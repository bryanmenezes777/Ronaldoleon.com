package com.bryan.ia

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object App { lateinit var voice: Voice }

object Settings {
    private lateinit var sp: SharedPreferences
    fun init(c: Context) { sp = c.getSharedPreferences("bryan", Context.MODE_PRIVATE) }
    var baseUrl: String
        get() = sp.getString("base", "") ?: ""
        set(v) { sp.edit().putString("base", v.trim()).apply() }
    var apiKey: String
        get() = sp.getString("key", "") ?: ""
        set(v) { sp.edit().putString("key", v.trim()).apply() }
    var model: String
        get() = sp.getString("model", "auto") ?: "auto"
        set(v) { sp.edit().putString("model", v.trim()).apply() }
    var persona: String
        get() = sp.getString("persona", DEFAULT_PERSONA) ?: DEFAULT_PERSONA
        set(v) { sp.edit().putString("persona", v).apply() }
    var autoSpeak: Boolean
        get() = sp.getBoolean("speak", true)
        set(v) { sp.edit().putBoolean("speak", v).apply() }
    var pitch: Float
        get() = sp.getFloat("pitch", 1.0f)
        set(v) { sp.edit().putFloat("pitch", v).apply() }
    var rate: Float
        get() = sp.getFloat("rate", 1.0f)
        set(v) { sp.edit().putFloat("rate", v).apply() }
    var voiceMode: String
        get() = sp.getString("vmode", "api") ?: "api"
        set(v) { sp.edit().putString("vmode", v).apply() }
    var imageModel: String
        get() = sp.getString("imodel", "auto") ?: "auto"
        set(v) { sp.edit().putString("imodel", v.trim()).apply() }
    var apiVoice: String
        get() = sp.getString("avoice", "") ?: ""
        set(v) { sp.edit().putString("avoice", v.trim()).apply() }
    var ttsModel: String
        get() = sp.getString("tmodel", "auto") ?: "auto"
        set(v) { sp.edit().putString("tmodel", v.trim()).apply() }

    var notes: String
        get() = sp.getString("notes", "") ?: ""
        set(v) { sp.edit().putString("notes", v).apply() }
    var tasks: String
        get() = sp.getString("tasks", "") ?: ""
        set(v) { sp.edit().putString("tasks", v).apply() }
    var city: String
        get() = sp.getString("city", "São Paulo") ?: "São Paulo"
        set(v) { sp.edit().putString("city", v.trim()).apply() }

    const val DEFAULT_PERSONA =
        "Você é o Bryan IA, um assistente brasileiro simpático, direto e bem-humorado. " +
        "Responda sempre em português do Brasil."
}

data class Msg(val role: String, val text: String, val imageB64: String? = null)

object Http {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).header("User-Agent", "BryanIA/1.0").build())
            .execute().use { it.body?.string() ?: "" }
    }
}

object Brain {
    val msgs = mutableStateListOf<Msg>()
    var busy by mutableStateOf(false)

    /** Conversa normal: entra no histórico do chat. */
    suspend fun ask(user: String, imageB64: String? = null, short: Boolean = false): String {
        msgs.add(Msg("user", user, imageB64))
        busy = true
        return try {
            val reply = try {
                chat(msgs.takeLast(20).toList(), short)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Erro: ${e.message}. Confira URL, chave e modelo em Ajustes."
            }
            msgs.add(Msg("assistant", reply))
            reply
        } finally {
            busy = false
        }
    }

    /** Pergunta avulsa (tradutor, resumo, etc.): não suja o histórico do chat. */
    suspend fun oneShot(user: String, short: Boolean = false): String = try {
        chat(listOf(Msg("user", user)), short)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "Erro: ${e.message}. Confira URL, chave e modelo em Ajustes."
    }

    private suspend fun chat(recent: List<Msg>, short: Boolean): String = withContext(Dispatchers.IO) {
        if (Settings.baseUrl.isBlank()) error("URL da API não configurada")
        val arr = JSONArray()
        val sys = Settings.persona + if (short) " Esta é uma ligação por voz: responda em no máximo 2 frases curtas, sem listas nem markdown." else ""
        arr.put(JSONObject().put("role", "system").put("content", sys))
        recent.forEachIndexed { i, m ->
            val o = JSONObject().put("role", m.role)
            if (m.imageB64 != null && i == recent.lastIndex) {
                val parts = JSONArray()
                parts.put(JSONObject().put("type", "text").put("text", m.text))
                parts.put(JSONObject().put("type", "image_url").put("image_url",
                    JSONObject().put("url", "data:image/jpeg;base64,${m.imageB64}")))
                o.put("content", parts)
            } else o.put("content", m.text)
            arr.put(o)
        }
        val body = JSONObject().put("model", Settings.model).put("messages", arr).toString()
        val req = Request.Builder()
            .url(Settings.baseUrl.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer ${Settings.apiKey}")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        Http.client.newCall(req).execute().use { r ->
            val txt = r.body?.string() ?: ""
            if (!r.isSuccessful) error("HTTP ${r.code}: ${txt.take(200)}")
            JSONObject(txt).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        }
    }
}
