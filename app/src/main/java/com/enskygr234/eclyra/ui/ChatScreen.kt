package com.enskygr234.eclyra.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enskygr234.eclyra.AssistantViewModel
import com.enskygr234.eclyra.Msg
import com.enskygr234.eclyra.Phase
import com.enskygr234.eclyra.R
import com.enskygr234.eclyra.Role
import java.time.LocalTime
import kotlinx.coroutines.delay

private val SUGGESTIONS = listOf(
    "Yarın 7'de alarm kur",
    "Anneme konumumu at",
    "Feneri aç",
    "Akşam 8'de ilaç içmemi hatırlat",
    "Spotify'da lo-fi çal",
    "En yakın eczaneye yol tarifi",
    "Bugün dolar kaç?",
    "Alışveriş listeme süt ekle",
    "Bana bir fıkra anlat",
)

@Composable
fun ChatScreen(
    vm: AssistantViewModel,
    onSettings: () -> Unit,
    onHistory: () -> Unit,
    onLists: () -> Unit,
    onMic: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var openMsg by remember { mutableStateOf<Long?>(null) }
    var keyOk by remember { mutableStateOf(vm.hasKey()) }
    val haptic = LocalHapticFeedback.current
    val tapMic = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onMic()
    }
    val empty = vm.messages.isEmpty() && vm.partial.isEmpty()

    // Mikrofon açılınca tam ekran konuşma modu gelir, konuşma bitince kendiliğinden kapanır
    var voiceMode by remember { mutableStateOf(vm.phase == Phase.LISTENING) }
    LaunchedEffect(vm.phase) {
        if (vm.phase == Phase.LISTENING) voiceMode = true
        else if (vm.phase == Phase.IDLE && voiceMode) {
            delay(1500)
            voiceMode = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(C.Night2, C.Night, C.Night)))
    ) {
        AnimatedVisibility(empty, enter = fadeIn(tween(600)), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                Aurora(Modifier.fillMaxSize())
                Stars(Modifier.fillMaxSize())
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            TopBar(vm, compact = !empty, onOrb = tapMic, onHistory = onHistory, onSettings = onSettings)

            Box(Modifier.weight(1f)) {
                if (empty) {
                    Home(
                        vm, keyOk,
                        onKeySaved = { keyOk = true },
                        onOrb = tapMic, onCamera = onCamera, onLists = onLists
                    )
                } else {
                    Conversation(vm, openMsg) { openMsg = it }
                }
            }

            if (!empty && !keyOk) KeyCard(vm) { keyOk = true }
            if (!empty) vm.hint?.let { Hint(it) }

            PendingImage(vm)
            InputBar(
                vm, input,
                onInput = { input = it },
                onSend = { vm.sendText(input); input = "" },
                onMic = tapMic, onCamera = onCamera, onGallery = onGallery
            )
        }

        AnimatedVisibility(voiceMode, enter = fadeIn(tween(350)), exit = fadeOut(tween(350))) {
            VoiceMode(vm, onMic = tapMic, onClose = {
                voiceMode = false
                vm.stopAll()
            })
        }
    }
}

// ---------- tam ekran konuşma ----------

