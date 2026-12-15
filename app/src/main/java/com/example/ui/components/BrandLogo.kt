package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun AbirMoviesBrandMark(
    modifier: Modifier = Modifier,
    showWordmark: Boolean = true,
    compact: Boolean = false
) {
    val boxSize = if (compact) 32.dp else 44.dp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(boxSize)
                .clip(RoundedCornerShape(if (compact) 8.dp else 11.dp))
                .background(ObsidianBlack)
                .border(1.dp, HairlineBorder, RoundedCornerShape(if (compact) 8.dp else 11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(boxSize * 0.62f)) {
                val w = size.width
                val h = size.height
                // Minimalist geometric "A" frame
                val aPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.88f)
                    lineTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.88f)
                }
                drawPath(
                    path = aPath,
                    color = PureWhite,
                    style = Stroke(
                        width = w * 0.14f,
                        cap = StrokeCap.Square,
                        join = StrokeJoin.Miter
                    )
                )
                // Inner play triangle
                val playPath = Path().apply {
                    moveTo(w * 0.44f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.82f)
                    lineTo(w * 0.72f, h * 0.67f)
                    close()
                }
                drawPath(path = playPath, color = PureWhite)
            }
        }
        if (showWordmark) {
            Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
            Text(
                text = "ABIR MOVIES",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (compact) 1.4.sp else 2.2.sp,
                color = PureWhite
            )
        }
    }
}
