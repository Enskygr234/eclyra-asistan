package com.enskygr234.eclyra.ui

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enskygr234.eclyra.AssistantViewModel
import com.enskygr234.eclyra.Msg
import com.enskygr234.eclyra.Phase
import com.enskygr234.eclyra.R
import com.enskygr234.eclyra.Role
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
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

/** Parlak renklerin üstündeki koyu mürekkep. */
private val INK = Color(0xFF04111F)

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
    var keyOk by remember { mutableStateOf(vm.hasKey()) }
    val haptic = LocalHapticFeedback.current
    val tapMic = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onMic()
    }
    val chat = vm.chatOpen
    BackHandler(enabled = chat) { vm.chatOpen = false }

    // Son konuşma ana ekranda bir süre kalır, sonra karşılama yazısına döner
    var showTurn by remember { mutableStateOf(vm.phase != Phase.IDLE) }
    LaunchedEffect(vm.phase) {
        if (vm.phase == Phase.LISTENING && vm.pendingImage == null) vm.chatOpen = false
        if (vm.phase != Phase.IDLE) showTurn = true
        if (showTurn && (vm.phase == Phase.IDLE || vm.phase == Phase.SPEAKING)) {
            // ders çözümü gibi uzun cevaplar sohbet ekranında okunur
            val last = vm.messages.lastOrNull()
            if (last?.role == Role.ASSISTANT && last.text.length > 180) vm.chatOpen = true
        }
        if (vm.phase == Phase.IDLE) {
            delay(9000)
            showTurn = false
        }
    }
    LaunchedEffect(vm.pendingImage) { if (vm.pendingImage != null) vm.chatOpen = true }

    Box(Modifier.fillMaxSize()) {
        HoloBackdrop(Modifier.fillMaxSize())
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            val w = maxWidth
            val h = maxHeight
            val homeRadius = minOf(w * 0.30f, h * 0.155f)
            val radius by animateDpAsState(if (chat) 34.dp else homeRadius, tween(450), label = "radius")
            val cx by animateDpAsState(if (chat) 58.dp else w / 2, tween(450), label = "cx")
            val cy by animateDpAsState(if (chat) 50.dp else h * 0.415f, tween(450), label = "cy")
            val nodeDx = w / 2 - 48.dp
            val nodeDy = homeRadius * 1.18f
            val idle = vm.phase == Phase.IDLE

            with(LocalDensity.current) {
                Hologram(
                    vm.phase, vm.level, vm.phoneVoice,
                    at = Offset(cx.toPx(), cy.toPx()), radius = radius.toPx(),
                    showLinks = !chat && idle && keyOk, nodeDx = nodeDx.toPx(), nodeDy = nodeDy.toPx(),
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (chat) {
                ChatPane(vm, keyOk, { keyOk = true }, tapMic, onCamera, onGallery)
            } else {
                // düğümler
                if (keyOk) {
                    val count = remember { vm.prefs.lists.values.sumOf { it.size } }
                    val top = h * 0.415f - nodeDy
                    val bottom = h * 0.415f + nodeDy
                    Node(R.drawable.ic_camera, "Soru çöz", NODE_COLORS[0], w / 2 - nodeDx, top, idle, onCamera)
                    Node(R.drawable.ic_cloud, "Hava", NODE_COLORS[1], w / 2 + nodeDx, top, idle) { vm.sendText("Bugün hava nasıl?") }
                    Node(R.drawable.ic_list, if (count > 0) "Listeler ($count)" else "Listeler", NODE_COLORS[2], w / 2 - nodeDx, bottom, idle, onLists)
                    Node(R.drawable.ic_notif, "Mesajlar", NODE_COLORS[3], w / 2 + nodeDx, bottom, idle) { vm.sendText("Son mesajlarımı oku") }
                }

                // çekirdek: dokununca konuş
                Box(
                    Modifier
                        .offset(w / 2 - homeRadius, h * 0.415f - homeRadius)
                        .size(homeRadius * 2)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Konuş", onClick = tapMic)
                        .semantics { contentDescription = "Eclyra" }
                )
                if (keyOk) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = h * 0.415f + nodeDy + 60.dp, bottom = 92.dp)
                    ) { Caption(vm, showTurn) }
                } else {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .imePadding()
                            .padding(bottom = 92.dp)
                    ) { KeyCard(vm) { keyOk = true } }
                }
                HomeBar(vm, tapMic, Modifier.align(Alignment.BottomCenter))
            }
            TopBar(vm, chat, onHistory, onSettings)
        }
    }
}

