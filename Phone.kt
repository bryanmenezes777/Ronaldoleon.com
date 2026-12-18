package com.bryan.ia

import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private class PApp(val id: String, val icon: String, val label: String, val color: Color)

private val dockApps = listOf(
    PApp("tel", "📞", "Telefone", Color(0xFF00C853)),
    PApp("web", "🌐", "Navegador", Color(0xFF2979FF)),
    PApp("bryan", "🤖", "Bryan", Color(0xFF7C4DFF)),
    PApp("cam", "📷", "Câmera", Color(0xFF9E9E9E)),
)
private val gridApps = listOf(
    PApp("call", "🎙️", "Ligar IA", Color(0xFFFF4081)),
    PApp("img", "🎨", "Imagens", Color(0xFFFF9100)),
    PApp("notes", "📝", "Notas", Color(0xFFFFD600)),
    PApp("tasks", "✅", "Tarefas", Color(0xFF00E676)),
    PApp("calc", "🧮", "Calculadora", Color(0xFFFF6D00)),
    PApp("clock", "⏰", "Relógio", Color(0xFF00B8D4)),
    PApp("wx", "⛅", "Clima", Color(0xFF40C4FF)),
    PApp("tr", "🌍", "Tradutor", Color(0xFFAB47BC)),
    PApp("net", "🛰️", "Rede", Color(0xFF69F0AE)),
    PApp("cfg", "⚙️", "Ajustes", Color(0xFF90A4AE)),
)

@Composable
fun PhoneScreen() {
    val ctx = LocalContext.current
    var app by remember { mutableStateOf<String?>(null) }
    var time by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var battery by remember { mutableIntStateOf(100) }
    LaunchedEffect(Unit) {
        val f = SimpleDateFormat("HH:mm", Locale.getDefault())
        val d = SimpleDateFormat("EEE, d 'de' MMM", Locale.forLanguageTag("pt-BR"))
        while (true) {
            val now = Date()
            time = f.format(now)
            date = d.format(now)
            val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (i != null) {
                val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (l >= 0 && sc > 0) battery = l * 100 / sc
            }
            delay(1000)
        }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(10.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxHeight().aspectRatio(0.5f, matchHeightConstraintsFirst = true)
                .border(3.dp, Brush.linearGradient(listOf(Color.White.copy(0.7f), Color.White.copy(0.2f))), RoundedCornerShape(38.dp))
                .glass(RoundedCornerShape(38.dp), strong = true).padding(6.dp)
        ) {
            // barra de status
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Text(time, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.width(60.dp).height(14.dp).background(Color.Black, RoundedCornerShape(7.dp)))
                Text("📶 🔋$battery%", color = Color.White, fontSize = 11.sp)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(app, transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.85f)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.1f))
                }, label = "phoneapp") { a ->
                    if (a == null) PhoneHome(time, date) { app = it }
                    else PhoneApp(a, time, date)
                }
            }
            // barra de navegação
            Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Text("◀", color = Color.White, modifier = Modifier.clickable { app = null }.padding(10.dp))
                Box(Modifier.size(24.dp).border(2.dp, Color.White, CircleShape).clickable { app = null })
                Text("🤖", modifier = Modifier.clickable { app = "bryan" }.padding(10.dp))
            }
        }
    }
}

@Composable
private fun AppIcon(p: PApp, size: Dp, label: Boolean, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(size * 0.3f)
    Column(
        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(size)
                .background(Brush.linearGradient(listOf(p.color.copy(0.7f), p.color.copy(0.2f))), shape)
                .glass(shape, strong = true),
            contentAlignment = Alignment.Center
        ) { Text(p.icon, fontSize = (size.value * 0.5f).sp) }
        if (label) Text(p.label, color = Color.White, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun PhoneHome(time: String, date: String, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(time, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Light)
            Text(date, color = Color.White.copy(0.75f), fontSize = 13.sp)
        }
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f).fillMaxWidth()) {
            items(gridApps) { p -> AppIcon(p, 50.dp, true) { onOpen(p.id) } }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            dockApps.forEach { p -> AppIcon(p, 50.dp, false) { onOpen(p.id) } }
        }
    }
}

@Composable
private fun PhoneApp(id: String, time: String, date: String) {
    when (id) {
        "tel" -> DialerApp()
        "web" -> WebScreen(compact = true)
        "bryan" -> ChatScreen(compact = true)
        "cam" -> CameraScreen(compact = true)
        "call" -> CallScreen(compact = true)
        "img" -> ImageScreen(compact = true)
        "notes" -> NotesApp()
        "tasks" -> TasksApp()
        "calc" -> CalcApp()
        "clock" -> ClockApp(time, date)
        "wx" -> WeatherApp()
        "tr" -> TranslateApp()
        "net" -> IpScreen(compact = true)
        else -> SettingsScreen(compact = true)
    }
}

