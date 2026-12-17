package com.enskygr234.eclyra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enskygr234.eclyra.AssistantViewModel
import com.enskygr234.eclyra.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(vm: AssistantViewModel, onBack: () -> Unit) {
    LaunchedEffect(Unit) { vm.refreshChats() }
    var query by remember { mutableStateOf("") }
    val tr = Locale("tr", "TR")
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)

    fun day(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
    fun group(t: Long): String {
        val d = day(t)
        return when {
            d == today -> "Bugün"
            d == today.minusDays(1) -> "Dün"
            d.isAfter(today.minusDays(7)) -> "Son 7 gün"
            else -> d.format(DateTimeFormatter.ofPattern("LLLL yyyy", tr)).replaceFirstChar { it.titlecase(tr) }
        }
    }
    fun whenText(t: Long): String {
        val recent = !day(t).isBefore(today.minusDays(1))
        return Instant.ofEpochMilli(t).atZone(zone)
            .format(DateTimeFormatter.ofPattern(if (recent) "HH:mm" else "d MMM, HH:mm", tr))
    }

    val q = query.trim().lowercase(tr)
    val shown = vm.chatList.filter { q.isEmpty() || it.title.lowercase(tr).contains(q) }

    Column(
        Modifier
            .fillMaxSize()
            .background(C.Night)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), "Geri", tint = C.Text) }
            Text(
                "Sohbetler", color = C.Text, fontSize = 22.sp, fontFamily = Display,
                fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.newChat(); onBack() }) {
                Icon(painterResource(R.drawable.ic_add), "Yeni sohbet", tint = C.Accent)
            }
        }

        if (vm.chatList.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Henüz sohbet yok. Eclyra ile konuştukça burada birikecek.",
                    color = C.Muted, fontSize = 15.sp, textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Sohbetlerde ara", color = C.Muted) },
            singleLine = true, shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        if (shown.isEmpty()) {
            Text("\"${query.trim()}\" geçen sohbet yok", color = C.Muted, fontSize = 15.sp, modifier = Modifier.padding(24.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.weight(1f)) {
            shown.groupBy { group(it.updated) }.forEach { (title, chats) ->
                item(key = "g-$title") {
                    Text(
                        title, color = C.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 4.dp)
                    )
                }
                items(chats, key = { it.id }) { c ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.openChat(c.id); onBack() }
                            .padding(start = 20.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(c.title, color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${whenText(c.updated)}, ${c.count} mesaj", color = C.Muted, fontSize = 13.sp)
                        }
                        IconButton(onClick = { vm.deleteChat(c.id) }) {
                            Icon(painterResource(R.drawable.ic_delete), "Sohbeti sil", tint = C.Muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