@Composable
private fun VoiceMode(vm: AssistantViewModel, onMic: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val lastUser = vm.messages.indexOfLast { it.role == Role.USER }
    val asked = if (vm.phase == Phase.LISTENING) "" else vm.messages.getOrNull(lastUser)?.text.orEmpty()
    val answer = if (vm.phase == Phase.LISTENING) null
    else vm.messages.drop(lastUser + 1).lastOrNull { it.role != Role.USER }
    Box(
        Modifier
            .fillMaxSize()
            .background(C.Night)
            .pointerInput(Unit) { detectTapGestures { } } // arkadaki ekrana dokunuş geçmesin
    ) {
        Aurora(Modifier.fillMaxSize(), warm = vm.phase == Phase.LISTENING)
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Orb(
                vm.phase, vm.level,
                Modifier
                    .weight(1.1f)
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onMic),
                synthetic = vm.phoneVoice
            )
            Text(
                vm.hint ?: if (vm.phase == Phase.SPEAKING && !vm.voicePreparing) "Araya girmek için dokun" else statusText(vm),
                color = if (vm.hint != null) C.Error else if (vm.phase == Phase.LISTENING) C.Warm else C.Muted,
                fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (asked.isNotEmpty()) {
                    Text(asked, color = C.Muted, fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                }
                val big = if (vm.phase == Phase.LISTENING) AnnotatedString(vm.partial) else markdown(answer?.text.orEmpty())
                Text(
                    big, color = C.Text, fontFamily = Display, fontWeight = FontWeight.Medium,
                    // uzun çözümler küçülür ki ekrana sığsın
                    fontSize = if (big.length > 160) 18.sp else 25.sp,
                    lineHeight = if (big.length > 160) 27.sp else 34.sp,
                    textAlign = if (big.length > 160) TextAlign.Start else TextAlign.Center
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundButton(R.drawable.ic_close, "Kapat", glass = true, onClick = onClose)
                VoiceWave(
                    vm,
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .padding(horizontal = 20.dp)
                )
                val canTalk = vm.phase == Phase.IDLE || vm.phase == Phase.SPEAKING
                RoundButton(
                    if (canTalk) R.drawable.ic_mic else R.drawable.ic_stop,
                    if (canTalk) "Konuş" else "Durdur",
                    glass = false, onClick = onMic
                )
            }
        }
    }
}

@Composable
private fun RoundButton(icon: Int, label: String, glass: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .then(
                if (glass) Modifier.glass(CircleShape)
                else Modifier
                    .clip(CircleShape)
                    .background(C.Accent)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), label, tint = if (glass) C.Text else C.Night)
    }
}

// ---------- üst çubuk ----------

