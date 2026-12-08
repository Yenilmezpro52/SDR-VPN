package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserVpnPreferences
import com.example.model.ConnectionStatus
import com.example.model.TunnelTelemetry
import com.example.model.VpnServer
import com.example.ui.components.formatByteRate
import com.example.ui.components.formatElapsedDuration
import com.example.ui.components.formatTotalBytes
import com.example.ui.components.pingBadgeColor
import com.example.ui.components.statusAccentColor

@Composable
fun HomeScreen(
    telemetry: TunnelTelemetry,
    selectedServer: VpnServer,
    preferences: UserVpnPreferences,
    onToggleConnect: () -> Unit,
    onConnectFastest: () -> Unit,
    onOpenServers: () -> Unit,
    onRefreshIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTr = preferences.languageCode == "tr"
    val accentColor by animateColorAsState(
        targetValue = statusAccentColor(telemetry.status),
        animationSpec = tween(400),
        label = "statusAccent"
    )
    val activeServer = telemetry.activeServer ?: selectedServer

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Atmospheric world constellation mesh backdrop
        Image(
            painter = painterResource(id = R.drawable.img_world_mesh_1796756341913),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand Header + Ad-Free / Zero-Log Trust Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "SDR VPN",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SDR VPN",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (isTr) "Reklamsız • Sınırsız • Sıfır Kayıt" else "Ad-Free • Unlimited • Zero-Logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isTr) "KAYIT YOK" else "NO LOGS",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Connection Status Text & Timer
                Text(
                    text = when (telemetry.status) {
                        ConnectionStatus.CONNECTED -> if (isTr) "Şifreli Tünel Aktif" else "Encrypted Tunnel Active"
                        ConnectionStatus.CONNECTING -> if (isTr) "Güvenli Tünel Kuruluyor..." else "Establishing Tunnel..."
                        ConnectionStatus.DISCONNECTING -> if (isTr) "Bağlantı Kesiliyor..." else "Disconnecting..."
                        ConnectionStatus.ERROR -> if (isTr) "Bağlantı Hatası" else "Connection Error"
                        ConnectionStatus.DISCONNECTED -> if (isTr) "Bağlantıya Hazır" else "Ready to Connect"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (telemetry.status == ConnectionStatus.CONNECTED) {
                        formatElapsedDuration(telemetry.elapsedSeconds)
                    } else {
                        telemetry.errorMessage ?: if (isTr) {
                            "${preferences.protocol.displayName} • ${preferences.dnsProvider.displayName}"
                        } else {
                            "${preferences.protocol.displayName} • ${preferences.dnsProvider.displayName}"
                        }
                    },
                    style = if (telemetry.status == ConnectionStatus.CONNECTED) {
                        MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                            color = accentColor
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium.copy(
                            color = if (telemetry.status == ConnectionStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Hero Animated Pulse Connection Orb
                VpnConnectionOrb(
                    status = telemetry.status,
                    accentColor = accentColor,
                    isTr = isTr,
                    onClick = onToggleConnect
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Quick Actions Row: Fastest Server + Unlimited Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onConnectFastest,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fastest_server_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTr) "En Hızlıya Bağlan" else "Connect Fastest",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTr) "Sınırsız Kota" else "Unlimited Data",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Selected Country / Server Card
                Card(
                    onClick = onOpenServers,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_server_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeServer.flagEmoji,
                            fontSize = 30.sp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTr) "Seçili Ülke Konumu" else "Selected Location",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isTr) {
                                    "${activeServer.countryNameTr} • ${activeServer.city}"
                                } else {
                                    "${activeServer.countryNameEn} • ${activeServer.city}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeServer.isLiveRelay) {
                                    if (isTr) "Canlı Aktarım Düğümü (${activeServer.hostIp})" else "Live Relay Node (${activeServer.hostIp})"
                                } else {
                                    if (isTr) "Küresel DoH Hızlı Uç Noktası" else "Global DoH Fast Edge"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activeServer.pingMs != null) {
                            val pingColor = pingBadgeColor(activeServer.pingMs)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = pingColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${activeServer.pingMs} ms",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pingColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = if (isTr) "Ülkeleri aç" else "Open countries",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Real-time Telemetry Strip
                AnimatedVisibility(visible = telemetry.status == ConnectionStatus.CONNECTED) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TelemetryStatCard(
                                label = if (isTr) "İNDİRME" else "DOWNLOAD",
                                value = formatByteRate(telemetry.downloadBytesPerSec),
                                subValue = formatTotalBytes(telemetry.totalDownloadBytes),
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatCard(
                                label = if (isTr) "YÜKLEME" else "UPLOAD",
                                value = formatByteRate(telemetry.uploadBytesPerSec),
                                subValue = formatTotalBytes(telemetry.totalUploadBytes),
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TelemetryStatCard(
                                label = if (isTr) "ŞİFRELİ DNS" else "ENCRYPTED DNS",
                                value = "${telemetry.encryptedDnsQueriesCount}",
                                subValue = preferences.dnsProvider.primaryIp,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatCard(
                                label = if (isTr) "BANT GENİŞLİĞİ" else "BANDWIDTH",
                                value = if (isTr) "Sınırsız ∞" else "Unlimited ∞",
                                subValue = if (isTr) "Sıfır Kayıt (RAM)" else "Zero-Logs (RAM)",
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Public IP & Encryption Verification Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTr) "Mevcut Ağ & IP Durumu" else "Current Network & IP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = telemetry.publicIp ?: if (isTr) "Sorgulanıyor..." else "Checking...",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (telemetry.ispName != null) {
                                Text(
                                    text = "${telemetry.publicCountry.orEmpty()} • ${telemetry.ispName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshIp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_ip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = if (isTr) "IP bilgisini yenile" else "Refresh IP",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Protocol + Zero-Logs Mini Guarantees
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniFeaturePill(
                        icon = Icons.Rounded.Lock,
                        text = if (isTr) "AES / TLS 1.3 Şifreli" else "AES / TLS 1.3 Encrypted",
                        modifier = Modifier.weight(1f)
                    )
                    MiniFeaturePill(
                        icon = Icons.Rounded.Dns,
                        text = preferences.dnsProvider.displayName.substringBefore(" "),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun VpnConnectionOrb(
    status: ConnectionStatus,
    accentColor: androidx.compose.ui.graphics.Color,
    isTr: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseFraction"
    )
    val rotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationDeg"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (status == ConnectionStatus.CONNECTING) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orbScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(230.dp)
            .scale(buttonScale)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f

            // Concentric radar pulse waves when active or connecting
            if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) {
                val wave1Radius = baseRadius + (size.minDimension * 0.16f) * pulseFraction
                drawCircle(
                    color = accentColor.copy(alpha = (1f - pulseFraction) * 0.36f),
                    radius = wave1Radius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                val wave2Frac = (pulseFraction + 0.5f) % 1f
                val wave2Radius = baseRadius + (size.minDimension * 0.16f) * wave2Frac
                drawCircle(
                    color = accentColor.copy(alpha = (1f - wave2Frac) * 0.25f),
                    radius = wave2Radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Outer orbital arc
            drawArc(
                color = accentColor.copy(alpha = if (status == ConnectionStatus.DISCONNECTED) 0.28f else 0.78f),
                startAngle = if (status == ConnectionStatus.CONNECTING) rotationDeg else -90f,
                sweepAngle = if (status == ConnectionStatus.CONNECTING) 210f else 360f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.5.dp, accentColor.copy(alpha = 0.75f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag("vpn_connect_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.20f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = when (status) {
                            ConnectionStatus.CONNECTED -> if (isTr) "VPN Bağlantısını Kes" else "Disconnect VPN"
                            else -> if (isTr) "VPN Bağlan" else "Connect VPN"
                        },
                        tint = accentColor,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (status) {
                            ConnectionStatus.CONNECTED -> if (isTr) "BAĞLI" else "CONNECTED"
                            ConnectionStatus.CONNECTING -> if (isTr) "BAĞLANIYOR" else "CONNECTING"
                            ConnectionStatus.DISCONNECTING -> if (isTr) "KESİLİYOR" else "STOPPING"
                            else -> if (isTr) "BAĞLAN" else "CONNECT"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatCard(
    label: String,
    value: String,
    subValue: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniFeaturePill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
