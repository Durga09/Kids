package app.aksharathota.kids.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import app.aksharathota.kids.data.Act
import app.aksharathota.kids.data.CHARACTERS
import app.aksharathota.kids.data.LETTERS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- palette ----------
val Ink = Color(0xFF2B2A4C); val Berry = Color(0xFFFF4F9A); val Sun = Color(0xFFFFCF3F); val Teal = Color(0xFF1FB5A5)
val Violet = Color(0xFF8E6CF0); val Grass = Color(0xFF3FB950); val Muted = Color(0xFF6A6A8A); val TeluguPink = Color(0xFFC2185B)
fun hex(c: String) = Color(android.graphics.Color.parseColor(c))

// ---------- shared pieces ----------
@Composable
fun Pressable(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState()
    Box(modifier.scale(if (pressed) 0.92f else 1f).clickable(src, null, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}

@Composable
fun RoundIcon(icon: ImageVector, onClick: () -> Unit, size: Dp = 56.dp, bg: Color = Color.White, tint: Color = Violet, desc: String? = null) =
    Pressable(onClick, Modifier.size(size).shadow(5.dp, CircleShape).clip(CircleShape).background(bg)) {
        Icon(icon, desc, Modifier.fillMaxSize().padding(size * 0.23f), tint = tint)
    }

@Composable
fun StarTotal(c: AppController) {
    @Suppress("UNUSED_EXPRESSION") c.stars
    Row(Modifier.height(48.dp).shadow(4.dp, RoundedCornerShape(24.dp)).background(Color.White, RoundedCornerShape(24.dp)).padding(start = 8.dp, end = 16.dp)
        .onGloballyPositioned { FxTarget.starCenter = it.boundsInWindow().center }, verticalAlignment = Alignment.CenterVertically) {
        StarIcon(Modifier.size(34.dp)); Spacer(Modifier.width(4.dp))
        Text("${c.progress.total()}", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Ink)
    }
}

private val bigWhite = TextStyle(color = Color.White, fontWeight = FontWeight.Black, shadow = Shadow(Berry, Offset(0f, 8f), 0f))

@Composable
fun AppUi(c: AppController) {
    Box(Modifier.fillMaxSize()) {
        when (c.screen) {
            Screen.GATE -> Gate(c)
            Screen.HOME -> Home(c)
            Screen.MAP -> LetterMap(c)
            Screen.LESSON -> Lesson(c)
            Screen.ACTIVITY -> ActivityScreen(c)
        }
        ConfettiLayer(c.confettiKey)
        PraiseLayer(c.praise, c.praiseKey)
        FlyStarLayer(c.flyStarKey)
        if (c.showParents) ParentsDialog(c)
    }
}

// ---------- gate ----------
@Composable
fun Gate(c: AppController) {
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(1f, 1.07f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "s")
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFFFF6C4), Color(0xFF8FD6FF), Color(0xFF5CC1FF)), center = Offset(540f, 700f), radius = 1600f)).pointerInput(Unit) {}, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Box(Modifier.size(150.dp).rotate(-6f).shadow(12.dp, RoundedCornerShape(44.dp)).background(Brush.linearGradient(listOf(Color(0xFFFF7AB8), Berry)), RoundedCornerShape(44.dp)), contentAlignment = Alignment.Center) {
                Text("అ", fontSize = 72.sp, color = Color.White, fontWeight = FontWeight.Black)
                Box(Modifier.align(Alignment.BottomEnd).offset(14.dp, 14.dp).size(64.dp).rotate(16f).background(Sun, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    Text("A", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color(0xFF3A2A00))
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("అక్షర తోట", style = bigWhite, fontSize = 52.sp)
            Text("Letter Garden", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.background(Violet, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 4.dp))
            Text("Sing, touch and trace A–Z with Sitara, Akash & Pikku", color = Color(0xFF2B4C7A), fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 18.dp))
            Pressable({ c.start() }, Modifier.scale(pulse).shadow(10.dp, RoundedCornerShape(40.dp)).background(Grass, RoundedCornerShape(40.dp)).padding(horizontal = 38.dp, vertical = 16.dp)) {
                Text("Let's go!  రండి!", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ---------- home ----------
@Composable
fun Home(c: AppController) {
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(1f, 1.07f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "s")
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            GrownUpsButton(c); StarTotal(c)
        }
        Text("అక్షర తోట", style = bigWhite, fontSize = 56.sp)
        Text("Akshara Thota · Letter Garden", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp, modifier = Modifier.background(Violet, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 4.dp))
        Spacer(Modifier.weight(1f))
        Column(Modifier.background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Tap Sitara, Akash or Pikku!", fontWeight = FontWeight.ExtraBold, color = Ink, fontSize = 15.sp)
            Text("సితార, ఆకాష్, పిక్కుని తాకండి!", color = Muted, fontSize = 14.sp)
        }
        Pressable({ c.sfx.play("pop"); c.goMap() }, Modifier.padding(top = 14.dp, bottom = 26.dp).size(116.dp).scale(pulse).shadow(12.dp, CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF7FF08B), Color(0xFF2FB54A), Color(0xFF1F8F39))), CircleShape)) {
            Icon(Ic.Play, "Play", Modifier.size(58.dp).offset(x = 4.dp), tint = Color.White)
        }
    }
}

