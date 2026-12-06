package com.aura.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AuraHome()
            }
        }
    }
}

@Composable
private fun AuraHome() {
    val background = Brush.verticalGradient(
        colors = listOf(Color(0xFF071321), Color(0xFF101B2B), Color(0xFF050A12))
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF071321)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "AURA",
                    color = Color(0xFF8BD8FF),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp
                )
                Text(
                    text = "YOUR PERSONAL AI",
                    color = Color(0xFFB5C9DA),
                    fontSize = 12.sp,
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.height(36.dp))
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF245A83), Color(0xFF10263B), Color.Transparent)
                            ),
                            shape = RoundedCornerShape(120.dp)
                        )
                        .padding(horizontal = 34.dp, vertical = 28.dp)
                ) {
                    Text(text = "✧", color = Color(0xFF9CE3FF), fontSize = 64.sp)
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Hello. I'm AURA.",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your independent assistant is taking shape.",
                    color = Color(0xFFB5C9DA),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "FOUNDATION • VERSION 0.1.0",
                    color = Color(0xFF6F9BB8),
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