@Composable
private fun DialerApp() {
    val ctx = LocalContext.current
    var num by remember { mutableStateOf("") }
    val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (num.isEmpty()) " " else num, color = Color.White, fontSize = 30.sp, modifier = Modifier.fillMaxWidth().padding(8.dp))
        keys.forEach { r ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                r.forEach { k -> GlassButton(k, Modifier.weight(1f).fillMaxHeight()) { num += k } }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton("⌫", Modifier.weight(1f)) { num = num.dropLast(1) }
            GlassButton("📞 Ligar", Modifier.weight(2f)) {
                if (num.isNotBlank()) ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(num))))
            }
        }
    }
}

@Composable
private fun NotesApp() {
    val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf(Settings.notes) }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("📝 Notas", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        GlassField(t, { t = it; Settings.notes = it }, "Escreva aqui… (salva sozinho)", Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton(if (busy) "…" else "✨ Melhorar", Modifier.weight(2f)) {
                if (t.isNotBlank() && !busy) {
                    busy = true
                    scope.launch {
                        val r = Brain.oneShot("Corrija e organize esta nota, mantendo o sentido. Devolva só o texto final:\n$t")
                        if (!r.startsWith("Erro:")) { t = r; Settings.notes = r }
                        busy = false
                    }
                }
            }
            GlassButton("🔊", Modifier.weight(1f)) { if (t.isNotBlank()) App.voice.speak(t) }
            GlassButton("🗑️", Modifier.weight(1f)) { t = ""; Settings.notes = "" }
        }
    }
}

@Composable
private fun TasksApp() {
    val items = remember { mutableStateListOf<String>().apply { addAll(Settings.tasks.split("\n").filter { s -> s.length > 1 }) } }
    var novo by remember { mutableStateOf("") }
    fun save() { Settings.tasks = items.joinToString("\n") }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("✅ Tarefas", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassField(novo, { novo = it }, "Nova tarefa…", Modifier.weight(1f), true)
            GlassButton("＋") {
                if (novo.isNotBlank()) { items.add("0" + novo.trim().replace("\n", " ")); novo = ""; save() }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(items) { i, row ->
                val done = row.startsWith("1")
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(if (done) "☑️" else "⬜", modifier = Modifier.clickable {
                        items[i] = (if (done) "0" else "1") + row.drop(1); save()
                    })
                    Text(
                        row.drop(1), color = Color.White.copy(if (done) 0.5f else 1f), modifier = Modifier.weight(1f),
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text("✕", color = Color.White.copy(0.7f), modifier = Modifier.clickable { items.removeAt(i); save() }.padding(4.dp))
                }
            }
        }
    }
}

@Composable
private fun CalcApp() {
    var disp by remember { mutableStateOf("0") }
    var acc by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }
    fun fmt(d: Double) = if (d % 1.0 == 0.0 && kotlin.math.abs(d) < 1e12) d.toLong().toString() else d.toString()
    fun calc(): Double {
        val a = acc ?: return disp.toDoubleOrNull() ?: 0.0
        val b = disp.toDoubleOrNull() ?: 0.0
        return when (op) { "+" -> a + b; "-" -> a - b; "×" -> a * b; "÷" -> if (b == 0.0) 0.0 else a / b; else -> b }
    }
    fun press(k: String) {
        when (k) {
            "C" -> { disp = "0"; acc = null; op = null; fresh = true }
            "+", "-", "×", "÷" -> { val r = calc(); disp = fmt(r); acc = r; op = k; fresh = true }
            "=" -> { disp = fmt(calc()); acc = null; op = null; fresh = true }
            "." -> { if (fresh) { disp = "0."; fresh = false } else if (!disp.contains('.')) disp += "." }
            else -> { disp = if (fresh) k else disp + k; fresh = false }
        }
    }
    val rows = listOf(
        listOf("C", "÷", "×", "-"), listOf("7", "8", "9", "+"),
        listOf("4", "5", "6", "="), listOf("1", "2", "3", "."), listOf("0")
    )
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(disp, color = Color.White, fontSize = 38.sp, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(8.dp))
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                r.forEach { k -> GlassButton(k, Modifier.weight(1f).fillMaxHeight()) { press(k) } }
            }
        }
    }
}

