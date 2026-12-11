package com.belajar.spoint.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.SportType
import com.belajar.spoint.ui.theme.WarmAmber

@Composable
fun SplitsBarChart(
    splits: List<KmSplit>,
    sportType: SportType,
    language: AppLanguage = AppLanguage.INDONESIAN,
    modifier: Modifier = Modifier
) {
    if (splits.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (language == AppLanguage.ENGLISH)
                    "No 1 km segments recorded in this session yet."
                else "Belum ada segmen 1 km yang tercatat pada sesi ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    // For both Cycling (higher km/h = faster) and Running (higher speed = faster pace),
    // bar length is proportional to avgSpeedKmh so faster splits always have longer bars.
    val maxSpeed = splits.maxOf { it.avgSpeedKmh }.coerceAtLeast(1.0)
    val fastestIndex = splits.filter { !it.isPartial }
        .maxByOrNull { it.avgSpeedKmh }?.kmIndex
        ?: splits.maxByOrNull { it.avgSpeedKmh }?.kmIndex

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        splits.forEach { split ->
            val fraction = (split.avgSpeedKmh / maxSpeed).toFloat().coerceIn(0.18f, 1f)
            val isFastest = split.kmIndex == fastestIndex && splits.size > 1
            val labelText = if (split.isPartial) "Km ${split.kmIndex}*" else "Km ${split.kmIndex}"
            val valueText = when (sportType) {
                SportType.CYCLING -> "${Formatters.formatSpeedKmh(split.avgSpeedKmh)} ${Formatters.speedUnit(language)}"
                SportType.RUNNING, SportType.WALKING -> "${Formatters.formatPace(split.paceSecondsPerKm)} /km"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isFastest) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(52.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isFastest) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    modifier = Modifier.width(86.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isFastest) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Tercepat",
                            tint = WarmAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isFastest) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
