package com.malatangshop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// ======================================================================
// MARK: - Hello
// ======================================================================

private val showBowl = listOf(Food.Udon, Food.Beef, Food.BokChoy, Food.FishCake, Food.Corn, Food.Prawn, Food.Mushroom)

@Composable
fun HelloScreen(game: GameState) {
    val waiting = game.s.bowl.isNotEmpty() && !game.s.drunk
    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn(if (game.s.musicOn) "🎵 On" else "🎵 Off", if (game.s.musicOn) Pal.green else Pal.brown, 14, Modifier.width(84.dp)) { game.music(!game.s.musicOn); Audio.musicOn = game.s.musicOn }
            Btn(if (game.s.soundOn) "🔊 On" else "🔊 Off", if (game.s.soundOn) Pal.green else Pal.brown, 14, Modifier.width(84.dp)) { game.sound(!game.s.soundOn); Audio.soundOn = game.s.soundOn }
            Spacer(Modifier.weight(1f)); StarChip(game)
        }
        Txt("Malatang Shop", 42, Color.White, align = TextAlign.Center, modifier = Modifier.panel(Pal.red, hex(0x9C2F34), 24.dp).padding(horizontal = 22.dp, vertical = 8.dp))
        // the shopkeeper behind the counter, with today's bowl on top
        Box(Modifier.size(400.dp, 350.dp)) {
            Bob(1.5f, 1100, Modifier.align(Alignment.TopStart).offset(30.dp, 0.dp)) { Px("elf_tinsel_open", 250.dp) }
            Image(Pictures.named("counter"), null, Modifier.align(Alignment.BottomCenter).size(400.dp, 172.dp), contentScale = ContentScale.FillBounds)
            BowlPx(showBowl, 186.dp, Soup.Mala, modifier = Modifier.offset(200.dp, 50.dp))
            Steam(150.dp, 110.dp, Modifier.offset(218.dp, (-20).dp))
        }
        Column(Modifier.fillMaxWidth().panel(Color.White, Pal.red, 24.dp).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Txt("Who's hungry?", 20, Pal.red)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in Customer.entries) {
                    val on = c == game.customer
                    Column(Modifier.weight(1f).squish { game.choose(c); Audio.play(Sfx.Pop) }.panel(if (on) Pal.blush else Color.White, if (on) Pal.red else Pal.line, 18.dp).padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Px(c.art + if (on) "_open" else "_happy", 98.dp); Txt(c.title, 14, maxLines = 1)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Btn(if (waiting) "🍜 Back to my bowl" else "🍜 Make a bowl!", Pal.red, 26, Modifier.fillMaxWidth()) { game.start() }
            if (waiting) Btn("Start a new bowl", Pal.blue, 17, Modifier.fillMaxWidth()) { game.newBowl() }
            Txt(if (game.s.bowls == 0) "Fill a bowl, pick a soup, guess the price!" else "Bowls eaten: ${game.s.bowls}   ·   Perfect guesses: ${game.s.perfect}", 15, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ======================================================================
// MARK: - The shelves: swipe sideways to walk along, drag food down into your bowl
// ======================================================================

private const val SHELF_W = 352f
private const val BOTTOM = 252f

@Composable
fun ShelvesScreen(game: GameState) {
    val board = remember { DragBoard<Food>() }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val px = LocalDensity.current.density
    var full by remember { mutableIntStateOf(0) }
    LaunchedEffect(full) { if (full > 0) { delay(1800); full = 0 } }
    fun add(f: Food) { if (game.add(f)) Audio.play(Sfx.Drop) else { full++; Audio.play(Sfx.Oops) } }
    BoxWithConstraints(Modifier.fillMaxSize().board(board)) {
        val h = maxHeight.value; val top = h - BOTTOM
        Row(Modifier.fillMaxWidth().height(top.dp).horizontalScroll(scroll).padding(horizontal = 29.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (a in Aisle.entries) Shelf(a, top - 6f, board, top, ::add)
        }
        val here = ((scroll.value / px + SHELF_W / 2) / (SHELF_W + 16f)).toInt().coerceIn(0, Aisle.entries.size - 1)
        fun walk(to: Int) { scope.launch { scroll.animateScrollTo(((SHELF_W + 16f) * to * px).toInt()) }; Audio.play(Sfx.Tap) }
        if (here > 0) Arrow("◀", Modifier.align(Alignment.TopStart).offset((-4).dp, (top / 2 - 22).dp)) { walk(here - 1) }
        if (here < Aisle.entries.size - 1) Arrow("▶", Modifier.align(Alignment.TopEnd).offset(4.dp, (top / 2 - 22).dp)) { walk(here + 1) }

        // your bowl
        val over = board.held != null && board.at.y > top - 24
        Box(Modifier.offset(0.dp, top.dp).fillMaxWidth().height(BOTTOM.dp)) {
            Row(Modifier.align(Alignment.TopCenter), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in Aisle.entries.indices) Box(Modifier.size(if (i == here) 24.dp else 10.dp, 10.dp).background(if (i == here) Pal.red else Color.White, CircleShape))
            }
            Box(Modifier.align(Alignment.BottomStart).offset(4.dp, (-6).dp).graphicsLayer { val k = if (over) 1.05f else 1f; scaleX = k; scaleY = k }) {
                BowlPx(game.s.bowl, 272.dp, on = { i -> Modifier.squish { game.takeOut(i); Audio.play(Sfx.Tap) } })
            }
            Column(Modifier.align(Alignment.BottomEnd).padding(bottom = 12.dp).width(122.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt("${game.s.bowl.size} / $BOWL_SIZE", 26, if (game.full) Pal.darkGreen else Pal.ink, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().panel(Color.White, Pal.red, 18.dp).padding(vertical = 4.dp))
                Txt(if (game.s.bowl.isEmpty()) "Pick up to $BOWL_SIZE things" else "Tap food in the bowl to take it out", 13, align = TextAlign.Center, modifier = Modifier.background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp)).padding(6.dp))
                Btn("Soup ▶", Pal.red, 21, Modifier.fillMaxWidth(), enabled = game.s.bowl.isNotEmpty()) { game.toSoup() }
            }
        }
        if (full > 0) Tip("Your bowl is full! 🍜", Modifier.offset(46.dp, (top + 14).dp).width(200.dp))
        else if (game.s.bowl.isEmpty() && board.held == null) Tip("Drag food down into your bowl!", Modifier.offset(14.dp, (top + 14).dp).width(254.dp))
        board.held?.let { Pic(it.art, 104.dp, Modifier.centredAt(board.at, 104f)) }
    }
}

@Composable
private fun Arrow(t: String, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.size(46.dp).squish(onClick = onClick).panel(Pal.red, Color.White, 23.dp), contentAlignment = Alignment.Center) { Txt(t, 18, Color.White) }

/** The painted shelf: food stands on its three boards, with its name on the rail. */
@Composable
private fun Shelf(a: Aisle, height: Float, board: DragBoard<Food>, dropY: Float, add: (Food) -> Unit) {
    val rows = remember(a) { Food.entries.filter { it.aisle == a }.chunked(2) }
    Box(Modifier.size(SHELF_W.dp, height.dp)) {
        Image(Pictures.named(a.shelf), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        val s = (height * 0.2f).coerceAtMost(112f)
        // two rows stand on the lower boards, so nothing is out of reach
        val first = 3 - rows.size
        rows.forEachIndexed { r, row ->
            val floor = height * (0.334f + (r + first) * 0.2895f)
            row.forEachIndexed { c, f ->
                val cx = SHELF_W * (if (c == 0) 0.31f else 0.69f)
                val flat = f.isNoodle
                if (!flat) for (dx in listOf(-26f, 26f)) StandingFood(f, s * 0.78f, cx + dx, floor - 5f, 0.95f)
                else StandingFood(f, s * 1.12f, cx, floor - 26f, 1f)
                val side = if (flat) s * 1.12f else s
                Box(Modifier.offset((cx - side / 2).dp, (floor - side).dp).size(side.dp).draggable(board, f, upDownOnly = true, onTap = { add(f) }, onDrop = { if (it.y > dropY - 24) add(f) }), contentAlignment = Alignment.BottomCenter) {
                    Image(Pictures.named(f.art), null, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter, contentScale = ContentScale.Fit, alpha = if (board.held == f) 0.35f else 1f, filterQuality = FilterQuality.Medium)
                }
                Box(Modifier.offset((cx - 70).dp, (floor + height * 0.008f).dp).width(140.dp), contentAlignment = Alignment.Center) {
                    Txt(f.title, 13, maxLines = 1, modifier = Modifier.background(Color.White, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 1.dp))
                }
            }
        }
        if (first > 0) Box(Modifier.offset(0.dp, (height * 0.09f).dp).fillMaxWidth().height((height * 0.24f).dp), contentAlignment = Alignment.Center) {
            Txt("The heavier your bowl,\nthe more it costs!", 18, lerp(a.color, Pal.ink, 0.45f), align = TextAlign.Center)
        }
        Txt(a.title, 18, Color.White, modifier = Modifier.align(Alignment.TopCenter).offset(y = (height * 0.004f).dp).background(lerp(a.color, Pal.ink, 0.3f), RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 3.dp))
    }
}

@Composable
private fun StandingFood(f: Food, side: Float, cx: Float, floor: Float, alpha: Float) =
    Image(Pictures.named(f.art), null, Modifier.offset((cx - side / 2).dp, (floor - side).dp).size(side.dp), alignment = Alignment.BottomCenter, contentScale = ContentScale.Fit, alpha = alpha, filterQuality = FilterQuality.Medium)

// ======================================================================
// MARK: - Soup bases
// ======================================================================

@Composable
fun SoupScreen(game: GameState) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Bob(1.5f, 1100) { Px(if (game.s.soup == null) "elf_tinsel" else "elf_tinsel_open", 150.dp) }
            Bubble(game.s.soup?.let { "${it.title}! ${it.about}" } ?: "Which soup shall I cook your food in?", 240.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            for (row in Soup.entries.chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (x in row) {
                    val on = game.s.soup == x
                    Column(Modifier.width(131.dp).squish { game.chooseSoup(x); Audio.play(Sfx.Pop) }.panel(if (on) lerp(x.color, Color.White, 0.72f) else Color.White, if (on) x.color else Pal.line, 22.dp).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Bob(if (on) 3f else 0f, 420) { Px("pot_${x.art}", 80.dp) }
                        Txt(x.title, 14, maxLines = 1)
                        Txt("+ ${money(x.price)}", 16, Color.White, modifier = Modifier.background(x.color, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 1.dp))
                    }
                }
            }
        }
        BowlPx(game.s.bowl, 236.dp)
        Btn("Weigh my bowl ▶", Pal.red, 22, Modifier.fillMaxWidth().padding(bottom = 8.dp), enabled = game.s.soup != null) { game.toTill() }
    }
}

// ======================================================================
// MARK: - The till: guess the price
// ======================================================================

@Composable
fun TillScreen(game: GameState) {
    val soup = game.s.soup ?: return
    var hint by remember { mutableStateOf(false) }
    val done = game.s.guessed
    val shown = remember { Animatable(if (done) game.total.toFloat() else 0f) }
    LaunchedEffect(done) { if (done && shown.value != game.total.toFloat()) { shown.animateTo(game.total.toFloat(), tween(1300)); Audio.play(if (game.stars == 3) Sfx.LevelUp else Sfx.Coins) } }
    val counted = done && shown.value.roundToInt() == game.total
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        // the shopkeeper, the till and your bowl
        Box(Modifier.fillMaxWidth().height(456.dp)) {
            Bob(1.5f, 1100, Modifier.offset(4.dp, 74.dp)) { Px(if (counted) "elf_tinsel_open" else "elf_tinsel", 260.dp) }
            Bubble(
                when {
                    counted && game.stars == 3 -> "Exactly right! Your soup is FREE! 🎉"
                    counted && game.stars == 2 -> "Ooh, so close! Great guess!"
                    counted -> "Good try! It's ${money(game.total)}."
                    done -> "Let me see…"
                    else -> "It weighs ${weight(game.s.bowl)} grams! How much do you think it costs?"
                }, 246.dp, 17, Modifier.align(Alignment.TopEnd).offset((-2).dp, 4.dp),
            )
            Image(Pictures.named("counter"), null, Modifier.align(Alignment.BottomCenter).size(410.dp, 182.dp), contentScale = ContentScale.FillBounds)
            BowlPx(game.s.bowl, 158.dp, modifier = Modifier.offset(132.dp, 178.dp))
            Bob(if (done && !counted) 5f else 0f, 160, Modifier.offset(272.dp, 164.dp)) { Px("register", 144.dp) }
        }
        if (!done) {
            Column(Modifier.fillMaxWidth().panel(Color.White, Pal.red, 24.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt("My guess", 18, Pal.red)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (by in listOf(-5, -1)) Btn("−${-by}", Pal.blue, 21, Modifier.weight(1f), enabled = game.s.guess > 1) { game.nudge(by) }
                    Txt(money(game.s.guess), 46, Pal.darkGreen, align = TextAlign.Center, modifier = Modifier.width(112.dp), maxLines = 1)
                    for (by in listOf(1, 5)) Btn("+$by", Pal.green, 21, Modifier.weight(1f), enabled = game.s.guess < MAX_GUESS) { game.nudge(by) }
                }
                if (hint) Txt("Every $GRAMS_PER_DOLLAR grams costs \$1.\nThen add ${money(soup.price)} for the ${soup.title.lowercase()} soup.", 16, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().background(hex(0xFFF1C4), RoundedCornerShape(14.dp)).padding(8.dp))
                else Btn("💡 Give me a clue", Pal.gold, 16, Modifier.width(210.dp)) { hint = true }
            }
            Btn("That's my guess!", Pal.red, 23, Modifier.fillMaxWidth().padding(bottom = 8.dp)) { game.lockGuess() }
        } else {
            Column(Modifier.fillMaxWidth().panel(Color.White, Pal.red, 24.dp).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Line("Your bowl, ${weight(game.s.bowl)} g", money(foodPrice(game.s.bowl)))
                Line("${soup.title} soup", money(soup.price))
                Box(Modifier.fillMaxWidth().height(2.dp).background(Pal.line))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Txt("It costs", 22, modifier = Modifier.weight(1f)); Txt(money(shown.value.roundToInt()), 40, Pal.darkGreen) }
                Line("You guessed", money(game.s.guess))
                Box(Modifier.height(62.dp), contentAlignment = Alignment.Center) { if (counted) Stars(game.stars, 56.dp) }
            }
            Btn("🔥 Cook my soup!", Pal.red, 23, Modifier.fillMaxWidth().padding(bottom = 8.dp), enabled = counted) { game.cook() }
        }
    }
}

