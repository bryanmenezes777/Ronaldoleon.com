package com.bryan.ia

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Base64
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URLEncoder

private fun prepareShot(f: File): Pair<Bitmap, String> {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1
    while (maxOf(o.outWidth, o.outHeight) / s > 1600) s *= 2
    var b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    val deg = when (ExifInterface(f.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
        6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f
    }
    if (deg != 0f) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(deg) }, true)
    val sc = 768f / maxOf(b.width, b.height)
    if (sc < 1f) b = Bitmap.createScaledBitmap(b, (b.width * sc).toInt(), (b.height * sc).toInt(), true)
    val out = ByteArrayOutputStream()
    b.compress(Bitmap.CompressFormat.JPEG, 80, out)
    return Pair(b, Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
}

@Composable
fun CameraScreen(compact: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("Toque em 📸 para tirar uma foto e o Bryan dizer o que é.") }
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    val file = remember { File(File(ctx.cacheDir, "images").apply { mkdirs() }, "shot.jpg") }
    val uri = remember { FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", file) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            result = "Analisando…"
            scope.launch {
                try {
                    val (bmp, b64) = withContext(Dispatchers.Default) { prepareShot(file) }
                    shot = bmp
                    val r = Brain.ask("Que objeto é esse na foto? Diga o nome e descreva rapidamente.", b64, short = true)
                    result = r
                    if (Settings.autoSpeak) App.voice.speak(r)
                } catch (e: Exception) { result = "Erro: ${e.message}" }
            }
        }
    }
    Column(
        Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Câmera do Bryan", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            val b = shot
            if (b == null) Text("A foto aparece aqui", color = Color.White.copy(0.6f))
            else Image(b.asImageBitmap(), "Foto", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        Text(result, color = Color.White, modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp)
            .glass(RoundedCornerShape(20.dp), true).verticalScroll(rememberScrollState()).padding(12.dp))
        GlassButton("📸 Tirar foto e identificar", Modifier.fillMaxWidth()) { launcher.launch(uri) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(compact: Boolean = false) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var addr by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }
    var canBack by remember { mutableStateOf(false) }
    var canFwd by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf("") }
    val wv = remember {
        WebView(ctx).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    addr = url.orEmpty()
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    canBack = view?.canGoBack() == true
                    canFwd = view?.canGoForward() == true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
            }
            loadUrl("https://duckduckgo.com")
        }
    }
    DisposableEffect(Unit) { onDispose { wv.stopLoading() } }
    BackHandler(enabled = canBack) { wv.goBack() }
    fun go() {
        val a = addr.trim()
        if (a.isEmpty()) return
        wv.loadUrl(
            if (a.startsWith("http")) a
            else if (a.contains(".") && !a.contains(" ")) "https://$a"
            else "https://duckduckgo.com/?q=${URLEncoder.encode(a, "UTF-8")}"
        )
    }
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding())) {
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("◀", color = Color.White.copy(if (canBack) 1f else 0.3f), modifier = Modifier.clickable(enabled = canBack) { wv.goBack() }.padding(6.dp))
            Text("▶", color = Color.White.copy(if (canFwd) 1f else 0.3f), modifier = Modifier.clickable(enabled = canFwd) { wv.goForward() }.padding(6.dp))
            Text("↻", color = Color.White, modifier = Modifier.clickable { wv.reload() }.padding(6.dp))
            GlassField(addr, { addr = it }, "Pesquisar ou digitar site", Modifier.weight(1f), single = true)
            GlassButton("➜") { go() }
        }
        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton("🏠", Modifier.weight(1f)) { wv.loadUrl("https://duckduckgo.com") }
            GlassButton("🧠 Resumir", Modifier.weight(2f)) {
                wv.evaluateJavascript("(function(){return document.body.innerText})()") { s ->
                    val page = (JSONTokener(s).nextValue() as? String).orEmpty().take(6000)
                    summary = "Resumindo…"
                    scope.launch { summary = Brain.oneShot("Resuma esta página em português, em poucos tópicos:\n$page") }
                }
            }
            GlassButton("🔊", Modifier.weight(1f)) { if (summary.isNotBlank()) App.voice.speak(summary) }
        }
        if (progress < 100) {
            Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).fillMaxWidth().height(3.dp).background(Color.White.copy(0.15f))) {
                Box(Modifier.fillMaxWidth(progress / 100f).fillMaxHeight().background(Color(0xFF00E5FF)))
            }
        } else Spacer(Modifier.height(11.dp))
        AndroidView({ wv }, Modifier.weight(1f).padding(horizontal = 8.dp).glass(RoundedCornerShape(18.dp)))
        if (summary.isNotBlank())
            Text(summary, color = Color.White, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                .padding(8.dp).glass(RoundedCornerShape(18.dp), true).verticalScroll(rememberScrollState()).padding(10.dp))
    }
}

