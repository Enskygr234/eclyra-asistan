package com.enskygr234.eclyra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enskygr234.eclyra.Prefs
import com.enskygr234.eclyra.R
import java.util.Locale

private val TR = Locale("tr", "TR")

/** Sesle tutulan listelerin (alışveriş, yapılacaklar…) elle de düzenlenebildiği ekran. İnternet gerektirmez. */
@Composable
fun ListsScreen(prefs: Prefs, onBack: () -> Unit) {
    var lists by remember { mutableStateOf(prefs.lists) }
    var undo by remember { mutableStateOf<Pair<String, Map<String, List<String>>>?>(null) }
    var newName by remember { mutableStateOf("") }

    fun save(next: Map<String, List<String>>) {
        lists = next
        prefs.lists = next // boş listeler kaydedilmez, ilk maddeyle birlikte kalıcı olur
    }

    fun create() {
        val name = newName.trim().lowercase(TR)
        if (name.isNotEmpty() && lists.keys.none { it.lowercase(TR) == name }) save(lists + (name to emptyList()))
        newName = ""
    }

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
            Text("Listelerim", color = C.Text, fontSize = 22.sp, fontFamily = Display, fontWeight = FontWeight.Medium)
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (lists.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Henüz liste yok. \"Alışveriş listeme süt ekle\" de ya da aşağıdan bir liste aç.",
                        color = C.Muted, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(8.dp)
                    )
                }
            }
            items(lists.keys.toList(), key = { "l-$it" }) { name ->
                val entries = lists[name].orEmpty()
                ListCard(
                    name, entries,
                    onDone = { index ->
                        undo = "${entries[index]} tamamlandı" to lists
                        save(lists + (name to entries.filterIndexed { k, _ -> k != index }))
                    },
                    onAdd = { item ->
                        undo = null
                        if (entries.none { it.equals(item, ignoreCase = true) }) save(lists + (name to entries + item))
                    },
                    onDelete = {
                        undo = "Liste silindi" to lists
                        save(lists - name)
                    }
                )
            }
            item(key = "new") {
                AddField(newName, "Yeni liste adı", onChange = { newName = it }, onAdd = { create() })
            }
        }

        undo?.let { (label, before) ->
            Row(
                Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(C.Card2)
                    .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = C.Text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
                TextButton(onClick = { save(before); undo = null }) {
                    Text("Geri al", color = C.Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ListCard(
    name: String,
    entries: List<String>,
    onDone: (Int) -> Unit,
    onAdd: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(C.Card)
            .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name.replaceFirstChar { it.titlecase(TR) }, color = C.Text, fontSize = 18.sp,
                fontFamily = Display, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), "Listeyi sil", tint = C.Muted, modifier = Modifier.size(20.dp))
            }
        }
        entries.forEachIndexed { k, item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Tamamlandı") { onDone(k) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .border(2.dp, C.Accent, CircleShape)
                )
                Spacer(Modifier.width(14.dp))
                Text(item, color = C.Text, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        AddField(draft, "Madde ekle", onChange = { draft = it }, onAdd = {
            if (draft.isNotBlank()) onAdd(draft.trim())
            draft = ""
        }, modifier = Modifier.padding(end = 8.dp))
    }
}

@Composable
private fun AddField(
    value: String,
    hint: String,
    onChange: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        placeholder = { Text(hint, color = C.Muted) },
        singleLine = true, shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onAdd() }),
        trailingIcon = {
            IconButton(onClick = onAdd) { Icon(painterResource(R.drawable.ic_add), "Ekle", tint = C.Accent) }
        },
        modifier = modifier.fillMaxWidth()
    )
}