/** Press and hold for 1.5 s, so small children don't open settings by accident. */
@Composable
fun GrownUpsButton(c: AppController) {
    val scope = rememberCoroutineScope(); val prog = remember { androidx.compose.animation.core.Animatable(0f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var hint by remember { mutableIntStateOf(0) }
    LaunchedEffect(hint) { if (hint > 0) { kotlinx.coroutines.delay(2200); hint = 0 } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)).pointerInput(Unit) {
            detectTapGestures(onPress = {
                hint = 0
                val job = scope.launch {
                    prog.snapTo(0f); prog.animateTo(1f, tween(1500))
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    c.showParents = true; prog.snapTo(0f)
                }
                val released = tryAwaitRelease()
                if (released && prog.value < 1f && !c.showParents) hint++
                job.cancel(); scope.launch { prog.snapTo(0f) }
            })
        }, contentAlignment = Alignment.Center) {
            Icon(Ic.Gear, "Grown-ups: press and hold", Modifier.size(28.dp), tint = Color(0xFF5A6A8A))
            Canvas(Modifier.fillMaxSize()) { drawArc(Berry, -90f, 360f * prog.value, false, style = Stroke(5.dp.toPx())) }
        }
        if (hint > 0) {
            Column(Modifier.padding(start = 8.dp).background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Grown-ups: press & hold", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("పెద్దలు: నొక్కి పట్టుకోండి", fontSize = 12.sp, color = Muted)
            }
        }
    }
}

// ---------- A–Z map ----------
@Composable
fun LetterMap(c: AppController) {
    @Suppress("UNUSED_EXPRESSION") c.stars
    val grid = rememberLazyGridState(initialFirstVisibleItemIndex = (c.cur - 3).coerceAtLeast(0))
    Column(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.3f)).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.85f)).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Ic.Home, { c.sfx.play("pop"); c.goHome() }, desc = "Home")
            Row(verticalAlignment = Alignment.Bottom) { Text("A – Z ", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink); Text("అక్షరాలు", fontSize = 16.sp, color = Muted) }
            StarTotal(c)
        }
        LazyVerticalGrid(GridCells.Fixed(3), state = grid, contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(LETTERS) { i, d ->
                val col = hex(d.color); val n = c.progress.count(d.L)
                Pressable({ c.sfx.letterNote(i); c.openLesson(i) },
                    Modifier.shadow(6.dp, RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(lerpWhite(col), col)), RoundedCornerShape(26.dp)).padding(vertical = 10.dp, horizontal = 4.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${d.L}", fontSize = 50.sp, fontWeight = FontWeight.Black, color = Color.White, lineHeight = 50.sp)
                            Text("${d.L.lowercaseChar()}", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.9f))
                        }
                        Text(d.word, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White, maxLines = 1)
                        Text(d.te, fontSize = 13.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(top = 4.dp)) { repeat(5) { k -> StarIcon(Modifier.size(16.dp), k < n) } }
                    }
                }
            }
        }
    }
}
private fun lerpWhite(c: Color) = Color(c.red * 0.78f + 0.22f, c.green * 0.78f + 0.22f, c.blue * 0.78f + 0.22f)