@Composable
private fun Line(a: String, b: String) = Row(Modifier.fillMaxWidth()) { Txt(a, 17, modifier = Modifier.weight(1f), maxLines = 1); Txt(b, 17, Pal.brown) }

// ======================================================================
// MARK: - Cooking: everything hops into the pot
// ======================================================================

private const val POT_TALL = 893f / 1248f

@Composable
fun CookingScreen(game: GameState) {
    val soup = game.s.soup ?: return
    val foods = game.s.bowl
    val time = remember { Animatable(0f) }          // one food after the other, then a little simmer
    val end = foods.size + 5f
    LaunchedEffect(Unit) {
        launch { foods.forEach { _ -> delay(430); Audio.play(Sfx.Pop) } }
        time.animateTo(end, tween((end * 430).toInt(), easing = androidx.compose.animation.core.LinearEasing))
        Audio.play(Sfx.Ding); game.serve()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val h = maxHeight.value; val w = maxWidth.value
        val pw = 380f; val ph = pw * POT_TALL; val px = (w - pw) / 2; val py = h * 0.80f - ph
        val t = time.value
        Bubble(if (t < foods.size) "In it goes!" else "Bubble, bubble…\nnearly ready!", 220.dp, 21, Modifier.align(Alignment.TopCenter).offset(y = (py - 330).coerceAtLeast(12f).dp))
        Bob(3f, 500, Modifier.align(Alignment.TopCenter).offset(y = (py - 236).dp)) { Px("elf_tinsel_open", 390.dp) }
        Image(Pictures.named("counter"), null, Modifier.offset((-20).dp, (h * 0.735f).dp).requiredWidth((w + 40).dp).height((h * 0.29f).dp), alignment = Alignment.TopCenter, contentScale = ContentScale.FillBounds)
        Pot(soup, pw, Modifier.offset(px.dp, py.dp), front = false)
        foods.forEachIndexed { i, f ->
            val k = (t - i).coerceIn(0f, 1f)
            if (k > 0f) {
                val lane = 0.27f + 0.46f * ((i * 3) % 8) / 7f
                val rest = py + ph * (0.20f + 0.07f * (i % 3))
                val fall = FastOutLinearInEasing.transform(k)
                val bob = if (k >= 1f) sin(t * 3f + i * 1.7f) * 5f else 0f
                val y = -80f + (rest + 80f) * fall + bob
                val cooked = t > foods.size + 1.5f
                Pic(if (cooked) f.cookedArt else f.art, 92.dp, Modifier.offset((px + pw * lane - 46).dp, (y - 46).dp).graphicsLayer { rotationZ = if (k < 1f) (1 - k) * 140f else sin(t * 2f + i) * 7f })
            }
        }
        Pot(soup, pw, Modifier.offset(px.dp, py.dp), front = true)
        Steam(300.dp, 230.dp, Modifier.offset(((w - 300) / 2).dp, (py - 170).dp))
    }
}

