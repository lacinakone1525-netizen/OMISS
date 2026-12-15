package com.example.ui.phone

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun InteractiveAppIcon(
    appId: PhoneAppId,
    badgeCount: Int = 0,
    showWorkBadge: Boolean = false,
    showPrivateBadge: Boolean = false,
    showLabel: Boolean = true,
    iconSize: Dp = 58.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "app_icon_scale",
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("app_icon_${appId.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        ) {
            AppIconArtwork(
                appId = appId,
                size = iconSize,
            )

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (showWorkBadge || showPrivateBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (showWorkBadge) Color(0xFF0284C7) else Color(0xFF059669))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (showWorkBadge) Icons.Rounded.Work else Icons.Rounded.Shield,
                        contentDescription = if (showWorkBadge) "Travail" else "Privé",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = appId.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun AppIconArtwork(
    appId: PhoneAppId,
    size: Dp = 58.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.25f)),
                ),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (appId) {
            PhoneAppId.PHONE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.MESSAGES -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        val bubblePath = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = w * 0.20f,
                                    top = h * 0.22f,
                                    right = w * 0.80f,
                                    bottom = h * 0.68f,
                                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                                ),
                            )
                            moveTo(w * 0.30f, h * 0.66f)
                            lineTo(w * 0.22f, h * 0.80f)
                            lineTo(w * 0.44f, h * 0.68f)
                            close()
                        }
                        drawPath(path = bubblePath, color = Color.White)
                        drawLine(Color(0xFF1D4ED8), Offset(w * 0.32f, h * 0.39f), Offset(w * 0.68f, h * 0.39f), w * 0.06f, StrokeCap.Round)
                        drawLine(Color(0xFF1D4ED8), Offset(w * 0.32f, h * 0.52f), Offset(w * 0.58f, h * 0.52f), w * 0.06f, StrokeCap.Round)
                    }
                }
            }

            PhoneAppId.GALLERY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val cx = w / 2f
                        val cy = this.size.height / 2f
                        val r = w * 0.21f
                        drawArc(Color(0xFFEA4335), 180f, 180f, true, Offset(cx - r, cy - r * 1.55f), Size(r * 1.9f, r * 1.9f))
                        drawArc(Color(0xFFFBBC04), 270f, 180f, true, Offset(cx - r * 0.35f, cy - r), Size(r * 1.9f, r * 1.9f))
                        drawArc(Color(0xFF34A853), 0f, 180f, true, Offset(cx - r * 0.9f, cy - r * 0.35f), Size(r * 1.9f, r * 1.9f))
                        drawArc(Color(0xFF4285F4), 90f, 180f, true, Offset(cx - r * 1.55f, cy - r * 0.9f), Size(r * 1.9f, r * 1.9f))
                        drawCircle(Color.White, w * 0.07f, Offset(cx, cy))
                    }
                }
            }

            PhoneAppId.VAULT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFF59E0B))),
                            radius = this.size.minDimension * 0.38f,
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            style = Stroke(width = this.size.minDimension * 0.06f),
                        )
                    }
                    Icon(Icons.Rounded.Lock, contentDescription = appId.title, tint = Color(0xFFFBBF24), modifier = Modifier.size(size * 0.42f))
                }
            }

            PhoneAppId.CAMERA -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF3F3F46), Color(0xFF18181B)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        val r = this.size.minDimension
                        drawCircle(Color(0xFF52525B), r * 0.36f, Offset(cx, cy))
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFF38BDF8), Color(0xFF1E3A8A), Color(0xFF09090B))),
                            radius = r * 0.25f,
                            center = Offset(cx, cy),
                        )
                        drawCircle(Color.White.copy(alpha = 0.7f), r * 0.055f, Offset(cx - r * 0.08f, cy - r * 0.08f))
                        drawCircle(Color(0xFFF59E0B), r * 0.045f, Offset(cx + r * 0.26f, cy - r * 0.26f))
                    }
                }
            }

            PhoneAppId.RECORDER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.MUSIC -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF9D174D)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.58f))
                }
            }

            PhoneAppId.WEATHER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0369A1)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        drawCircle(Color(0xFFFBBF24), w * 0.19f, Offset(w * 0.64f, h * 0.34f))
                        drawCircle(Color.White, w * 0.18f, Offset(w * 0.42f, h * 0.56f))
                        drawCircle(Color.White, w * 0.14f, Offset(w * 0.58f, h * 0.60f))
                        drawRoundRect(Color.White, Offset(w * 0.26f, h * 0.54f), Size(w * 0.46f, h * 0.20f), CornerRadius(w * 0.1f, w * 0.1f))
                    }
                }
            }

            PhoneAppId.NOTES -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        drawRoundRect(Color.White, Offset(w * 0.22f, h * 0.18f), Size(w * 0.56f, h * 0.64f), CornerRadius(w * 0.08f, w * 0.08f))
                        for (row in 0..2) {
                            val y = h * (0.34f + row * 0.14f)
                            drawLine(Color(0xFFD97706), Offset(w * 0.31f, y), Offset(w * (if (row == 2) 0.56f else 0.69f), y), w * 0.055f, StrokeCap.Round)
                        }
                    }
                }
            }

            PhoneAppId.CLOCK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF4338CA), Color(0xFF1E1B4B)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        val r = this.size.minDimension * 0.34f
                        drawCircle(Color.White, r, Offset(cx, cy))
                        drawLine(Color(0xFF1E1B4B), Offset(cx, cy), Offset(cx - r * 0.35f, cy - r * 0.35f), r * 0.18f, StrokeCap.Round)
                        drawLine(Color(0xFF1E1B4B), Offset(cx, cy), Offset(cx + r * 0.55f, cy - r * 0.25f), r * 0.13f, StrokeCap.Round)
                        drawLine(Color(0xFFF59E0B), Offset(cx, cy), Offset(cx, cy + r * 0.58f), r * 0.08f, StrokeCap.Round)
                        drawCircle(Color(0xFFF59E0B), r * 0.12f, Offset(cx, cy))
                    }
                }
            }

            PhoneAppId.CALCULATOR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1F2937)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val pad = w * 0.18f
                        val gap = w * 0.08f
                        val btnSize = (w - pad * 2 - gap) / 2f
                        drawRoundRect(Color(0xFF374151), Offset(pad, pad), Size(btnSize, btnSize), CornerRadius(w * 0.07f, w * 0.07f))
                        drawRoundRect(Color(0xFF374151), Offset(pad + btnSize + gap, pad), Size(btnSize, btnSize), CornerRadius(w * 0.07f, w * 0.07f))
                        drawRoundRect(Color(0xFF374151), Offset(pad, pad + btnSize + gap), Size(btnSize, btnSize), CornerRadius(w * 0.07f, w * 0.07f))
                        drawRoundRect(Color(0xFFF97316), Offset(pad + btnSize + gap, pad + btnSize + gap), Size(btnSize, btnSize), CornerRadius(w * 0.07f, w * 0.07f))
                        val stroke = w * 0.045f
                        val c1x = pad + btnSize / 2f
                        val c1y = pad + btnSize / 2f
                        drawLine(Color.White, Offset(c1x - btnSize * 0.25f, c1y), Offset(c1x + btnSize * 0.25f, c1y), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c1x, c1y - btnSize * 0.25f), Offset(c1x, c1y + btnSize * 0.25f), stroke, StrokeCap.Round)
                        val c2x = pad + btnSize + gap + btnSize / 2f
                        drawLine(Color.White, Offset(c2x - btnSize * 0.25f, c1y), Offset(c2x + btnSize * 0.25f, c1y), stroke, StrokeCap.Round)
                        val c3y = pad + btnSize + gap + btnSize / 2f
                        drawLine(Color.White, Offset(c1x - btnSize * 0.2f, c3y - btnSize * 0.2f), Offset(c1x + btnSize * 0.2f, c3y + btnSize * 0.2f), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c1x + btnSize * 0.2f, c3y - btnSize * 0.2f), Offset(c1x - btnSize * 0.2f, c3y + btnSize * 0.2f), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c2x - btnSize * 0.23f, c3y - btnSize * 0.12f), Offset(c2x + btnSize * 0.23f, c3y - btnSize * 0.12f), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c2x - btnSize * 0.23f, c3y + btnSize * 0.12f), Offset(c2x + btnSize * 0.23f, c3y + btnSize * 0.12f), stroke, StrokeCap.Round)
                    }
                }
            }

            PhoneAppId.FILES -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF0F766E)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.CONTACTS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFC2410C)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.CALENDAR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                ) {
                    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .weight(0.35f)
                                .fillMaxSize()
                                .background(Color(0xFF2563EB)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("DÉC", color = Color.White, fontSize = (size.value * 0.17f).sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.65f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("13", color = Color(0xFF1E1B2E), fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            PhoneAppId.TASKS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF3730A3)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.SETTINGS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF334155)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.MEMORY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF047857)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.HARDWARE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF4338CA)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DeveloperBoard, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.STORE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        val left = w * 0.27f
                        val right = w * 0.80f
                        val top = h * 0.21f
                        val bottom = h * 0.79f
                        val midY = h * 0.50f
                        val midX = w * 0.62f

                        val topTri = Path().apply {
                            moveTo(left, top)
                            lineTo(midX, midY)
                            lineTo(left, midY)
                            close()
                        }
                        drawPath(topTri, color = Color(0xFF22C55E))

                        val bottomTri = Path().apply {
                            moveTo(left, midY)
                            lineTo(midX, midY)
                            lineTo(left, bottom)
                            close()
                        }
                        drawPath(bottomTri, color = Color(0xFF3B82F6))

                        val tipTri = Path().apply {
                            moveTo(midX, midY)
                            lineTo(right, midY)
                            lineTo(left, bottom)
                            close()
                        }
                        drawPath(tipTri, color = Color(0xFFEF4444))

                        val upperTip = Path().apply {
                            moveTo(left, top)
                            lineTo(right, midY)
                            lineTo(midX, midY)
                            close()
                        }
                        drawPath(upperTip, color = Color(0xFFF59E0B))
                    }
                }
            }

            PhoneAppId.WEB_APP -> {
                AsyncDrawableImage(
                    resId = R.drawable.img_brand_emblem_1796906338216,
                    contentDescription = appId.title,
                    maxDimensionPx = 256,
                    placeholderColors = listOf(Color(0xFF1E1B2E), Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}
