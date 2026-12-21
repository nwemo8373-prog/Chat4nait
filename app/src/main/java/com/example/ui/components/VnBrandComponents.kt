package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVnColors
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

/**
 * Bold diagonal VN monogram matching the user's uploaded emblem geometry.
 */
@Composable
fun VnLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    primaryColor: Color = LocalVnColors.current.accentPrimary,
    secondaryColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val vPath = Path().apply {
            moveTo(w * 0.05f, h * 0.24f)
            lineTo(w * 0.22f, h * 0.24f)
            lineTo(w * 0.32f, h * 0.54f)
            lineTo(w * 0.41f, h * 0.24f)
            lineTo(w * 0.57f, h * 0.24f)
            lineTo(w * 0.38f, h * 0.78f)
            lineTo(w * 0.23f, h * 0.78f)
            close()
        }
        val nPath = Path().apply {
            moveTo(w * 0.44f, h * 0.78f)
            lineTo(w * 0.61f, h * 0.24f)
            lineTo(w * 0.76f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.51f)
            lineTo(w * 0.91f, h * 0.24f)
            lineTo(w * 1.00f, h * 0.24f)
            lineTo(w * 0.85f, h * 0.78f)
            lineTo(w * 0.71f, h * 0.78f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.78f)
            close()
        }
        drawPath(vPath, color = primaryColor)
        drawPath(nPath, color = secondaryColor)
    }
}

/**
 * Netflix-style cinematic animated intro:
 * The V stroke sweeps from top-left down to the bottom apex and sweeps up into
 * the parallel N ribbon with metallic Electric Cyan / Silver bloom (or Crimson VN).
 */
@Composable
fun VnSplashIntro(
    reduceMotion: Boolean,
    onPlaySting: () -> Unit,
    onFinished: () -> Unit,
) {
    val vn = LocalVnColors.current
    val vProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val nProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordmarkAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val glowPulse = remember { Animatable(0.3f) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            delay(500)
            onFinished()
            return@LaunchedEffect
        }
        onPlaySting()
        vProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        glowPulse.animateTo(1f, tween(220))
        nProgress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
        wordmarkAlpha.animateTo(1f, tween(durationMillis = 480))
        delay(550)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        vn.accentPrimary.copy(alpha = 0.20f * glowPulse.value),
                        MaterialTheme.colorScheme.background,
                        vn.voidBg,
                    ),
                    radius = 900f,
                )
            )
            .clickable { onFinished() }
            .testTag("splash_intro"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(width = 240.dp, height = 160.dp)) {
                val w = size.width
                val h = size.height
                val strokeW = w * 0.105f

                // V stroke path: top-left -> bottom apex -> sweeping up to top-right of V
                val p0 = Offset(w * 0.10f, h * 0.18f)
                val p1 = Offset(w * 0.28f, h * 0.80f)
                val p2 = Offset(w * 0.45f, h * 0.18f)

                val vPath = Path().apply {
                    moveTo(p0.x, p0.y)
                    val firstT = (vProgress.value / 0.52f).coerceIn(0f, 1f)
                    lineTo(p0.x + (p1.x - p0.x) * firstT, p0.y + (p1.y - p0.y) * firstT)
                    if (vProgress.value > 0.52f) {
                        val secondT = ((vProgress.value - 0.52f) / 0.48f).coerceIn(0f, 1f)
                        lineTo(p1.x + (p2.x - p1.x) * secondT, p1.y + (p2.y - p1.y) * secondT)
                    }
                }
                // Soft ribbon bloom behind V
                drawPath(
                    path = vPath,
                    color = vn.accentPrimary.copy(alpha = 0.34f),
                    style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                )
                drawPath(
                    path = vPath,
                    brush = Brush.linearGradient(
                        colors = listOf(vn.accentPrimary, vn.accentSecondary, vn.accentPrimary)
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                )

                // N stroke path: bottom-left parallel to V -> top -> diagonal down -> top-right
                if (nProgress.value > 0f) {
                    val np0 = Offset(w * 0.47f, h * 0.80f)
                    val np1 = Offset(w * 0.62f, h * 0.18f)
                    val np2 = Offset(w * 0.74f, h * 0.80f)
                    val np3 = Offset(w * 0.90f, h * 0.18f)
                    val t = nProgress.value
                    val nPath = Path().apply {
                        moveTo(np0.x, np0.y)
                        val s1 = (t / 0.35f).coerceIn(0f, 1f)
                        lineTo(np0.x + (np1.x - np0.x) * s1, np0.y + (np1.y - np0.y) * s1)
                        if (t > 0.35f) {
                            val s2 = ((t - 0.35f) / 0.30f).coerceIn(0f, 1f)
                            lineTo(np1.x + (np2.x - np1.x) * s2, np1.y + (np2.y - np1.y) * s2)
                        }
                        if (t > 0.65f) {
                            val s3 = ((t - 0.65f) / 0.35f).coerceIn(0f, 1f)
                            lineTo(np2.x + (np3.x - np2.x) * s3, np2.y + (np3.y - np2.y) * s3)
                        }
                    }
                    drawPath(
                        path = nPath,
                        color = vn.silverAccent.copy(alpha = 0.25f),
                        style = Stroke(width = strokeW * 1.32f, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                    )
                    drawPath(
                        path = nPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, vn.silverAccent, Color.White)
                        ),
                        style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "VERA NEGM",
                modifier = Modifier.alpha(wordmarkAlpha.value),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 6.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "PREMIUM SOCIAL INTELLIGENCE",
                modifier = Modifier.alpha(wordmarkAlpha.value * 0.72f),
                style = MaterialTheme.typography.labelSmall,
                color = vn.accentPrimary,
            )
        }
    }
}

@Composable
fun VnVerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    val badgeColor = LocalVnColors.current.badgeBlue
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(badgeColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "حساب موثق",
            tint = Color.White,
            modifier = Modifier.size(size * 0.70f),
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val vn = LocalVnColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = vn.glassSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, vn.glassBorder),
        tonalElevation = if (vn.isDark) 2.dp else 4.dp,
    ) {
        content()
    }
}

@Composable
fun SmartLinkPreviewCard(
    url: String,
    title: String,
    authorName: String,
    authorVerified: Boolean,
    isVideo: Boolean = true,
    onOpen: () -> Unit,
) {
    val vn = LocalVnColors.current
    GlassCard(
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                vn.voidBg,
                                vn.accentPrimary.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.surfaceVariant,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VnLogoMark(size = 34.dp)
                    if (isVideo) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "مشاهدة الفيديو",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (authorVerified) {
                        Spacer(Modifier.width(4.dp))
                        VnVerifiedBadge(size = 13.dp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "فتح المحتوى",
                        style = MaterialTheme.typography.labelMedium,
                        color = vn.accentPrimary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = vn.accentPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = url,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
