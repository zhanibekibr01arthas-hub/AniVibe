package kz.anivibe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val profileDate = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm")

internal fun profileTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(profileDate)

@Composable
internal fun ProfileStats(stats: List<LibraryStats>, details: Boolean, toggle: () -> Unit) {
    val anime = stats.firstOrNull { it.type == "anime" }
    val manga = stats.firstOrNull { it.type == "manga" }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        listOf(
            "Жинақта" to stats.sumOf { it.titles },
            "Серия" to (anime?.units ?: 0L),
            "Тарау" to (manga?.units ?: 0L)
        ).forEach { (label, number) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(number.toString(), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = colors.primary)
                Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
    TextButton(onClick = toggle, modifier = Modifier.fillMaxWidth()) {
        Text(if (details) "Статистиканы жасыру" else "Толық статистика")
        Icon(if (details) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null)
    }
    if (details) {
        StatLine("", "Аниме", "Манга")
        StatLine("Жинақта", anime?.titles, manga?.titles)
        StatLine("Таңдаулы", anime?.favorites, manga?.favorites)
        StatLine("Басталған", anime?.inProgress, manga?.inProgress)
        StatLine("Аяқталған", anime?.completed, manga?.completed)
        StatLine("Жоспарда", anime?.planned, manga?.planned)
    }
}

@Composable
private fun StatLine(label: String, anime: Any?, manga: Any?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.weight(1.7f), style = MaterialTheme.typography.bodyMedium)
        listOf(anime, manga).forEach {
            Text((it ?: 0).toString(), Modifier.weight(1f), textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun ProfileEntry(title: Title?, name: String, subtitle: String, progress: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Surface(modifier = Modifier.fillMaxWidth().clip(shape).clickable(enabled = title != null, onClick = onClick),
        shape = shape, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp, 62.dp).clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center) {
                Text("AV", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                if (!title?.poster.isNullOrBlank()) {
                    AsyncImage(model = title?.poster, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(progress, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun ProfileEmpty(heading: String, hint: String) {
    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(heading, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
