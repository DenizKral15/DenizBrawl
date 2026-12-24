package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaNavyDark
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlGreenDeep
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.CyanSparkDeep

@Composable
fun AuthScreen(
    isGuestActive: Boolean,
    errorMessage: String?,
    onAuthSuccess: (desiredUsername: String, wipedGuest: Boolean) -> Unit,
    onContinueAsGuest: (desiredUsername: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_loading_arena) else null

    var usernameInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showGuestWipeConfirm by remember { mutableStateOf(false) }

    val launchGoogleSignIn: (Boolean) -> Unit = { wipedGuest ->
        isLoading = true
        localError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(usernameInput.trim().ifBlank { "Savaşçı" }, wipedGuest)
            },
            onAuthError = { msg ->
                isLoading = false
                localError = msg
            },
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(ArenaInk)) {
        AsyncImage(
            model = R.drawable.img_loading_arena,
            contentDescription = "DenizBrawl giriş arka planı",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ArenaInk.copy(alpha = 0.5f), ArenaInk.copy(alpha = 0.72f), ArenaInk.copy(alpha = 0.92f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(BrawlGold)
                    .border(4.dp, ArenaInk, RoundedCornerShape(18.dp))
                    .padding(horizontal = 22.dp, vertical = 8.dp)
            ) {
                Text("DENİZBRAWL İD", color = ArenaInk, style = MaterialTheme.typography.displaySmall)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Hesabını buluta bağla, kulüplere katıl ve tüm savaşçıları topla!",
                color = Color(0xFFE0EAFF),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))

            ComicCard(containerColor = ArenaNavySurface, borderColor = ArenaInk, borderWidth = 4.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Kullanıcı Adı (Kayıt / Misafir)",
                        color = BrawlGold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { if (it.length <= 24) usernameInput = it },
                        singleLine = true,
                        placeholder = { Text("Örn: DenizKral") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrawlGold,
                            unfocusedBorderColor = CyanSpark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = ArenaNavyDark,
                            unfocusedContainerColor = ArenaNavyDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val shownError = localError ?: errorMessage
                    if (!shownError.isNullOrBlank()) {
                        Text(
                            text = shownError,
                            color = BrawlRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (isLoading) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = BrawlGold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.size(10.dp))
                            Text("Google ile bağlanılıyor...", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        ComicButton(
                            text = "GOOGLE İLE GİRİŞ / KAYIT",
                            onClick = {
                                if (isGuestActive) showGuestWipeConfirm = true
                                else launchGoogleSignIn(false)
                            },
                            leadingIcon = Icons.Default.VerifiedUser,
                            containerColor = BrawlGold,
                            bevelColor = BrawlGoldShadow,
                            testTag = "google_signin_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ComicButton(
                            text = "MİSAFİR OLARAK OYNA",
                            onClick = {
                                onContinueAsGuest(usernameInput.trim().ifBlank { "Misafir" })
                            },
                            leadingIcon = Icons.Default.SportsEsports,
                            containerColor = CyanSpark,
                            bevelColor = CyanSparkDeep,
                            testTag = "guest_play_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        "Not: İlk giriş yapan DenizBrawl İD hesabı otomatik Owner olur. E-posta doğrulaması yerine Google Güvenli Giriş kullanılır.",
                        color = Color(0xFFB5C7EE),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showGuestWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showGuestWipeConfirm = false },
            containerColor = ArenaNavySurface,
            title = { Text("Misafir İlerlemesi Silinecek!", color = BrawlOrange, style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "DenizBrawl İD hesabına geçtiğinde mevcut misafir ilerlemen tamamen silinir. Devam etmek istiyor musun?",
                    color = Color.White
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGuestWipeConfirm = false
                    launchGoogleSignIn(true)
                }) {
                    Text("Evet, Hesaba Geç", color = BrawlGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestWipeConfirm = false }) {
                    Text("Vazgeç", color = Color.LightGray)
                }
            }
        )
    }
}