@Composable
private fun TopBar(
    vm: AssistantViewModel,
    compact: Boolean,
    onOrb: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = if (compact) 6.dp else 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (compact) {
            // sohbet sürerken küre küçülüp buraya gelir, mesajlara yer açılır
            Orb(
                vm.phase, vm.level,
                Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Konuş", onClick = onOrb),
                synthetic = vm.phoneVoice
            )
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("Eclyra", color = C.Text, fontSize = 20.sp, fontFamily = Display, fontWeight = FontWeight.Medium)
            if (compact && vm.phase != Phase.IDLE) {
                Text(
                    statusText(vm), color = if (vm.phase == Phase.LISTENING) C.Warm else C.Muted,
                    fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (compact) {
            IconButton(onClick = { vm.newChat() }) {
                Icon(painterResource(R.drawable.ic_add), "Yeni sohbet", tint = C.Muted)
            }
        }
        IconButton(onClick = onHistory) {
            Icon(painterResource(R.drawable.ic_history), "Sohbetler", tint = C.Muted)
        }
        IconButton(onClick = onSettings) {
            Icon(painterResource(R.drawable.ic_settings), "Ayarlar", tint = C.Muted)
        }
    }
}

private fun statusText(vm: AssistantViewModel): String = when (vm.phase) {
    Phase.LISTENING -> "Dinliyorum…"
    Phase.THINKING -> "Düşünüyorum…"
    Phase.SPEAKING -> if (vm.voicePreparing) "Sesim hazırlanıyor…" else "Susturmak için dokun"
    Phase.IDLE -> if (vm.wakeOn) "Aya dokun ya da \"Hey Eclyra\" de" else "Konuşmak için aya dokun"
}

// ---------- ana ekran ----------

@Composable
private fun Home(
    vm: AssistantViewModel,
    keyOk: Boolean,
    onKeySaved: () -> Unit,
    onOrb: () -> Unit,
    onCamera: () -> Unit,
    onLists: () -> Unit,
) {
    val listCount = remember { vm.prefs.lists.values.sumOf { it.size } }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Orb(
            vm.phase, vm.level,
            Modifier
                .size(270.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Konuş", onClick = onOrb)
        )
        Text(
            greeting(vm.prefs.userName),
            color = C.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontFamily = Display, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            statusText(vm),
            color = if (vm.phase == Phase.LISTENING) C.Warm else C.Muted,
            fontSize = 15.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        vm.hint?.let { Hint(it) }
        Spacer(Modifier.height(24.dp))

        if (!keyOk) {
            KeyCard(vm, onKeySaved)
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut(R.drawable.ic_camera, "Soru çöz", "Fotoğrafını çek", Modifier.weight(1f), onCamera)
                    Shortcut(
                        R.drawable.ic_list, "Listelerim",
                        if (listCount == 0) "Henüz boş" else "$listCount madde",
                        Modifier.weight(1f), onLists
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut(R.drawable.ic_notif, "Mesajlarım", "Sana okuyayım", Modifier.weight(1f)) {
                        vm.sendText("Son mesajlarımı oku")
                    }
                    Shortcut(R.drawable.ic_cloud, "Hava", "Bugün nasıl?", Modifier.weight(1f)) {
                        vm.sendText("Bugün hava nasıl?")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SUGGESTIONS) { s -> Chip(s) { vm.sendText(s) } }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Shortcut(icon: Int, title: String, desc: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .glass(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), null, tint = C.Accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(desc, color = C.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Chip(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = C.Muted,
        fontSize = 14.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, C.Line, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text, color = C.Error, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
    )
}

private fun greeting(name: String): String {
    val g = when (LocalTime.now().hour) {
        in 5..10 -> "Günaydın"
        in 11..16 -> "İyi günler"
        in 17..21 -> "İyi akşamlar"
        else -> "İyi geceler"
    }
    return if (name.isBlank()) g else "$g, ${name.trim()}"
}

// ---------- sohbet ----------

@Composable
private fun Conversation(vm: AssistantViewModel, openMsg: Long?, onOpen: (Long?) -> Unit) {
    val list = rememberLazyListState()
    val thinking = vm.phase == Phase.THINKING
    LaunchedEffect(vm.messages.size, vm.partial, thinking) {
        val n = vm.messages.size + (if (vm.partial.isNotEmpty()) 1 else 0) + (if (thinking) 1 else 0)
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val last = vm.messages.lastOrNull()
        items(vm.messages, key = { it.id }) { m ->
            Box(Modifier.animateItem()) {
                Bubble(
                    m,
                    // son cevabın işlemleri hep görünür, eskilerinki dokununca açılır
                    open = openMsg == m.id || (m.id == last?.id && vm.phase == Phase.IDLE),
                    onTap = { onOpen(if (openMsg == m.id) null else m.id) },
                    onSpeak = { onOpen(null); vm.speakMessage(m.text) },
                    retry = if (m.id == last?.id && m.role == Role.ERROR && vm.canRetry) ({ vm.retry() }) else null
                )
            }
        }
        if (vm.partial.isNotEmpty()) {
            item(key = "partial") { Bubble(Msg(-1, Role.USER, vm.partial + " …"), ghost = true) }
        }
        if (thinking) {
            item(key = "typing") { Box(Modifier.animateItem()) { TypingDots() } }
        }
    }
}

/** Eclyra düşünürken sırayla parlayan üç nokta. */
@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { k ->
            val a by t.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(500, delayMillis = k * 160), RepeatMode.Reverse),
                label = "dot$k"
            )
            Box(
                Modifier
                    .size(8.dp)
                    .alpha(a)
                    .clip(CircleShape)
                    .background(C.Accent)
            )
        }
    }
}

@Composable
private fun Bubble(
    m: Msg,
    ghost: Boolean = false,
    open: Boolean = false,
    onTap: () -> Unit = {},
    onSpeak: () -> Unit = {},
    retry: (() -> Unit)? = null,
) {
    when (m.role) {
        // yapılan iş: alarm kuruldu, liste güncellendi…
        Role.ACTION -> Text(
            m.text, color = C.Glow, fontSize = 14.sp, lineHeight = 20.sp,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(C.Glow.copy(alpha = 0.09f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )

        Role.ERROR -> Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(C.Error.copy(alpha = 0.09f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(m.text, color = C.Error, fontSize = 14.sp, lineHeight = 20.sp)
            if (retry != null) {
                TextButton(onClick = retry, contentPadding = PaddingValues(0.dp)) {
                    Text("Tekrar dene", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Role.USER -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (ghost) C.Card2 else C.AccentDeep)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalAlignment = Alignment.End
            ) {
                m.image?.let {
                    Image(
                        it.asImageBitmap(), null,
                        Modifier
                            .widthIn(max = 260.dp)
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(m.text, color = if (ghost) C.Muted else Color.White, fontSize = 16.sp, lineHeight = 22.sp)
            }
        }

        // Eclyra'nın cevabı baloncuksuz: uzun ders çözümleri tam genişlikte okunur
        Role.ASSISTANT -> Column(Modifier.fillMaxWidth()) {
            Text(
                markdown(m.text),
                color = C.Text, fontSize = 16.sp, lineHeight = 25.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTap)
            )
            AnimatedVisibility(open, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                MsgActions(m.text, onSpeak)
            }
        }
    }
}

@Composable
private fun MsgActions(text: String, onSpeak: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionPill("Sesli oku", onSpeak)
        ActionPill("Kopyala") {
            clip.setText(AnnotatedString(text))
            Toast.makeText(ctx, "Kopyalandı", Toast.LENGTH_SHORT).show()
        }
        ActionPill("Paylaş") {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            ctx.startActivity(Intent.createChooser(i, "Paylaş"))
        }
    }
}

@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    Text(
        label, color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(C.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

// ---------- giriş çubuğu ----------

@Composable
private fun PendingImage(vm: AssistantViewModel) {
    val bmp = vm.pendingImage ?: return
    Row(Modifier.padding(start = 18.dp, end = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            bmp.asImageBitmap(), null,
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
        Text(
            "Görsel eklendi. Sorunu yaz ya da söyle.",
            color = C.Muted, fontSize = 14.sp,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .weight(1f)
        )
        IconButton(onClick = { vm.pendingImage = null }) {
            Icon(painterResource(R.drawable.ic_close), "Görseli kaldır", tint = C.Muted)
        }
    }
}

@Composable
private fun InputBar(
    vm: AssistantViewModel,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    val listening = vm.phase == Phase.LISTENING
    val busy = vm.phase != Phase.IDLE
    val sendable = (input.isNotBlank() || vm.pendingImage != null) && !busy
    Row(
        Modifier
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(32.dp))
            .padding(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (listening) {
            VoiceWave(
                vm,
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .padding(horizontal = 18.dp)
            )
        } else {
            IconButton(onClick = onCamera, modifier = Modifier.padding(vertical = 2.dp)) {
                Icon(painterResource(R.drawable.ic_camera), "Fotoğraf çek", tint = C.Muted)
            }
            IconButton(onClick = onGallery, modifier = Modifier.padding(vertical = 2.dp)) {
                Icon(painterResource(R.drawable.ic_image), "Galeriden seç", tint = C.Muted)
            }
            BasicTextField(
                value = input,
                onValueChange = onInput,
                textStyle = TextStyle(color = C.Text, fontSize = 16.sp, lineHeight = 22.sp, fontFamily = Body),
                cursorBrush = SolidColor(C.Accent),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (sendable) onSend() }),
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                decorationBox = { field ->
                    Box {
                        if (input.isEmpty()) Text("Bir şey yaz", color = C.Muted, fontSize = 16.sp, lineHeight = 22.sp)
                        field()
                    }
                }
            )
            Spacer(Modifier.width(6.dp))
        }
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (listening) C.Warm else C.Accent)
                .clickable { if (sendable) onSend() else onMic() },
            contentAlignment = Alignment.Center
        ) {
            val (icon, label) = when {
                sendable -> R.drawable.ic_send to "Gönder"
                busy -> R.drawable.ic_stop to "Durdur"
                else -> R.drawable.ic_mic to "Konuş"
            }
            Icon(painterResource(icon), label, tint = C.Night)
        }
    }
}

/** Senin ya da Eclyra'nın sesinin şiddetini gösteren kayan dalga. */
@Composable
private fun VoiceWave(vm: AssistantViewModel, modifier: Modifier) {
    val bars = 34
    val samples = remember { mutableStateListOf<Float>().apply { repeat(bars) { add(0f) } } }
    LaunchedEffect(Unit) {
        while (true) {
            samples.removeAt(0)
            samples.add(vm.level)
            delay(60)
        }
    }
    val color = if (vm.phase == Phase.LISTENING) C.Warm else C.Accent
    Canvas(modifier) {
        val gap = size.width / bars
        samples.forEachIndexed { k, v ->
            val h = size.height * (0.07f + 0.7f * v.coerceIn(0f, 1f))
            val x = gap * (k + 0.5f)
            drawLine(
                color.copy(alpha = 0.25f + 0.75f * k / bars),
                Offset(x, center.y - h / 2), Offset(x, center.y + h / 2),
                strokeWidth = gap * 0.42f, cap = StrokeCap.Round
            )
        }
    }
}

/** **kalın**, `kod` ve # başlıkları basitçe biçimlendirir. */
private fun markdown(src: String): AnnotatedString = buildAnnotatedString {
    src.lines().forEachIndexed { li, rawLine ->
        if (li > 0) append('\n')
        var line = rawLine
        var heading = false
        val h = Regex("^#{1,6}\\s+").find(line)
        if (h != null) {
            line = line.substring(h.range.last + 1); heading = true
        }
        if (line.trimStart().startsWith("* ") || line.trimStart().startsWith("- ")) {
            line = "• " + line.trimStart().substring(2)
        }
        val start = length
        var k = 0
        while (k < line.length) {
            when {
                line.startsWith("**", k) -> {
                    val end = line.indexOf("**", k + 2)
                    if (end > 0) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White))
                        append(line.substring(k + 2, end)); pop(); k = end + 2
                    } else {
                        append("**"); k += 2
                    }
                }
                line[k] == '`' -> {
                    val end = line.indexOf('`', k + 1)
                    if (end > 0) {
                        pushStyle(SpanStyle(color = C.Glow, background = C.Card2))
                        append(line.substring(k + 1, end)); pop(); k = end + 1
                    } else {
                        append('`'); k++
                    }
                }
                else -> {
                    append(line[k]); k++
                }
            }
        }
        if (heading) addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.Accent, fontSize = 16.sp), start, length)
    }
}

@Composable
private fun KeyCard(vm: AssistantViewModel, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    var key by remember { mutableStateOf("") }
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(C.Card)
            .padding(18.dp)
    ) {
        Text("Başlamak için bir adım", color = C.Text, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "Eclyra, Gemini ile düşünür. Google AI Studio'dan ücretsiz bir API anahtarı alıp buraya yapıştır.",
            color = C.Muted, fontSize = 14.sp, lineHeight = 20.sp
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = key, onValueChange = { key = it.trim() },
            singleLine = true,
            placeholder = { Text("AIza…", color = C.Muted) },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
            }) { Text("Anahtar al", color = C.Glow) }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { vm.prefs.apiKey = key; onSaved() },
                enabled = key.length > 20,
                colors = ButtonDefaults.buttonColors(containerColor = C.Accent, contentColor = C.Night)
            ) { Text("Kaydet") }
        }
    }
}
