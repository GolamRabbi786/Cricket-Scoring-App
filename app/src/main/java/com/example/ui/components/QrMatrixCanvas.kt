package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CricketTheme

/**
 * Deterministic high-contrast Canvas QR-style share matrix badge representing a live match
 * share code for quick visual verification & instant sharing.
 */
@Composable
fun QrMatrixBadge(
    code: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    foreground: Color = Color(0xFF061511),
    background: Color = Color.White
) {
    val gridSize = 15
    val cells = remember(code) { buildDeterministicMatrix(code.uppercase(), gridSize) }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(2.dp, Color(0xFF00FF87), RoundedCornerShape(14.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size - 16.dp)) {
            val cellW = this.size.width / gridSize
            val cellH = this.size.height / gridSize
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (cells[r][c]) {
                        drawRect(
                            color = foreground,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicMatrix(seedText: String, n: Int): Array<BooleanArray> {
    val matrix = Array(n) { BooleanArray(n) }

    fun drawFinder(row: Int, col: Int) {
        for (dr in 0..4) {
            for (dc in 0..4) {
                val r = row + dr
                val c = col + dc
                if (r in 0 until n && c in 0 until n) {
                    val isBorder = dr == 0 || dr == 4 || dc == 0 || dc == 4
                    val isCenter = dr == 2 && dc == 2
                    matrix[r][c] = isBorder || isCenter
                }
            }
        }
    }

    drawFinder(0, 0)
    drawFinder(0, n - 5)
    drawFinder(n - 5, 0)

    var hash = seedText.ifBlank { "BOUNDARY" }.hashCode().toLong() and 0xFFFFFFFFL
    for (r in 0 until n) {
        for (c in 0 until n) {
            val inFinder = (r < 6 && c < 6) || (r < 6 && c >= n - 6) || (r >= n - 6 && c < 6)
            if (inFinder) continue
            hash = (hash * 1664525L + 1013904223L + r * 31L + c * 17L) and 0xFFFFFFFFL
            matrix[r][c] = (hash and 1L) == 1L
        }
    }
    return matrix
}

@Composable
fun ShareQrCard(
    shareCode: String,
    matchTitle: String,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val accents = CricketTheme.accents
    val shareLink = "https://boundary.app/live/$shareCode"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accents.emerald.copy(alpha = 0.12f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accents.emerald.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            QrMatrixBadge(code = shareCode, size = 96.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("LIVE SHARE MATRIX", style = MaterialTheme.typography.labelSmall, color = accents.emerald)
                Text(shareCode, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = accents.gold)
                Text(matchTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(shareCode)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onShareClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(shareLink, style = MaterialTheme.typography.labelSmall, color = accents.cyanGlow, maxLines = 1)
            }
        }
    }
}
