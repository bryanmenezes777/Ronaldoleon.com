package com.bryan.ia

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.*
import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(compact: Boolean = false) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(Brain.msgs.size) { if (Brain.msgs.isNotEmpty()) list.animateScrollToItem(Brain.msgs.lastIndex) }
    fun send(t: String) {
        if (t.isBlank() || Brain.busy) return
        input = ""
        scope.launch {
            val r = Brain.ask(t)
            if (Settings.autoSpeak) App.voice.speak(r)
        }
    }
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding())) {
        Text("Bryan IA", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp, 12.dp))
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Brain.msgs) { m ->
                val mine = m.role == "user"
                Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(m.text, color = Color.White, modifier = Modifier.widthIn(max = 300.dp)
                        .glass(RoundedCornerShape(20.dp), strong = mine)
                        .clickable { if (!mine) App.voice.speak(m.text) }.padding(12.dp))
                }
            }
            if (Brain.busy) item { Text("Bryan está pensando…", color = Color.White.copy(0.6f), modifier = Modifier.padding(8.dp)) }
        }
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassField(input, { input = it }, "Fale com o Bryan…", Modifier.weight(1f))
            GlassButton("🎤") { App.voice.listen({ t -> send(t) }, {}) }
            GlassButton("➤") { send(input) }
        }
    }
}

@Composable
fun CallScreen(compact: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val on = remember { mutableStateOf(false) }
    val status = remember { mutableStateOf("Toque para ligar pro Bryan") }
    var number by remember { mutableStateOf("") }

    fun loop() {
        if (!on.value) return
        status.value = "Ouvindo…"
        App.voice.listen({ txt ->
            status.value = "Pensando…"
            scope.launch {
                val r = Brain.ask(txt, short = true)
                if (on.value) {
                    status.value = "Bryan falando…"
                    App.voice.onFinished = { loop() }
                    App.voice.speak(r)
                }
            }
        }, {
            if (on.value) Handler(Looper.getMainLooper()).postDelayed({ loop() }, 800)
        })
    }
    DisposableEffect(Unit) { onDispose { on.value = false; App.voice.onFinished = null; App.voice.stop() } }

    val t = rememberInfiniteTransition(label = "orb")
    val pulse by t.animateFloat(0.92f, 1.12f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(if (compact) 6.dp else 30.dp))
        Text("Ligação com o Bryan", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(if (compact) 16.dp else 40.dp))
        Box(
            Modifier.size(if (compact) 120.dp else 170.dp).scale(if (on.value) pulse else 1f)
                .background(Brush.radialGradient(listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0x00FF4081))), CircleShape)
                .border(1.dp, Color.White.copy(0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("🤖", fontSize = 64.sp) }
        Spacer(Modifier.height(24.dp))
        Text(status.value, color = Color.White.copy(0.85f))
        Spacer(Modifier.height(24.dp))
        GlassButton(if (on.value) "📵 Desligar" else "📞 Ligar") {
            if (on.value) { on.value = false; App.voice.onFinished = null; App.voice.stop(); status.value = "Chamada encerrada" }
            else { on.value = true; loop() }
        }
        Spacer(Modifier.height(40.dp))
        Text("Discador do celular", color = Color.White.copy(0.7f))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassField(number, { number = it.filter { c -> c.isDigit() || c in "+*#" } }, "Número", Modifier.weight(1f), single = true)
            GlassButton("📲") {
                if (number.isNotBlank()) ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
            }
        }
    }
}

@Composable
fun ImageScreen(compact: Boolean = false) {
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var img by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Gerar imagem", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        GlassField(prompt, { prompt = it }, "Descreva a imagem…", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(if (loading) "⏳ Gerando…" else "🎨 Gerar") {
                if (prompt.isNotBlank() && !loading) {
                    loading = true; error = null
                    scope.launch {
                        try { img = ImageApi.generate(prompt) } catch (e: Exception) { error = e.message }
                        loading = false
                    }
                }
            }
            GlassButton("✨ Bryan melhora o prompt") {
                if (prompt.isNotBlank()) scope.launch {
                    prompt = Brain.oneShot("Reescreva em inglês, como prompt detalhado para gerar imagem, só o prompt, sem explicação: $prompt")
                }
            }
        }
        error?.let { Text(it, color = Color(0xFFFF8A80)) }
        Box(Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            val b = img
            if (b == null) Text(if (loading) "Gerando pela API…" else "Sua imagem aparece aqui", color = Color.White.copy(0.6f))
            else Image(b.asImageBitmap(), "Imagem gerada", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }
}
