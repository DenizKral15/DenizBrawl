package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.LiveMatch
import com.example.ui.theme.ArenaGroundDark
import com.example.ui.theme.ArenaGroundLight
import com.example.ui.theme.ArenaInk
import com.example.ui.theme.ArenaPoison
import com.example.ui.theme.BrawlGold
import com.example.ui.theme.BrawlGreen
import com.example.ui.theme.BrawlRed
import com.example.ui.theme.ComicPillBadge
import com.example.ui.theme.CyanSpark

@Composable
fun LiveSpectateArena(match: LiveMatch, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ComicPillBadge(text = "CANLI İZLEME • ${match.modeLabel}", backgroundColor = BrawlRed)
            Text(
                text = "Mavi ${match.blueScore} - ${match.redScore} Kırmızı (${match.timeLeftSec}s)",
                color = BrawlGold,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaGroundLight)
                .border(3.dp, ArenaInk, RoundedCornerShape(14.dp))
        ) {
            // Simple arena grid
            val cols = 7
            val rows = 9
            val tw = size.width / cols
            val th = size.height / rows
            for (c in 0 until cols) {
                for (r in 0 until rows) {
                    if ((c + r) % 2 == 1) {
                        drawRect(ArenaGroundDark, Offset(c * tw, r * th), Size(tw, th))
                    }
                }
            }
            // Storm ring for showdown
            if (match.modeId.startsWith("SHOWDOWN")) {
                val radius = (size.minDimension * 0.55f) * match.stormRadiusRatio.toFloat().coerceIn(0.15f, 1.2f)
                drawCircle(
                    color = ArenaPoison.copy(alpha = 0.8f),
                    radius = radius,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(6f)
                )
            }
            // Entities parsed from live telemetry string
            match.entitiesSummary.split(";").forEach { token ->
                val parts = token.split(",")
                if (parts.size >= 4) {
                    val team = parts[0].toIntOrNull() ?: 1
                    val nx = parts[1].toFloatOrNull() ?: 0.5f
                    val ny = parts[2].toFloatOrNull() ?: 0.5f
                    val hpPct = (parts[3].toIntOrNull() ?: 100) / 100f
                    val x = nx * size.width
                    val y = ny * size.height
                    val col = if (team == 0) CyanSpark else BrawlRed
                    drawCircle(col, radius = 9f, center = Offset(x, y))
                    drawCircle(ArenaInk, radius = 9f, center = Offset(x, y), style = Stroke(2.5f))
                    drawRect(ArenaInk, Offset(x - 10f, y - 15f), Size(20f, 4f))
                    drawRect(BrawlGreen, Offset(x - 9f, y - 14f), Size(18f * hpPct.coerceIn(0f, 1f), 2f))
                }
            }
        }
    }
}
