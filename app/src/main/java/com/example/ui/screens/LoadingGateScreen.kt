package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Punishment
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlGreenDeep
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.BrawlRedDeep
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.CyanSpark

enum class GateBlocker { NONE, OFFLINE, MAINTENANCE, BANNED }

@Composable
fun LoadingGateScreen(
    progress: Float,
    statusText: String,
    blocker: GateBlocker,
    maintenanceMessage: String,
    activeBan: Punishment?,
    canBypassMaintenance: Boolean,
    onRetry: () -> Unit,
    onPlayOfflineGuest: () -> Unit,
    onBypassMaintenance: () -> Unit,
    onSignOut: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_loading_arena) else null
    val shimmer by rememberInfiniteTransition(label = "load_bar").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "load_shimmer"
    )

    Box(modifier = Modifier.fillMaxSize().background(ArenaInk)) {
        AsyncImage(
            model = R.drawable.img_loading_arena,
            contentDescription = "DenizBrawl arena arka planı",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Gradient scrim for sharp comic legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ArenaInk.copy(alpha = 0.55f),
                            Color.Transparent,
                            ArenaInk.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Game Logo Title
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(BrawlGold)
                        .border(4.dp, ArenaInk, RoundedCornerShape(18.dp))
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "DENİZBRAWL",
                        color = ArenaInk,
                        style = MaterialTheme.typography.displayLarge
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "3v3 & BATTLE ROYALE ARENA",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Blocker panel or Loading bar
            when (blocker) {
                GateBlocker.OFFLINE -> ComicCard(
                    containerColor = ArenaNavySurface,
                    borderColor = BrawlOrange
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = BrawlOrange, modifier = Modifier.size(44.dp))
                        Text("Bağlantı Yok!", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Sunucuya bağlanılamıyor. İnternet bağlantını kontrol et veya misafir olarak çevrimdışı pratik yap.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        ComicButton(
                            text = "TEKRAR DENE",
                            onClick = onRetry,
                            testTag = "loading_retry_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ComicButton(
                            text = "MİSAFİR PRATİK",
                            onClick = onPlayOfflineGuest,
                            containerColor = BrawlGreen,
                            bevelColor = BrawlGreenDeep,
                            testTag = "loading_guest_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                GateBlocker.MAINTENANCE -> ComicCard(
                    containerColor = ArenaNavySurface,
                    borderColor = BrawlGold
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = BrawlGold, modifier = Modifier.size(44.dp))
                        Text("Bakım Molası!", color = BrawlGold, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = maintenanceMessage,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        ComicButton(
                            text = "YENİDEN KONTROL ET",
                            onClick = onRetry,
                            testTag = "maintenance_retry_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (canBypassMaintenance) {
                            ComicButton(
                                text = "YETKİLİ GİRİŞİ",
                                onClick = onBypassMaintenance,
                                containerColor = CyanSpark,
                                bevelColor = Color(0xFF0B8AC9),
                                testTag = "maintenance_bypass_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                GateBlocker.BANNED -> ComicCard(
                    containerColor = ArenaNavySurface,
                    borderColor = BrawlRed
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeBan?.popupTitle() ?: "Engellendin!",
                            color = BrawlRed,
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = activeBan?.popupMessage() ?: "Hesabın kural ihlali nedeniyle engellendi.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        ComicButton(
                            text = "YENİDEN KONTROL ET",
                            onClick = onRetry,
                            containerColor = BrawlGold,
                            bevelColor = BrawlGoldShadow,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ComicButton(
                            text = "FARKLI HESAP",
                            onClick = onSignOut,
                            containerColor = BrawlRed,
                            bevelColor = BrawlRedDeep,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                GateBlocker.NONE -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$statusText %${(progress.coerceIn(0f, 1f) * 100).toInt()}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(ArenaNavyDark)
                            .border(3.dp, ArenaInk, RoundedCornerShape(13.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                                .height(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(BrawlOrange, BrawlGold, BrawlOrange.copy(alpha = 0.7f + 0.3f * shimmer))
                                    )
                                )
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "İpucu: Hiperşarj ve Aksesuarları savaşta kullan!",
                        color = BrawlGold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
