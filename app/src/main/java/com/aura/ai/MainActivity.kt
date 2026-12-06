package com.aura.ai

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private const val MODEL_FILE = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"
private const val MODEL_URL =
    "https://huggingface.co/bartowski/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"
private const val MODEL_SHA256 =
    "6eb923e7d26e9cea28811e1a8e852009b21242fb157b26149d3b188f3a8c8653"

private data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AuraChatScreen(this)
            }
        }
    }
}

@Composable
private fun AuraChatScreen(context: Context) {
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "નમસ્તે! હું AURA છું. 😊\nમારું Local AI Brain ફોનમાં જ ચાલશે. પહેલી વાર મોડેલ ડાઉનલોડ કરવું પડશે; પછી ઇન્ટરનેટ વગર પણ વાત કરી શકીશ.",
                false
            )
        )
    }
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("મોડેલ હજી ડાઉનલોડ થયું નથી") }
    var downloadProgress by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf<LlamaModel?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val modelFile = remember { File(context.filesDir, "models/$MODEL_FILE") }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun loadOrDownloadModel() {
        if (busy || model != null) return
        scope.launch {
            busy = true
            try {
                if (!modelFile.exists() || modelFile.length() < 100_000_000L) {
                    status = "AI મોડેલ ડાઉનલોડ થઈ રહ્યું છે…"
                    downloadProgress = 0
                    downloadModel(context, modelFile) { percent ->
                        downloadProgress = percent
                    }
                }
                status = "ફોનમાં AI Brain લોડ થઈ રહ્યું છે…"
                model = Llama.loadModel(
                    modelPath = modelFile.absolutePath,
                    config = LlamaConfig(contextSize = 2048, threads = 2, gpuLayers = 0)
                )
                status = "AURA Local AI તૈયાર છે • Offline"
                messages.add(ChatMessage("મારું Local AI Brain તૈયાર છે! 😊 હવે તું મને મેસેજ કરી શકે છે.", false))
            } catch (error: Exception) {
                status = "સમસ્યા: ${error.message ?: "મોડેલ શરૂ થયું નહીં"}"
                messages.add(ChatMessage("માફ કરજે, Local AI શરૂ થઈ શક્યું નથી. ફરી પ્રયાસ કરજે.\n${error.message}", false))
            } finally {
                busy = false
            }
        }
    }

    fun sendMessage() {
        val userText = input.trim()
        val activeModel = model
        if (userText.isBlank() || busy) return
        if (activeModel == null) {
            messages.add(ChatMessage("પહેલા નીચેનું બટન દબાવી Local AI મોડેલ ડાઉનલોડ અને શરૂ કર.", false))
            return
        }
        input = ""
        messages.add(ChatMessage(userText, true))
        busy = true
        scope.launch {
            try {
                status = "AURA વિચારી રહી છે…"
                val history = messages.takeLast(8).joinToString("\n") {
                    if (it.fromUser) "User: ${it.text}" else "AURA: ${it.text}"
                }
                val result = Llama.complete(
                    model = activeModel,
                    prompt = history + "\nAURA:",
                    systemPrompt = "You are AURA, a warm, natural female-voiced personal AI friend. Be helpful, honest, concise, emotionally aware, and transparent that you are an AI. Reply in the user's language, especially Gujarati or Hindi when they use it. Do not claim to perform actions you cannot perform.",
                    maxTokens = 160
                )
                messages.add(ChatMessage(result.text.trim().ifBlank { "મને જવાબ બનાવવામાં મુશ્કેલી પડી. ફરી પૂછજે." }, false))
                status = "AURA Local AI • Offline"
            } catch (error: Exception) {
                messages.add(ChatMessage("જવાબ બનાવતી વખતે ભૂલ આવી: ${error.message}", false))
                status = "Local AI માં ભૂલ આવી"
            } finally {
                busy = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF071321)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF071321))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .windowInsetsPadding(WindowInsets.ime)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = Color(0xFF123B56)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text("✧", color = Color(0xFF8BD8FF), fontSize = 25.sp)
                    }
                }
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text("AURA", color = Color(0xFF8BD8FF), fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("તમારી Personal AI", color = Color(0xFF9FB4C7), fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(if (model != null) "OFFLINE AI" else "LOCAL AI", color = Color(0xFF80C7A5), fontSize = 10.sp, letterSpacing = 1.sp)
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Color(0xFF10263A)) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(status, color = Color(0xFFB7D4E8), fontSize = 12.sp)
                    if (busy && model == null) {
                        Text("$downloadProgress% • Qwen 0.5B મોડેલ", color = Color(0xFF8BD8FF), fontSize = 11.sp)
                    }
                    if (model == null) {
                        Button(
                            onClick = { loadOrDownloadModel() },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2479A8))
                        ) {
                            if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(if (busy) "થોડી રાહ જો…" else "Local AI શરૂ કરો • આશરે 398 MB")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { message -> MessageBubble(message) }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("AURA ને મેસેજ લખો…", color = Color(0xFF8FA5B8)) },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    enabled = model != null && !busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendMessage() })
                )
                Button(
                    onClick = { sendMessage() },
                    enabled = model != null && !busy && input.isNotBlank(),
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp).size(52.dp),
                    shape = CircleShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2479A8))
                ) {
                    Text("➤", fontSize = 22.sp, color = Color.White)
                }
            }
        }
    }
}

private suspend fun downloadModel(
    context: Context,
    destination: File,
    onProgress: (Int) -> Unit
) = withContext(Dispatchers.IO) {
    destination.parentFile?.mkdirs()
    val partial = File(destination.parentFile, destination.name + ".part")
    val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 60000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "AURA-Android/0.1")
    }
    try {
        connection.connect()
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IllegalStateException("Download server returned HTTP ${connection.responseCode}")
        }
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            FileOutputStream(partial).use { output ->
                val buffer = ByteArray(64 * 1024)
                var downloaded = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    downloaded += count
                    if (total > 0) {
                        val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                        withContext(Dispatchers.Main) { onProgress(percent) }
                    }
                }
                output.fd.sync()
            }
        }
        val digest = MessageDigest.getInstance("SHA-256")
        partial.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
        if (actualHash != MODEL_SHA256) {
            partial.delete()
            throw IllegalStateException("મોડેલની ફાઇલ ચકાસણી નિષ્ફળ ગઈ. ફરી ડાઉનલોડ કરજે.")
        }
        if (!partial.renameTo(destination)) {
            partial.copyTo(destination, overwrite = true)
            partial.delete()
        }
        withContext(Dispatchers.Main) { onProgress(100) }
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp, topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 18.dp
            ),
            color = if (message.fromUser) Color(0xFF174D70) else Color(0xFF14283A)
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                color = Color(0xFFEAF5FC),
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }
    }
}
