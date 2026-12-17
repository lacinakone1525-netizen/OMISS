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
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.drawscope.rotate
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
        targetValue = if (isPressed) 1.12f else 1.0f,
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
                        .background(Color(0xFFFF453A))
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
                        .background(if (showWorkBadge) Color(0xFF0381FE) else Color(0xFF10B981))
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
    // One UI signature "Squircle" silhouette
    val shape = RoundedCornerShape(size * 0.36f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.Black.copy(alpha = 0.18f)),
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
                        .background(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.52f))
                }
            }

            PhoneAppId.MESSAGES -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0381FE)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        val bubblePath = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = w * 0.19f,
                                    top = h * 0.22f,
                                    right = w * 0.81f,
                                    bottom = h * 0.68f,
                                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                                ),
                            )
                            moveTo(w * 0.28f, h * 0.66f)
                            lineTo(w * 0.21f, h * 0.81f)
                            lineTo(w * 0.43f, h * 0.68f)
                            close()
                        }
                        drawPath(path = bubblePath, color = Color.White)
                        val dotY = h * 0.45f
                        drawCircle(Color(0xFF0381FE), w * 0.045f, Offset(w * 0.36f, dotY))
                        drawCircle(Color(0xFF0381FE), w * 0.045f, Offset(w * 0.50f, dotY))
                        drawCircle(Color(0xFF0381FE), w * 0.045f, Offset(w * 0.64f, dotY))
                    }
                }
            }

            PhoneAppId.GALLERY -> {
                // Signature Samsung Gallery 6-petal flower
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFFF5F7E), Color(0xFFE11D48)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val cx = w / 2f
                        val cy = this.size.height / 2f
                        val petalOffset = w * 0.16f
                        val petalW = w * 0.19f
                        val petalH = w * 0.32f
                        for (i in 0 until 6) {
                            rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.94f),
                                    topLeft = Offset(cx - petalW / 2f, cy - petalOffset - petalH / 2f),
                                    size = Size(petalW, petalH),
                                    cornerRadius = CornerRadius(petalW / 2f, petalW / 2f),
                                )
                            }
                        }
                        drawCircle(Color(0xFFE11D48), w * 0.08f, Offset(cx, cy))
                    }
                }
            }

            PhoneAppId.VAULT -> {
                // Samsung Knox / Secure Folder style shield
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E1B4B)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(Color(0xFF60A5FA), Color(0xFF93C5FD), Color(0xFF2563EB), Color(0xFF60A5FA))),
                            radius = this.size.minDimension * 0.38f,
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            style = Stroke(width = this.size.minDimension * 0.055f),
                        )
                    }
                    Icon(Icons.Rounded.Shield, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.44f))
                }
            }

            PhoneAppId.CAMERA -> {
                // Signature Samsung Galaxy crimson camera icon
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        val r = this.size.minDimension
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(cx - r * 0.30f, cy - r * 0.22f),
                            size = Size(r * 0.60f, r * 0.44f),
                            cornerRadius = CornerRadius(r * 0.11f, r * 0.11f),
                        )
                        drawCircle(Color(0xFF991B1B), r * 0.135f, Offset(cx, cy))
                        drawCircle(Color(0xFF1E293B), r * 0.095f, Offset(cx, cy))
                        drawCircle(Color.White.copy(alpha = 0.75f), r * 0.035f, Offset(cx - r * 0.035f, cy - r * 0.035f))
                        drawCircle(Color(0xFFF59E0B), r * 0.032f, Offset(cx + r * 0.18f, cy - r * 0.12f))
                    }
                }
            }

            PhoneAppId.RECORDER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.MUSIC -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF6D28D9)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.WEATHER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF0284C7)))),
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
                        .background(Brush.linearGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        drawRoundRect(Color.White, Offset(w * 0.22f, h * 0.18f), Size(w * 0.56f, h * 0.64f), CornerRadius(w * 0.08f, w * 0.08f))
                        for (row in 0..2) {
                            val y = h * (0.34f + row * 0.14f)
                            drawLine(Color(0xFFEA580C), Offset(w * 0.31f, y), Offset(w * (if (row == 2) 0.56f else 0.69f), y), w * 0.055f, StrokeCap.Round)
                        }
                    }
                }
            }

            PhoneAppId.CLOCK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        val r = this.size.minDimension * 0.34f
                        drawCircle(Color.White, r, Offset(cx, cy))
                        drawLine(Color(0xFF1E3A8A), Offset(cx, cy), Offset(cx - r * 0.35f, cy - r * 0.35f), r * 0.18f, StrokeCap.Round)
                        drawLine(Color(0xFF1E3A8A), Offset(cx, cy), Offset(cx + r * 0.55f, cy - r * 0.25f), r * 0.13f, StrokeCap.Round)
                        drawLine(Color(0xFFEF4444), Offset(cx, cy), Offset(cx, cy + r * 0.58f), r * 0.08f, StrokeCap.Round)
                        drawCircle(Color(0xFFEF4444), r * 0.12f, Offset(cx, cy))
                    }
                }
            }

            PhoneAppId.CALCULATOR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF0D9488)))),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val pad = w * 0.18f
                        val gap = w * 0.08f
                        val btnSize = (w - pad * 2 - gap) / 2f
                        drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(pad, pad), Size(btnSize, btnSize), CornerRadius(w * 0.08f, w * 0.08f))
                        drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(pad + btnSize + gap, pad), Size(btnSize, btnSize), CornerRadius(w * 0.08f, w * 0.08f))
                        drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(pad, pad + btnSize + gap), Size(btnSize, btnSize), CornerRadius(w * 0.08f, w * 0.08f))
                        drawRoundRect(Color.White, Offset(pad + btnSize + gap, pad + btnSize + gap), Size(btnSize, btnSize), CornerRadius(w * 0.08f, w * 0.08f))
                        val stroke = w * 0.048f
                        val c1x = pad + btnSize / 2f
                        val c1y = pad + btnSize / 2f
                        drawLine(Color.White, Offset(c1x - btnSize * 0.25f, c1y), Offset(c1x + btnSize * 0.25f, c1y), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c1x, c1y - btnSize * 0.25f), Offset(c1x, c1y + btnSize * 0.25f), stroke, StrokeCap.Round)
                        val c2x = pad + btnSize + gap + btnSize / 2f
                        drawLine(Color.White, Offset(c2x - btnSize * 0.25f, c1y), Offset(c2x + btnSize * 0.25f, c1y), stroke, StrokeCap.Round)
                        val c3y = pad + btnSize + gap + btnSize / 2f
                        drawLine(Color.White, Offset(c1x - btnSize * 0.2f, c3y - btnSize * 0.2f), Offset(c1x + btnSize * 0.2f, c3y + btnSize * 0.2f), stroke, StrokeCap.Round)
                        drawLine(Color.White, Offset(c1x + btnSize * 0.2f, c3y - btnSize * 0.2f), Offset(c1x - btnSize * 0.2f, c3y + btnSize * 0.2f), stroke, StrokeCap.Round)
                        drawLine(Color(0xFF0D9488), Offset(c2x - btnSize * 0.23f, c3y - btnSize * 0.12f), Offset(c2x + btnSize * 0.23f, c3y - btnSize * 0.12f), stroke, StrokeCap.Round)
                        drawLine(Color(0xFF0D9488), Offset(c2x - btnSize * 0.23f, c3y + btnSize * 0.12f), Offset(c2x + btnSize * 0.23f, c3y + btnSize * 0.12f), stroke, StrokeCap.Round)
                    }
                }
            }

            PhoneAppId.FILES -> {
                // Iconic Samsung My Files amber folder
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.CONTACTS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEA580C)))),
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
                                .background(Color(0xFF0381FE)),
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
                            Text("15", color = Color(0xFF0F172A), fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            PhoneAppId.TASKS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF4338CA)))),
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
                    Icon(Icons.Rounded.Shield, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.CLOUD -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0381FE)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Cloud, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.56f))
                }
            }

            PhoneAppId.HARDWARE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DeveloperBoard, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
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

            PhoneAppId.SHOP -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF065F46)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.SITE_BUILDER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF4F46E5)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = appId.title, tint = Color.White, modifier = Modifier.size(size * 0.54f))
                }
            }

            PhoneAppId.ANTI_THEFT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF0F172A)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        drawCircle(
                            color = Color(0xFF34D399).copy(alpha = 0.24f),
                            radius = this.size.minDimension * 0.42f,
                            center = c,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        drawCircle(
                            color = Color(0xFF34D399).copy(alpha = 0.42f),
                            radius = this.size.minDimension * 0.28f,
                            center = c,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = appId.title,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(size * 0.48f),
                    )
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
