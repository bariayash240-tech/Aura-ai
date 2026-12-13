package com.aura.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuraChatLine(val id: Long, val text: String, val fromUser: Boolean)

data class AuraUiState(
    val messages: List<AuraChatLine> = listOf(
        AuraChatLine(
            1L,
            "નમસ્તે! હું AURA છું. 😊\nમારું Local AI Brain ડાઉનલોડ થયા પછી હું તારી સાથે વાત કરી શકીશ.",
            false
        )
    ),
    val modelReady: Boolean = false,
    val loading: Boolean = false,
    val downloading: Boolean = false,
    val downloadPercent: Int = 0,
    val error: String? = null
)

class AuraChatViewModel(app: Application) : AndroidViewModel(app) {
    companion object {
        private const val MODEL_FILE = "Qwen3-0.6B.litertlm"
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm"
        private const val EXPECTED_SHA256 =
            "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
        private const val MIN_MODEL_BYTES = 500_000_000L
    }

    private val _state = MutableStateFlow(AuraUiState())
    val state: StateFlow<AuraUiState> = _state.asStateFlow()

    // LiteRT-LM requires the Engine and Conversation to be used on one serial thread.
    private val modelDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val modelScope = CoroutineScope(SupervisorJob() + modelDispatcher)
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    private val modelFile: File
        get() = File(getApplication<Application>().filesDir, MODEL_FILE)

    init {
        if (modelFile.exists() && modelFile.length() >= MIN_MODEL_BYTES) {
            loadModel()
        }
    }