// ---------- lesson ----------
@Composable
fun Lesson(c: AppController) {
    @Suppress("UNUSED_EXPRESSION") c.stars
    val d = c.letter; val col = hex(d.color)
    LaunchedEffect(c.cur) { while (true) { withFrameNanos { }; c.tick() } }
    val screenH = LocalConfiguration.current.screenHeightDp.dp
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Ic.Grid, { c.sfx.play("pop"); c.goMap() }, desc = "All letters")
            Row(Modifier.height(56.dp).shadow(4.dp, RoundedCornerShape(30.dp)).background(Color.White, RoundedCornerShape(30.dp)).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${d.L}", fontSize = 36.sp, fontWeight = FontWeight.Black, color = col)
                Text(" ${d.L.lowercaseChar()}", fontSize = 28.sp, fontWeight = FontWeight.Black, color = col.copy(alpha = 0.7f))
            }
            Row(Modifier.background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(20.dp)).padding(6.dp)) { repeat(5) { k -> StarIcon(Modifier.size(20.dp), k < c.progress.count(d.L)) } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                RoundIcon(Ic.Back, c::prev, 54.dp, Color.White.copy(alpha = 0.85f), col, "Previous letter")
                RoundIcon(Ic.Next, c::next, 54.dp, Color.White.copy(alpha = 0.85f), col, "Next letter")
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = screenH * 0.58f).shadow(16.dp, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).verticalScroll(rememberScrollState()).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Ic.Speaker, c::sayWordButton, bg = col, tint = Color.White, desc = "Say the word")
                Spacer(Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${d.L}", fontSize = 30.sp, fontWeight = FontWeight.Black, color = col)
                        Text(" for ", fontSize = 18.sp, color = Color(0xFF8A8AA8), fontWeight = FontWeight.Bold)
                        Text(d.word, fontSize = 26.sp, fontWeight = FontWeight.Black, color = Ink)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(d.te, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TeluguPink)
                        Text("  ${d.tr}", fontSize = 14.sp, color = Muted, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("${d.L} = “${d.say}”"); Chip("${d.L} = ${d.teName}") }
            // rhyme card
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFFFFF8DC), Color(0xFFFFEEF6))), RoundedCornerShape(22.dp))
                .border(3.dp, Sun, RoundedCornerShape(22.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val song = remember(c.cur) { app.aksharathota.kids.audio.composeSong(c.cur) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("♪ పాట", fontWeight = FontWeight.Black, color = TeluguPink, fontSize = 16.sp)
                        Text("  ${song.style.te} · ${song.raga.te}", fontWeight = FontWeight.Bold, color = Violet, fontSize = 13.sp)
                    }
                    Text("♪ ✓", fontWeight = FontWeight.Black, color = Grass.copy(alpha = if (c.progress.heard(d.L)) 1f else 0.2f))
                }
                d.rhyme.forEachIndexed { k, l ->
                    val on = c.line == k
                    Text(l, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (on) Color(0xFF3A2A00) else Color(0xFF4A4A6A),
                        modifier = Modifier.padding(vertical = 2.dp).fillMaxWidth().scale(if (on) 1.03f else 1f).background(if (on) Sun else Color.Transparent, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Ic.Replay, c::replay, 50.dp, desc = "Replay song")
                    RoundIcon(if (c.playing) Ic.Pause else Ic.Play, c::togglePlay, 70.dp, if (c.playing) Violet else Berry, Color.White, "Play or pause song")
                    Box(Modifier.scale(1f)) { RoundIcon(Ic.Sing, { c.singAlong = !c.singAlong }, 50.dp, tint = if (c.singAlong) Violet else Violet.copy(alpha = 0.35f), desc = "Sing-along voice") }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val colors = listOf(Teal, Berry, Color(0xFFFF7A45), Violet, Color(0xFF2E9BFF))
                val icons = listOf(Ic.Hand, Ic.Mic, Ic.Puzzle, null, Ic.Pencil)
                Act.entries.forEachIndexed { i, a ->
                    val done = c.progress.has(d.L, a)
                    Pressable({ c.startActivity(a) }, Modifier.weight(1f).shadow(3.dp, RoundedCornerShape(20.dp)).background(Color.White, RoundedCornerShape(20.dp))
                        .border(3.dp, if (done) Sun else Color(0xFFECE8FF), RoundedCornerShape(20.dp)).padding(vertical = 8.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(42.dp).background(colors[i], CircleShape), contentAlignment = Alignment.Center) {
                                val ic = icons[i]
                                if (ic != null) Icon(ic, null, Modifier.size(24.dp), tint = Color.White) else Text("అ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            }
                            Text(a.title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        }
                        if (done) StarIcon(Modifier.size(22.dp).align(Alignment.TopEnd).offset(4.dp, (-14).dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(t: String) = Text(t, color = Color(0xFF5B3FC4), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
    modifier = Modifier.background(Color(0xFFF1EDFF), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 4.dp))

// ---------- activity ----------
@Composable
fun ActivityScreen(c: AppController) {
    @Suppress("UNUSED_EXPRESSION") c.stars
    val a = c.act ?: return; val d = c.letter; val pr = a.prompt(d)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Ic.Close, c::closeActivity, desc = "Back to lesson")
            Pressable(c::repeatPrompt, Modifier.weight(1f).shadow(4.dp, RoundedCornerShape(24.dp)).background(Color.White, RoundedCornerShape(24.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pr.en, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Ink, textAlign = TextAlign.Center)
                    Text(pr.te, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center)
                }
            }
            Row(Modifier.height(48.dp).shadow(4.dp, RoundedCornerShape(24.dp)).background(Color.White, RoundedCornerShape(24.dp)).padding(start = 6.dp, end = 12.dp)
                .onGloballyPositioned { FxTarget.starCenter = it.boundsInWindow().center }, verticalAlignment = Alignment.CenterVertically) {
                StarIcon(); Text("${c.progress.count(d.L)}/5", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Ink)
            }
        }
        when (a) {
            Act.TELUGU -> {
                Spacer(Modifier.weight(1f))
                Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (i in c.teluguChoices) {
                        val p = c.picked; val bg = when { p?.first == i && p.second -> Color(0xFFC9F7CF); p?.first == i -> Color(0xFFFFD6D6); else -> Color.White }
                        Pressable({ c.pickTelugu(i) }, Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(24.dp)).background(bg, RoundedCornerShape(24.dp)).padding(12.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(LETTERS[i].te, fontSize = 30.sp, fontWeight = FontWeight.Black, color = TeluguPink)
                                Text(LETTERS[i].tr, fontSize = 14.sp, color = Color(0xFF8A8AA8), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Act.LISTEN -> { Spacer(Modifier.weight(1f)); ListenFoot(c) }
            Act.TRACE -> {
                TraceCanvas(d.L, hex(d.color), c.traceKey, onTone = { c.sfx.tap(it) }, onDone = { c.traced() }, modifier = Modifier.weight(1f).fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.Center) {
                    Pressable({ c.restartTrace() }, Modifier.shadow(5.dp, RoundedCornerShape(28.dp)).background(Color.White, RoundedCornerShape(28.dp)).padding(horizontal = 22.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Ic.Replay, null, Modifier.size(28.dp), tint = Color(0xFF2E9BFF)); Text("  Again", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2E9BFF)) }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun ListenFoot(c: AppController) {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) c.listen() else c.micDenied() }
    Row(Modifier.fillMaxWidth().padding(bottom = 30.dp), horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally)) {
        BigRound(Ic.Ear, "Listen", Teal) { c.sfx.play("pop"); c.sayLetterWord() }
        if (c.mic == Mic.FALLBACK) BigRound(Ic.Hand, "I said it!", Berry) { c.saidIt() }
        else {
            val ring = 1f + (c.micLevel * 8f).coerceAtMost(0.6f)
            Box(contentAlignment = Alignment.Center) {
                if (c.mic == Mic.LISTENING) Box(Modifier.size(128.dp).scale(ring).border(6.dp, Berry.copy(alpha = 0.45f), CircleShape))
                BigRound(Ic.Mic, "Your turn!", Berry) {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) c.listen()
                    else launcher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }
}

@Composable
private fun BigRound(icon: ImageVector, label: String, bg: Color, onClick: () -> Unit) =
    Pressable(onClick, Modifier.size(112.dp).shadow(8.dp, CircleShape).background(bg, CircleShape)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(48.dp), tint = Color.White)
            Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }

// ---------- grown-ups corner ----------
@Composable
fun ParentsDialog(c: AppController) {
    var confirm by remember { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION") c.stars
    Dialog(onDismissRequest = { c.showParents = false }) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(26.dp)).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("Grown-ups corner", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Ink)
            Text("${c.progress.total()} of 130 stars · ${c.progress.songsHeard()} of 26 rhymes heard", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            var music by remember { mutableStateOf(c.progress.music) }; var sfx by remember { mutableStateOf(c.progress.sfx) }; var voice by remember { mutableStateOf(c.progress.voice) }
            var lang by remember { mutableStateOf(c.progress.lang) }
            SettingRow("Music", music) { music = it; c.progress.music = it; c.applySettings() }
            SettingRow("Sound effects", sfx) { sfx = it; c.progress.sfx = it; c.applySettings() }
            SettingRow("Spoken voice", voice) { voice = it; c.progress.voice = it; c.applySettings() }
            Text("Voice language", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((k, label) in listOf("both" to "Eng + తెలుగు", "en" to "English", "te" to "తెలుగు")) {
                    FilterChip(selected = lang == k, onClick = { lang = k; c.progress.lang = k; c.applySettings() }, label = { Text(label) })
                }
            }
            Text(if (c.voice.hasTelugu) "Telugu voice: available ✓" else "Telugu voice: not installed. Install “Telugu” in the phone’s Text-to-speech settings so rhymes and words are spoken. Lyrics are still shown.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            Text("Offline: all 26 lessons are built into the app ✓", color = Muted, fontSize = 14.sp)
            Text("Meet the characters", fontWeight = FontWeight.Black, color = Ink, modifier = Modifier.padding(top = 12.dp))
            CHARACTERS.values.forEach { ch -> Text("${ch.name} (${ch.te}) — ${ch.about}", fontSize = 14.sp, color = Ink, modifier = Modifier.padding(top = 4.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                TextButton(onClick = { if (confirm) { c.resetProgress(); confirm = false } else confirm = true }) {
                    Text(if (confirm) "Tap again to reset" else "Reset progress", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                }
                Button(onClick = { c.showParents = false }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.Bold, color = Ink)
        Switch(checked = value, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Berry))
    }

@Suppress("unused") private suspend fun pause(ms: Long) = delay(ms)
