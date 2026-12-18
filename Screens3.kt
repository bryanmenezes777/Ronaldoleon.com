package com.bryan.ia

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(compact: Boolean = false) {
    var base by remember { mutableStateOf(Settings.baseUrl) }
    var key by remember { mutableStateOf(Settings.apiKey) }
    var model by remember { mutableStateOf(Settings.model) }
    var imgModel by remember { mutableStateOf(Settings.imageModel) }
    var persona by remember { mutableStateOf(Settings.persona) }
    var speak by remember { mutableStateOf(Settings.autoSpeak) }
    var pitch by remember { mutableStateOf(Settings.pitch) }
    var rate by remember { mutableStateOf(Settings.rate) }
    var mode by remember { mutableStateOf(Settings.voiceMode) }
    var apiVoice by remember { mutableStateOf(Settings.apiVoice) }
    var ttsModel by remember { mutableStateOf(Settings.ttsModel) }
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding()).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ajustes", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("freeLLMAPI (uma chave só para tudo)", color = Color.White.copy(0.7f))
        GlassField(base, { base = it; Settings.baseUrl = it }, "URL base, ex: http://192.168.0.10:3001/v1", Modifier.fillMaxWidth(), true)
        GlassField(key, { key = it; Settings.apiKey = it }, "Chave unificada (freellmapi-...)", Modifier.fillMaxWidth(), true)
        GlassField(model, { model = it; Settings.model = it }, "Modelo de chat (ex: auto)", Modifier.fillMaxWidth(), true)
        GlassField(imgModel, { imgModel = it; Settings.imageModel = it }, "Modelo de imagem (ex: auto)", Modifier.fillMaxWidth(), true)
        Text("Personalidade do Bryan", color = Color.White.copy(0.7f))
        GlassField(persona, { persona = it; Settings.persona = it }, "Prompt de sistema", Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bryan fala as respostas", color = Color.White, modifier = Modifier.weight(1f))
            Switch(speak, { speak = it; Settings.autoSpeak = it })
        }
        Text("Voz do Bryan", color = Color.White.copy(0.7f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("api" to "☁️ Voz da API", "device" to "📱 Celular").forEach { (k, l) ->
                GlassButton((if (mode == k) "✅ " else "") + l, Modifier.weight(1f)) { mode = k; Settings.voiceMode = k }
            }
        }
        if (mode == "api") {
            GlassField(ttsModel, { ttsModel = it; Settings.ttsModel = it }, "Modelo de voz (ex: auto)", Modifier.fillMaxWidth(), true)
            GlassField(apiVoice, { apiVoice = it; Settings.apiVoice = it }, "Voz (opcional, deixe vazio para padrão)", Modifier.fillMaxWidth(), true)
        }
        Text("Tom da voz (só voz do celular)", color = Color.White.copy(0.7f))
        Slider(pitch, { pitch = it; Settings.pitch = it }, valueRange = 0.5f..2f)
        Text("Velocidade da voz (só voz do celular)", color = Color.White.copy(0.7f))
        Slider(rate, { rate = it; Settings.rate = it }, valueRange = 0.5f..2f)
        GlassButton("🔊 Testar voz", Modifier.fillMaxWidth()) { App.voice.speak("Fala aí! Eu sou o Bryan IA.") }
        App.voice.lastError?.let { Text("Voz da API falhou (usando a do celular): $it", color = Color(0xFFFF8A80), fontSize = 12.sp) }
        GlassButton("🗑️ Limpar conversa", Modifier.fillMaxWidth()) { Brain.msgs.clear() }
        Spacer(Modifier.height(if (compact) 20.dp else 90.dp))
    }
}