/** The pot; [front] is only the part in front of what's floating in it. */
@Composable
private fun Pot(soup: Soup, width: Float, modifier: Modifier, front: Boolean) {
    val pic = Pictures.named("pot_${soup.art}")
    Canvas(modifier.size(width.dp, (width * POT_TALL).dp)) {
        fun pot() = drawImage(pic, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
        if (!front) pot() else {
            val c = Offset(size.width * 0.5f, size.height * 0.228f); val rx = size.width * 0.342f; val ry = size.height * 0.178f
            clipPath(Path().apply { addOval(Rect(c.x - rx, c.y - ry, c.x + rx, c.y + ry)); addRect(Rect(0f, -1f, size.width, c.y)) }, ClipOp.Difference) { pot() }
        }
    }
}

// ======================================================================
// MARK: - The table: eat your soup
// ======================================================================

private val yums = listOf("Yum! 😋", "Mmmm! 💖", "So tasty!", "Slurp! 🍜", "Munch munch!", "Wow, delicious!")

@Composable
fun TableScreen(game: GameState) {
    val soup = game.s.soup ?: return
    val board = remember { DragBoard<Int>() }
    var said by remember { mutableStateOf("") }
    var bite by remember { mutableIntStateOf(0) }
    var chewing by remember { mutableStateOf(false) }
    LaunchedEffect(bite) { if (bite > 0) { chewing = true; delay(900); chewing = false; delay(900); said = "" } }
    fun yum() { said = yums[(bite * 5 + 1) % yums.size]; bite++; Audio.play(Sfx.Munch) }
    BoxWithConstraints(Modifier.fillMaxSize().board(board)) {
        val h = maxHeight.value; val w = maxWidth.value
        val tableTop = h * 0.585f; val eh = 372f
        val head = tableTop - eh * 0.84f
        val mouth = Offset(w / 2, head + eh * 0.47f)
        fun near(p: Offset, by: Float) = abs(p.x - mouth.x) < by && abs(p.y - mouth.y) < by * 0.9f
        fun feed(i: Int) { if (!chewing && game.eat(i)) { board.held = null; yum() } }
        val held = board.held?.takeIf { it in game.foodLeft }
        val art = game.customer.art + when { chewing -> "_chew"; held != null && near(board.at, 190f) -> "_open"; game.s.drunk -> "_open"; else -> "_happy" }
        // your customer sits behind the table
        Box(Modifier.offset(0.dp, 0.dp).fillMaxWidth().height(tableTop.dp).clipToBounds(), contentAlignment = Alignment.TopCenter) {
            Bob(if (chewing) 4f else 1.5f, if (chewing) 140 else 1000, Modifier.wrapContentHeight(Alignment.Top, unbounded = true).offset(y = head.dp)) { Px(art, eh.dp) }
        }
        if (said.isNotEmpty()) Bubble(said, 150.dp, 18, Modifier.align(Alignment.TopCenter).offset(118.dp, (head - 34).coerceAtLeast(2f).dp))
        // the bowl
        val bw = 330f; val by = h * 0.80f - bw * BOWL_TALL
        BowlPx(if (game.s.drunk) emptyList() else game.s.bowl, bw.dp, if (game.s.drunk) null else soup, game.s.eaten, held, Modifier.offset(((w - bw) / 2).dp, by.dp)) { i ->
            Modifier.draggable(board, i, onTap = { feed(i) }, onMove = { if (near(it, 62f)) feed(i) }, onDrop = { if (near(it, 110f)) feed(i) })
        }
        if (!game.s.drunk) Steam(230.dp, 150.dp, Modifier.offset(((w - 230) / 2).dp, (by - 96).dp))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                game.s.drunk -> {
                    Txt("All gone! What a yummy bowl! 💖", 21, Pal.red, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().panel(Color.White, Pal.red, 20.dp).padding(10.dp))
                    Btn("🍜 Make another bowl", Pal.red, 23, Modifier.fillMaxWidth()) { game.newBowl() }
                }
                game.foodLeft.isEmpty() -> Btn("🥣 Drink up the soup!", Pal.red, 23, Modifier.fillMaxWidth()) { game.drinkSoup(); yum(); Audio.play(Sfx.LevelUp) }
                else -> { Tip("Drag the food up to eat it!", size = 18); Txt("${game.foodLeft.size} left", 16, modifier = Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 3.dp)) }
            }
        }
        // in your chopsticks
        if (held != null) {
            Pic(game.s.bowl[held].cookedArt, 92.dp, Modifier.centredAt(board.at, 92f))
            Px("chopsticks", 150.dp, Modifier.offset((board.at.x - 8).dp, (board.at.y - 26).dp).graphicsLayer { rotationZ = 180f; scaleX = -1f })
        }
    }
}
