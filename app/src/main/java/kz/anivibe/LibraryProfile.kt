package kz.anivibe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Профильге дайын статистика Room арқылы келеді. Жинақ бос болса, нөл көрсетеміз.
fun LazyListScope.librarySections(
    stats: List<LibraryStats>,
    recent: List<HistoryRow>,
    expanded: Boolean,
    toggleHistory: () -> Unit,
    openByKey: (String) -> Unit
) {
    items(listOf("anime", "manga"), key = { "stats-$it" }) { type ->
        val row = stats.firstOrNull { it.type == type }
        val anime = type == "anime"
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    if (anime) "Аниме" else "Манга",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium
                )
                val label = if (anime) "Көрген серияларым" else "Оқыған тарауларым"
                Text("$label — ${row?.units ?: 0}", fontWeight = FontWeight.Bold)
                Text("Жинақта — ${row?.titles ?: 0}   •   Таңдаулылар — ${row?.favorites ?: 0}")
                Text("Аяқталғаны — ${row?.completed ?: 0}")
                val active = if (anime) "Көріп жүрмін" else "Оқып жүрмін"
                Text("$active — ${row?.inProgress ?: 0}   •   Жоспарда — ${row?.planned ?: 0}")
            }
        }
    }
    item(key = "history-heading") {
        Text("Көру және оқу тарихы", style = MaterialTheme.typography.titleLarge)
        if (recent.isEmpty()) {
            Text("Көрген серияңыздың немесе оқыған тарауыңыздың санын өзгертсеңіз, ол осы жерде көрінеді.")
        } else {
            Text("Мұнда ең көбі 50 өзгеріс көрсетіледі.", style = MaterialTheme.typography.bodySmall)
        }
    }
    // Алдымен соңғы үш өзгерісті көрсетеміз. Батырманы басқанда 50-ге дейінгі жазба ашылады.
    val visible = if (expanded) recent else recent.take(3)
    items(visible, key = { "history-${it.eventId}" }) { event ->
        val time = remember(event.recordedAt) {
            Instant.ofEpochMilli(event.recordedAt).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
        }
        val kind = if (event.type == "anime") "Аниме" else "Манга"
        val unit = if (event.type == "anime") "серия" else "тарау"
        Column(Modifier.fillMaxWidth().clickable { openByKey(event.titleKey) }.padding(vertical = 5.dp)) {
            Text(event.name, fontWeight = FontWeight.SemiBold)
            Text(
                "$kind  •  ${event.fromProgress} → ${event.toProgress} $unit",
                color = MaterialTheme.colorScheme.primary
            )
            Text(time, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (recent.size > 3) item(key = "history-toggle") {
        TextButton(onClick = toggleHistory) {
            Text(if (expanded) "Аз көрсету" else "Көбірек көрсету (${recent.size})")
        }
    }
}
