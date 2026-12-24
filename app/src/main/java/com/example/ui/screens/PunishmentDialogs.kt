package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Punishment
import com.example.model.PunishmentType
import com.example.ui.theme.ArenaCream
import com.example.ui.theme.ArenaCreamText
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGoldShadow
import com.example.ui.theme.BrawlOrange
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.BrawlRedDeep
import com.example.ui.theme.ComicButton
import com.example.ui.theme.ComicCard

@Composable
fun PunishmentPopupDialog(
    punishment: Punishment,
    dismissible: Boolean,
    buttonText: String,
    onConfirm: () -> Unit
) {
    val type = PunishmentType.safeParse(punishment.type)
    val accent = when (type) {
        PunishmentType.BAN -> BrawlRed
        PunishmentType.MUTE -> BrawlOrange
        PunishmentType.WARN -> BrawlGold
    }
    val icon = when (type) {
        PunishmentType.BAN -> Icons.Default.Block
        PunishmentType.MUTE -> Icons.Default.MicOff
        PunishmentType.WARN -> Icons.Default.Warning
    }

    Dialog(
        onDismissRequest = { if (dismissible) onConfirm() },
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible)
    ) {
        ComicCard(
            containerColor = ArenaCream,
            borderColor = ArenaInk,
            shadowColor = ArenaInk,
            borderWidth = 4.dp,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(3.dp, ArenaInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = ArenaInk, modifier = Modifier.size(34.dp))
                }
                Text(
                    text = punishment.popupTitle(),
                    color = ArenaCreamText,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = punishment.popupMessage(),
                    color = Color(0xFF332912),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                ComicButton(
                    text = buttonText,
                    onClick = onConfirm,
                    containerColor = if (type == PunishmentType.BAN) BrawlRed else BrawlGold,
                    bevelColor = if (type == PunishmentType.BAN) BrawlRedDeep else BrawlGoldShadow,
                    contentColor = if (type == PunishmentType.BAN) Color.White else ArenaInk,
                    testTag = "punishment_confirm_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun SessionConflictDialog(
    onReconnect: () -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        ComicCard(
            containerColor = ArenaCream,
            borderColor = ArenaInk,
            borderWidth = 4.dp,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(BrawlRed)
                        .border(3.dp, ArenaInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.DevicesOther, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Text(
                    text = "Bağlantı Kesildi",
                    color = ArenaCreamText,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bağlantı kesildi: Bu hesaba başka bir cihaz bağlanıyor!",
                    color = Color(0xFF332912),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                ComicButton(
                    text = "TEKRAR BAĞLAN",
                    onClick = onReconnect,
                    containerColor = BrawlGold,
                    bevelColor = BrawlGoldShadow,
                    testTag = "session_reconnect_button",
                    modifier = Modifier.fillMaxWidth()
                )
                ComicButton(
                    text = "ÇIKIŞ YAP",
                    onClick = onSignOut,
                    containerColor = BrawlRed,
                    bevelColor = BrawlRedDeep,
                    contentColor = Color.White,
                    testTag = "session_signout_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