// ---------- üst bölüm ----------

private class PhoneStatus(val time: String, val date: String, val battery: Int, val alarm: String?)

private fun readStatus(ctx: Context): PhoneStatus {
    val tr = Locale("tr", "TR")
    val now = LocalDateTime.now()
    val hm = DateTimeFormatter.ofPattern("HH:mm")
    val battery = ctx.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    val alarm = ctx.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime?.let {
        val a = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()
        // bugünkü ya da 24 saat içindeki alarm: sadece saat; daha uzaksa günüyle
        if (a.isBefore(now.plusHours(24))) a.format(hm) else a.format(DateTimeFormatter.ofPattern("EEE HH:mm", tr))
    }
    return PhoneStatus(now.format(hm), now.format(DateTimeFormatter.ofPattern("d MMMM EEEE", tr)), battery, alarm)
}

@Composable
private fun TopBar(vm: AssistantViewModel, chat: Boolean, onHistory: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf(readStatus(ctx)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            status = readStatus(ctx)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = if (chat) 112.dp else 20.dp, end = 8.dp, top = if (chat) 24.dp else 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            if (chat) {
                Text("Eclyra", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    phaseLabel(vm), color = phaseColor(vm), fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    status.time, color = C.Text, fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum", fontFamily = Body)
                )
                Text(status.date, color = C.Muted, fontSize = 15.sp)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Row {
                if (chat) {
                    IconButton(onClick = { vm.newChat() }) {
                        Icon(painterResource(R.drawable.ic_add), "Yeni sohbet", tint = C.Text)
                    }
                }
                IconButton(onClick = onHistory) {
                    Icon(painterResource(R.drawable.ic_history), "Sohbetler", tint = C.Text)
                }
                IconButton(onClick = onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), "Ayarlar", tint = C.Text)
                }
            }
            if (!chat) {
                if (status.battery in 0..100) Readout("Pil", "%${status.battery}")
                status.alarm?.let { Readout("Alarm", it) }
            }
        }
    }
}

@Composable
private fun Readout(label: String, value: String) {
    Text(
        buildAnnotatedString {
            append("$label ")
            pushStyle(SpanStyle(color = C.Text, fontWeight = FontWeight.SemiBold))
            append(value)
            pop()
        },
        color = C.Muted, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp)
    )
}

private fun phaseLabel(vm: AssistantViewModel): String = when (vm.phase) {
    Phase.LISTENING -> "Dinliyorum"
    Phase.THINKING -> "Düşünüyorum"
    Phase.SPEAKING -> if (vm.voicePreparing) "Sesim hazırlanıyor" else "Konuşuyorum"
    Phase.IDLE -> if (vm.wakeOn) "\"Hey Eclyra\" diyebilirsin" else "Eclyra hazır"
}

private fun phaseColor(vm: AssistantViewModel): Color = when (vm.phase) {
    Phase.LISTENING -> C.Warm
    Phase.THINKING -> C.palette.spectrum[2]
    else -> C.Accent
}

// ---------- ana ekran ----------

/** Hologramın köşesindeki sekizgen düğüm. x, y simgenin merkezidir. */
@Composable
private fun Node(icon: Int, label: String, color: Color, x: Dp, y: Dp, enabled: Boolean, onClick: () -> Unit) {
    val alpha by animateFloatAsState(if (enabled) 1f else 0.22f, label = "node")
    Column(
        Modifier
            .offset(x - 46.dp, y - 26.dp)
            .width(92.dp)
            .alpha(alpha)
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                enabled = enabled, onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CutCornerShape(28))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, tint = INK)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = C.Text, fontSize = 13.sp, maxLines = 1)
    }
}

