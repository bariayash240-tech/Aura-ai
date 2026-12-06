package com.aura.ai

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AuraChatScreen()
            }
        }
    }
}

@Composable
private fun AuraChatScreen(viewModel: AuraChatViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex)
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
                Text(
                    if (state.modelReady) "OFFLINE READY" else "LOCAL AI",
                    color = Color(0xFF80C7A5), fontSize = 10.sp, letterSpacing = 1.sp
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF10263A)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        when {
                            state.modelReady -> "Local AI તૈયાર છે • ઇન્ટરનેટ વગર પણ ચેટ કરી શકાશે"
                            state.downloading -> "Local AI મોડેલ ડાઉનલોડ થઈ રહ્યું છે • ${state.downloadPercent}%"
                            state.loading -> "Local AI શરૂ થઈ રહ્યું છે…"
                            else -> "Local AI મોડેલ હજી ડાઉનલોડ કરવાનું બાકી છે"
                        },
                        color = Color(0xFFB7D4E8), fontSize = 12.sp
                    )
                    if (!state.modelReady && !state.downloading && !state.loading) {
                        Button(
                            onClick = viewModel::downloadModel,
                            modifier = Modifier.padding(top = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2479A8))
                        ) { Text("Download AI model • લગભગ 614 MB") }
                    }
                    if (state.downloading) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { state.downloadPercent / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = Color(0xFF8BD8FF)
                        )
                    }
                    state.error?.let {
                        Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    enabled = state.modelReady,
                    placeholder = {
                        Text(
                            if (state.modelReady) "AURA ને મેસેજ લખો…" else "પહેલાં Local AI મોડેલ ડાઉનલોડ કરો",
                            color = Color(0xFF8FA5B8)
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send)
                )
                Button(
                    onClick = {
                        viewModel.sendMessage(input)
                        input = ""
                    },
                    enabled = state.modelReady && input.isNotBlank(),
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp).size(52.dp),
                    shape = CircleShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2479A8))
                ) { Text("➤", fontSize = 22.sp, color = Color.White) }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: AuraChatLine) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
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