private fun fmtIp(j: JSONObject): String {
    if (!j.optBoolean("success", true)) return "Falhou: ${j.optString("message")}"
    val c = j.optJSONObject("connection")
    return buildString {
        appendLine("IP: ${j.optString("ip")} (${j.optString("type")})")
        appendLine("Local: ${j.optString("city")}, ${j.optString("region")} - ${j.optString("country")}")
        appendLine("Coord: ${j.optDouble("latitude")}, ${j.optDouble("longitude")}")
        appendLine("Provedor: ${c?.optString("isp")}")
        appendLine("Organização: ${c?.optString("org")}")
        appendLine("ASN: ${c?.optString("asn")}")
        appendLine("Fuso: ${j.optJSONObject("timezone")?.optString("id")}")
    }
}

@Composable
fun IpScreen(compact: Boolean = false) {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("Ferramentas de rede: consulte IPs, domínios, DNS e latência.") }
    fun run(block: suspend () -> String) = scope.launch {
        out = "Consultando…"
        out = try { withContext(Dispatchers.IO) { block() } } catch (e: Exception) { "Erro: ${e.message}" }
    }
    Column(Modifier.fillMaxSize().then(if (compact) Modifier else Modifier.statusBarsPadding()).padding(if (compact) 10.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rede & IP", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        GlassField(target, { target = it }, "IP ou domínio (ex: 8.8.8.8, google.com)", Modifier.fillMaxWidth(), single = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton("🌍 Meu IP") { run {
                val local = NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
                    .filter { !it.isLoopbackAddress }.joinToString { it.hostAddress ?: "" }
                fmtIp(JSONObject(Http.get("https://ipwho.is/"))) + "IPs locais: $local"
            } }
            GlassButton("🔎 Consultar") { run {
                val ip = InetAddress.getByName(target.trim()).hostAddress
                fmtIp(JSONObject(Http.get("https://ipwho.is/$ip")))
            } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton("DNS") { run {
                InetAddress.getAllByName(target.trim()).joinToString("\n") { it.hostAddress ?: "" }
            } }
            GlassButton("Ping") { run {
                val a = InetAddress.getByName(target.trim())
                (1..4).joinToString("\n") {
                    val t0 = System.nanoTime()
                    val ok = a.isReachable(2000)
                    "#$it ${if (ok) "${(System.nanoTime() - t0) / 1_000_000} ms" else "sem resposta"}"
                }
            } }
            GlassButton("Reverso") { run { InetAddress.getByName(target.trim()).canonicalHostName } }
        }
        Text(out, color = Color(0xFF9CFFB0), fontFamily = FontFamily.Monospace, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().weight(1f).glass(RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState()).padding(14.dp))
        GlassButton("🧠 Bryan, explica isso", Modifier.fillMaxWidth()) {
            scope.launch { out += "\n\n" + Brain.oneShot("Explique de forma simples este resultado de rede:\n$out") }
        }
    }
}