/** Hologramın altındaki yazı: karşılama, duyulan cümle ya da Eclyra'nın cevabı. */
@Composable
private fun Caption(vm: AssistantViewModel, showTurn: Boolean) {
    val listening = vm.phase == Phase.LISTENING
    val lastUser = vm.messages.indexOfLast { it.role == Role.USER }
    val reply = vm.messages.drop(lastUser + 1).lastOrNull()
    val failed = showTurn && !listening && reply?.role == Role.ERROR
    val text: AnnotatedString = when {
        listening -> AnnotatedString(vm.partial)
        showTurn && vm.phase == Phase.THINKING -> AnnotatedString(vm.messages.getOrNull(lastUser)?.text.orEmpty())
        showTurn && reply != null -> markdown(reply.text)
        else -> AnnotatedString(greeting(vm.prefs.userName))
    }
    val long = text.length > 90
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            vm.hint ?: phaseLabel(vm), color = if (vm.hint != null) C.Error else phaseColor(vm),
            fontSize = 14.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text, color = if (failed) C.Error else C.Text, fontWeight = FontWeight.SemiBold,
            fontSize = if (long) 18.sp else 23.sp, lineHeight = if (long) 25.sp else 30.sp, textAlign = TextAlign.Center
        )
        if (failed && vm.canRetry) {
            TextButton(onClick = { vm.retry() }) { Text("Tekrar dene", color = C.Accent, fontWeight = FontWeight.SemiBold) }
        }
    }
}

private fun greeting(name: String): String {
    val g = when (LocalTime.now().hour) {
        in 5..10 -> "Günaydın"
        in 11..16 -> "İyi günler"
        in 17..21 -> "İyi akşamlar"
        else -> "İyi geceler"
    }
    return if (name.isBlank()) "$g, seni dinliyorum" else "$g ${name.trim()}, seni dinliyorum"
}

@Composable
private fun HomeBar(vm: AssistantViewModel, onMic: () -> Unit, modifier: Modifier) {
    // konuşurken dokunmak sesli sohbette araya girer
    val stop = vm.phase == Phase.LISTENING || vm.phase == Phase.THINKING
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BarButton(R.drawable.ic_chat, "Sohbeti aç") { vm.chatOpen = true }
        Row(
            Modifier
                .weight(1f)
                .height(58.dp)
                .clip(cut(12.dp))
                .background(Brush.horizontalGradient(C.palette.spectrum.take(5)))
                .clickable(onClick = onMic),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(if (stop) R.drawable.ic_stop else R.drawable.ic_mic), null, tint = INK)
            Spacer(Modifier.width(10.dp))
            Text(
                if (stop) "Durdur" else if (vm.phase == Phase.SPEAKING) "Araya gir" else "Konuş",
                color = INK, fontSize = 18.sp, fontWeight = FontWeight.SemiBold
            )
        }
        BarButton(R.drawable.ic_palette, "Renkleri değiştir") {
            val next = PALETTES[(PALETTES.indexOf(C.palette) + 1) % PALETTES.size].id
            vm.prefs.theme = next
            C.use(next)
        }
    }
}

@Composable
private fun BarButton(icon: Int, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(58.dp)
            .clip(cut(12.dp))
            .background(C.Card2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), label, tint = C.Text)
    }
}

// ---------- sohbet ----------

@Composable
private fun ChatPane(
    vm: AssistantViewModel,
    keyOk: Boolean,
    onKeySaved: () -> Unit,
    onMic: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var openMsg by remember { mutableStateOf<Long?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(top = 100.dp)
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (vm.messages.isEmpty() && vm.partial.isEmpty()) Suggestions(vm) else Conversation(vm, openMsg) { openMsg = it }
        }
        if (!keyOk) KeyCard(vm, onKeySaved)
        vm.hint?.let {
            Text(it, color = C.Error, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
        }
        PendingImage(vm)
        InputBar(
            vm, input, onInput = { input = it }, onSend = { vm.sendText(input); input = "" },
            onMic = onMic, onCamera = onCamera, onGallery = onGallery
        )
    }
}