@Composable
private fun ClockApp(time: String, date: String) {
    var ms by remember { mutableLongStateOf(0L) }
    var run by remember { mutableStateOf(false) }
    LaunchedEffect(run) {
        if (run) {
            val t0 = System.currentTimeMillis() - ms
            while (true) { ms = System.currentTimeMillis() - t0; delay(33) }
        }
    }
    val m = ms / 60000
    val s = (ms / 1000) % 60
    val c = (ms / 10) % 100
    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(time, color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Light)
        Text(date, color = Color.White.copy(0.75f))
        Spacer(Modifier.height(30.dp))
        Text("⏱️ Cronômetro", color = Color.White.copy(0.7f))
        Text("%02d:%02d.%02d".format(m, s, c), color = Color(0xFF9CFFB0), fontSize = 34.sp, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(if (run) "⏸ Pausar" else "▶ Iniciar", Modifier.weight(1f)) { run = !run }
            GlassButton("⟲ Zerar", Modifier.weight(1f)) { run = false; ms = 0L }
        }
    }
}

private fun wcode(c: Int): String = when (c) {
    0 -> "☀️ Céu limpo"
    1, 2 -> "🌤️ Poucas nuvens"
    3 -> "☁️ Nublado"
    45, 48 -> "🌫️ Neblina"
    in 51..57 -> "🌦️ Garoa"
    in 61..67 -> "🌧️ Chuva"
    in 71..77 -> "❄️ Neve"
    in 80..82 -> "🌧️ Pancadas de chuva"
    in 95..99 -> "⛈️ Tempestade"
    else -> "🌡️ Tempo variável"
}

@Composable
private fun WeatherApp() {
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf(Settings.city) }
    var big by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("Buscando…") }
    fun load() {
        scope.launch {
            out = "Buscando…"
            try {
                Settings.city = city
                val g = JSONObject(Http.get("https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city.trim(), "UTF-8")}&count=1&language=pt"))
                val r = g.optJSONArray("results")?.optJSONObject(0) ?: error("Cidade não encontrada")
                val lat = r.getDouble("latitude")
                val lon = r.getDouble("longitude")
                val w = JSONObject(Http.get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto"))
                val cur = w.getJSONObject("current")
                val d = w.getJSONObject("daily")
                big = "${cur.getDouble("temperature_2m").roundToInt()}°"
                out = buildString {
                    appendLine("${r.optString("name")} - ${r.optString("country")}")
                    appendLine(wcode(cur.getInt("weather_code")))
                    appendLine("💧 Umidade ${cur.getInt("relative_humidity_2m")}%   💨 Vento ${cur.getDouble("wind_speed_10m").roundToInt()} km/h")
                    appendLine()
                    val days = d.getJSONArray("time")
                    for (i in 0 until minOf(4, days.length())) {
                        appendLine(
                            "${days.getString(i).takeLast(5)}   ${d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt()}° / " +
                                "${d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt()}°   🌧 ${d.getJSONArray("precipitation_probability_max").optInt(i)}%"
                        )
                    }
                }
            } catch (e: Exception) {
                out = "Erro: ${e.message}"
            }
        }
    }
    LaunchedEffect(Unit) { load() }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassField(city, { city = it }, "Cidade", Modifier.weight(1f), true)
            GlassButton("🔎") { load() }
        }
        Text(big, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Thin, modifier = Modifier.fillMaxWidth())
        Text(out, color = Color.White, modifier = Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState()).padding(14.dp))
        GlassButton("🧠 Bryan, o que eu visto hoje?", Modifier.fillMaxWidth()) {
            scope.launch { out += "\n" + Brain.oneShot("Com base neste clima, diga em 2 frases o que vestir e levar:\n$out", short = true) }
        }
    }
}

@Composable
private fun TranslateApp() {
    val scope = rememberCoroutineScope()
    var src by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("inglês") }
    var busy by remember { mutableStateOf(false) }
    val langs = listOf("🇺🇸" to "inglês", "🇪🇸" to "espanhol", "🇫🇷" to "francês", "🇯🇵" to "japonês")
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("🌍 Tradutor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            langs.forEach { (flag, name) ->
                GlassButton((if (lang == name) "✅" else "") + flag, Modifier.weight(1f)) { lang = name }
            }
        }
        GlassField(src, { src = it }, "Texto em português…", Modifier.fillMaxWidth())
        GlassButton(if (busy) "Traduzindo…" else "Traduzir para $lang", Modifier.fillMaxWidth()) {
            if (src.isNotBlank() && !busy) {
                busy = true
                scope.launch {
                    out = Brain.oneShot("Traduza para $lang. Responda somente com a tradução, sem explicações:\n$src")
                    busy = false
                }
            }
        }
        Text(out, color = Color.White, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(20.dp), true).verticalScroll(rememberScrollState()).padding(14.dp))
        GlassButton("🔊 Ouvir", Modifier.fillMaxWidth()) { if (out.isNotBlank()) App.voice.speak(out) }
    }
}
