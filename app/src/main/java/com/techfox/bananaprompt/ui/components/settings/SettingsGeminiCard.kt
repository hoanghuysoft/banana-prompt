package com.techfox.bananaprompt.ui.components.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun SettingsGeminiCard(
    geminiApiKey: String,
    onApiKeyChange: (String) -> Unit,
    geminiModelName: String,
    onModelNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "press"
    )

    val shape = RoundedCornerShape(20.dp)
    val animatedShape = remember(pressProgress) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density
            ): Outline {
                val targetPx = with(density) { 20.dp.toPx() }
                fun lerp(start: Float, stop: Float, fraction: Float) =
                    (1 - fraction) * start + fraction * stop
                val ts = lerp(shape.topStart.toPx(size, density), targetPx, pressProgress)
                val te = lerp(shape.topEnd.toPx(size, density), targetPx, pressProgress)
                val bs = lerp(shape.bottomStart.toPx(size, density), targetPx, pressProgress)
                val be = lerp(shape.bottomEnd.toPx(size, density), targetPx, pressProgress)
                return Outline.Rounded(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height),
                        topLeft = androidx.compose.ui.geometry.CornerRadius(ts),
                        topRight = androidx.compose.ui.geometry.CornerRadius(te),
                        bottomRight = androidx.compose.ui.geometry.CornerRadius(be),
                        bottomLeft = androidx.compose.ui.geometry.CornerRadius(bs)
                    )
                )
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(animatedShape),
        shape = animatedShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            ListItem(
                modifier = Modifier.padding(vertical = 4.dp),
                leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD9BAFD)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SmartToy,
                                        contentDescription = null,
                                        tint = Color(0xFF5629A4),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            },
                supportingContent = {
                                Text(
                                    "API key and model",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                content = {
                                Text(
                                    "Gemini API",
                                    fontWeight = FontWeight.Normal,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
            )

            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = onApiKeyChange,
                label = { Text("API Key") },
                placeholder = { Text("Enter your Gemini API key") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = geminiModelName,
                onValueChange = onModelNameChange,
                label = { Text("Model Name") },
                placeholder = { Text("gemini-1.5-flash") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your API key is stored locally and securely. Never share it with anyone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
