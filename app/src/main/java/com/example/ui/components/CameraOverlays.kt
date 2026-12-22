package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAdvisorUiState
import com.example.ai.AiSceneRecommendation
import com.example.camera.filters.GridMode
import com.example.ui.theme.AiPrismCyan
import com.example.ui.theme.AiPrismViolet
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RecordCrimson
import com.example.ui.theme.SoftSilver
import java.util.Locale

@Composable
fun CameraGridOverlay(
    gridMode: GridMode,
    modifier: Modifier = Modifier
) {
    if (gridMode == GridMode.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = Color.White.copy(alpha = 0.24f)
        val stroke = 1.dp.toPx()

        when (gridMode) {
            GridMode.THIRDS -> {
                for (i in 1..2) {
                    val x = w * i / 3f
                    val y = h * i / 3f
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = stroke)
                }
            }
            GridMode.GOLDEN -> {
                val g = 0.382f
                val g2 = 0.618f
                drawLine(lineColor, Offset(w * g, 0f), Offset(w * g, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(w * g2, 0f), Offset(w * g2, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * g), Offset(w, h * g), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * g2), Offset(w, h * g2), strokeWidth = stroke)
            }
            GridMode.CROSS -> {
                val cx = w / 2f
                val cy = h / 2f
                val arm = 24.dp.toPx()
                drawLine(ChampagneGold.copy(alpha = 0.5f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.5.dp.toPx())
                drawLine(ChampagneGold.copy(alpha = 0.5f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.5.dp.toPx())
                drawCircle(lineColor, radius = 36.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = stroke))
            }
            GridMode.OFF -> Unit
        }
    }
}

@Composable
fun FocusReticleOverlay(
    normX: Float?,
    normY: Float?,
    isPortraitMode: Boolean,
    portraitFStop: Float,
    modifier: Modifier = Modifier
) {
    if (normX == null || normY == null) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * normX
        val cy = size.height * normY
        val radius = if (isPortraitMode) 44.dp.toPx() else 30.dp.toPx()
        val ringColor = ChampagneGold

        drawCircle(
            color = ringColor.copy(alpha = 0.9f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawCircle(
            color = ringColor,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
        if (isPortraitMode) {
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = radius + 14.dp.toPx() * ((16f - portraitFStop) / 14.6f).coerceIn(0f, 1f),
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun RecordingIndicatorPill(
    elapsedSec: Long,
    modeTag: String,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "rec_pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "rec_alpha"
    )
    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xD90A0A0E))
            .border(1.dp, RecordCrimson.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .alpha(pulse)
                .clip(CircleShape)
                .background(RecordCrimson)
        )
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = PureWhite
        )
        Text(
            text = modeTag,
            style = MaterialTheme.typography.labelSmall,
            color = ChampagneGold
        )
    }
}

@Composable
fun CountdownOverlay(seconds: Int) {
    if (seconds <= 0) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = seconds.toString(),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 108.sp),
            color = ChampagneGold
        )
    }
}

@Composable
fun StatusToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        if (message != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GlassScrim)
                    .border(1.dp, GlassBorder, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
            }
        }
    }
}

@Composable
fun AiAdvisorFloatingCard(
    aiState: AiAdvisorUiState,
    onApply: (AiSceneRecommendation) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = aiState !is AiAdvisorUiState.Idle,
        enter = fadeIn(tween(220)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val gradientBorder = Brush.horizontalGradient(listOf(AiPrismCyan, AiPrismViolet, ChampagneGold))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xEB0E0E14))
                .border(1.2.dp, gradientBorder, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            when (aiState) {
                is AiAdvisorUiState.Analyzing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = AiPrismCyan,
                            strokeWidth = 2.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Analyzing scene lighting & color…",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Gemini AI is selecting your best filter recipe",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSilver
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel AI analysis",
                                tint = SoftSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                is AiAdvisorUiState.Ready -> {
                    val rec = aiState.recommendation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AiPrismCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.sceneLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Filter: ${rec.recommendedFilterName} · ${rec.recommendedMode.label}" +
                                    if (rec.portraitEnabled) " · f/${String.format(Locale.US, "%.1f", rec.apertureFStop)}" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss AI suggestion",
                                tint = SoftSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = rec.tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSilver
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onApply(rec) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_apply_recipe_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Apply AI Color Recipe",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                is AiAdvisorUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Scene Advisor",
                                style = MaterialTheme.typography.titleSmall,
                                color = RecordCrimson
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSilver
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss error",
                                tint = SoftSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                AiAdvisorUiState.Idle -> Unit
            }
        }
    }
}