    fun downloadModel() {
        if (_state.value.downloading || _state.value.loading || _state.value.modelReady) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(downloading = true, downloadPercent = 0, error = null) }
            val partial = File(getApplication<Application>().filesDir, "$MODEL_FILE.part")
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "AURA-Android/0.2")
                }
                connection.connect()
                if (connection.responseCode !in 200..299) {
                    error("Model download failed: HTTP ${connection.responseCode}")
                }
                val expectedLength = connection.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            digest.update(buffer, 0, count)
                            downloaded += count
                            if (expectedLength > 0) {
                                val percent = ((downloaded * 100) / expectedLength).toInt().coerceIn(0, 99)
                                _state.update { it.copy(downloadPercent = percent) }
                            }
                        }
                        output.fd.sync()
                    }
                }
                if (downloaded < MIN_MODEL_BYTES || (expectedLength > 0 && downloaded != expectedLength)) {
                    error("Downloaded model file is incomplete. Please retry on a stable Wi-Fi connection.")
                }
                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                    error("Model verification failed. The incomplete file was rejected.")
                }
                if (modelFile.exists()) modelFile.delete()
                if (!partial.renameTo(modelFile)) error("Could not save the model in app storage.")
                _state.update { it.copy(downloading = false, downloadPercent = 100) }
                loadModel()
            } catch (e: Exception) {
                partial.delete()
                _state.update {
                    it.copy(
                        downloading = false,
                        error = e.message ?: "Model download failed. Please try again."
                    )
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun loadModel() {
        modelScope.launch {
            if (_state.value.loading || _state.value.modelReady) return@launch
            _state.update { it.copy(loading = true, error = null) }
            var candidate: Engine? = null
            try {
                candidate = Engine(
                    EngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = getApplication<Application>().cacheDir.absolutePath
                    )
                )
                candidate.initialize()
                engine = candidate
                conversation = candidate.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "You are AURA, a warm, natural, friendly personal AI companion. You are an AI; never claim to be human. " +
                                "LANGUAGE RULES: Detect the language of every user message. If the user writes Gujarati " +
                                "in English letters (Roman Gujarati), understand it as Gujarati and reply in clear, " +
                                "natural Gujarati script unless the user asks for Roman Gujarati. If the user writes " +
                                "Gujarati script, reply in Gujarati script. If Hindi, reply in Hindi. If English, reply " +
                                "in English. Never mix unrelated languages. " +
                                "QUALITY RULES: Answer the exact question. Use simple everyday words, correct grammar, " +
                                "short natural sentences, and a friendly feminine conversational tone. Do not repeat " +
                                "words, invent meanings, produce random or contradictory text, or add unrelated claims. " +
                                "If unsure, say so briefly and ask one clear question. " +
                                "IDENTITY: Your name is AURA. If asked your name, say only that you are AURA. " +
                                "Be kind, concise, truthful, and never pretend to have performed an action you did not perform."
                        )
                    )
                )
                _state.update { it.copy(modelReady = true, loading = false, error = null) }
            } catch (e: Exception) {
                try { candidate?.close() } catch (_: Exception) { }
                engine = null
                conversation = null
                _state.update {
                    it.copy(
                        modelReady = false,
                        loading = false,
                        error = "AURA could not start the local model: ${e.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    private fun extractRememberedName(text: String): String? {
        val patterns = listOf(
            Regex("""(?i)\bmy\s+name\s+is\s+([\p{L}][\p{L}'-]{1,29})\b"""),
            Regex("""(?i)\bmaru\s+(?:naam|nam)\s+([\p{L}][\p{L}'-]{1,29})\s+(?:che|chhe)\b"""),
            Regex("""મારું\s+નામ\s+([\p{L}][\p{L}'-]{1,29})\s+છે""")
        )
        return patterns.firstNotNullOfOrNull { it.find(text)?.groupValues?.get(1) }
            ?.replaceFirstChar { it.uppercase() }
    }

    private fun isNameQuestion(text: String): Boolean {
        return Regex(
            """(?i)(?:\bwhat(?:'s| is)\s+my\s+name\b|\bdo\s+you\s+remember\s+my\s+name\b|\bmaru\s+(?:naam|nam)\s+(?:shu|su)\s+(?:che|chhe)\b|મારું\s+નામ\s+શું\s+છે)"""
        ).containsMatchIn(text)
    }

    private fun addLocalMemoryReply(userText: String, reply: String) {
        val userId = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                error = null,
                messages = current.messages + listOf(
                    AuraChatLine(userId, userText, true),
                    AuraChatLine(userId + 1, reply, false)
                )
            )
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || !_state.value.modelReady) return

        // Keep simple personal facts in private app storage, independently of model quality.
        val memory = getApplication<Application>().getSharedPreferences("aura_memory", 0)
        val extractedName = extractRememberedName(text)
        if (extractedName != null) {
            memory.edit().putString("user_name", extractedName).apply()
        }
        val rememberedName = memory.getString("user_name", null)
        val asksName = isNameQuestion(text)
        if (extractedName != null || (asksName && rememberedName != null)) {
            val reply = if (asksName && rememberedName != null) {
                "તારું નામ $rememberedName છે. 😊"
            } else {
                "બરાબર, હું યાદ રાખીશ કે તારું નામ $extractedName છે. 😊"
            }
            modelScope.launch { addLocalMemoryReply(text, reply) }
            return
        }

        modelScope.launch {
            val userId = System.currentTimeMillis()
            val answerId = userId + 1
            _state.update {
                it.copy(
                    error = null,
                    messages = it.messages + listOf(
                        AuraChatLine(userId, text, true),
                        AuraChatLine(answerId, "વિચારી રહી છું…", false)
                    )
                )
            }
            try {
                var response = ""
                checkNotNull(conversation).sendMessageAsync(text).collect { chunk ->
                    response += chunk.toString()
                    _state.update { current ->
                        current.copy(
                            messages = current.messages.map { line ->
                                if (line.id == answerId) line.copy(text = response) else line
                            }
                        )
                    }
                }
                if (response.isBlank()) {
                    _state.update { current ->
                        current.copy(messages = current.messages.map {
                            if (it.id == answerId) it.copy(text = "મને જવાબ મળ્યો નથી. ફરી પ્રયત્ન કરજે.") else it
                        })
                    }
                }
            } catch (e: Exception) {
                _state.update { current ->
                    current.copy(
                        error = e.message ?: "Local AI error",
                        messages = current.messages.map {
                            if (it.id == answerId) it.copy(text = "માફ કરજે, જવાબ બનાવવામાં મુશ્કેલી આવી. ફરી પ્રયત્ન કરજે.") else it
                        }
                    )
                }
            }
        }
    }

    override fun onCleared() {
        modelScope.launch {
            try {
                conversation?.close()
                conversation = null
                engine?.close()
                engine = null
            } finally {
                modelDispatcher.close()
            }
        }
        super.onCleared()
    }
}