@Composable
private fun Suggestions(vm: AssistantViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text("Bunları deneyebilirsin", color = C.Muted, fontSize = 15.sp, modifier = Modifier.padding(bottom = 4.dp))
        SUGGESTIONS.forEach { s ->
            Text(
                s, color = C.Text, fontSize = 17.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.sendText(s) }
                    .padding(vertical = 12.dp)
            )
        }
    }
}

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
                .clip(cut(10.dp))
                .background(C.Glow.copy(alpha = 0.09f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )

        Role.ERROR -> Column(
            Modifier
                .fillMaxWidth()
                .clip(cut(10.dp))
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
                    .clip(CutCornerShape(bottomEnd = 12.dp))
                    .background(Brush.horizontalGradient(if (ghost) listOf(C.Card2, C.Card2) else C.palette.bubble))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalAlignment = Alignment.End
            ) {
                m.image?.let {
                    Image(
                        it.asImageBitmap(), null,
                        Modifier
                            .widthIn(max = 260.dp)
                            .heightIn(max = 260.dp)
                            .clip(cut(10.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(m.text, color = if (ghost) C.Muted else Color.White, fontSize = 16.sp, lineHeight = 22.sp)
            }
        }

        // Eclyra'nın cevabı baloncuksuz: uzun ders çözümleri tam genişlikte okunur
        Role.ASSISTANT -> Column(Modifier.fillMaxWidth()) {
            val stripe = C.palette.spectrum
            Text(
                markdown(m.text),
                color = C.Text, fontSize = 16.sp, lineHeight = 25.sp,
                modifier = Modifier
                    .drawBehind {
                        // soldaki renkli ışık şeridi
                        drawRect(
                            Brush.verticalGradient(listOf(stripe[0], stripe[2], stripe[3])),
                            size = Size(3.dp.toPx(), size.height)
                        )
                    }
                    .clickable(onClick = onTap)
                    .padding(start = 16.dp)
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
        label, color = C.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier
            .clip(cut(10.dp))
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
                .clip(cut(10.dp)),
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
    val busy = vm.phase != Phase.IDLE
    val sendable = (input.isNotBlank() || vm.pendingImage != null) && !busy
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 58.dp)
                .clip(cut(12.dp))
                .background(C.Card2),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    .padding(start = 18.dp, top = 12.dp, bottom = 12.dp),
                decorationBox = { field ->
                    Box {
                        if (input.isEmpty()) Text("Bir şey yaz", color = C.Muted, fontSize = 16.sp, lineHeight = 22.sp)
                        field()
                    }
                }
            )
            IconButton(onClick = onCamera) {
                Icon(painterResource(R.drawable.ic_camera), "Fotoğraf çek", tint = C.Text)
            }
            IconButton(onClick = onGallery) {
                Icon(painterResource(R.drawable.ic_image), "Galeriden seç", tint = C.Text)
            }
        }
        val (icon, label) = when {
            sendable -> R.drawable.ic_send to "Gönder"
            busy -> R.drawable.ic_stop to "Durdur"
            else -> R.drawable.ic_mic to "Konuş"
        }
        Box(
            Modifier
                .size(58.dp)
                .clip(cut(12.dp))
                .background(Brush.linearGradient(C.palette.spectrum.take(4)))
                .clickable { if (sendable) onSend() else onMic() },
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), label, tint = INK)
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
            .clip(cut(10.dp))
            .background(C.Card)
            .padding(18.dp)
    ) {
        Text("Başlamak için bir adım", color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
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
            shape = cut(10.dp)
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
                colors = ButtonDefaults.buttonColors(containerColor = C.Accent, contentColor = INK)
            ) { Text("Kaydet") }
        }
    }
}
