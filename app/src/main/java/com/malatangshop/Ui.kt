@file:OptIn(ExperimentalTextApi::class)

package com.malatangshop

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// MARK: - Pictures

object Pictures {
    private val kept = object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 70   // keeps memory small on phones
    }
    fun named(name: String): ImageBitmap = kept.getOrPut(name) { Art.image(name) ?: ImageBitmap(1, 1) }
}

/** A picture, [height] tall. */
@Composable
fun Px(name: String, height: Dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val image = Pictures.named(name)
    Canvas(modifier.size(height * (image.width.toFloat() / image.height), height)) {
        drawImage(image, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alpha, filterQuality = FilterQuality.Medium)
    }
}

/** A picture that fits inside a square. */
@Composable
fun Pic(name: String, side: Dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Image(Pictures.named(name), null, modifier.size(side), contentScale = ContentScale.Fit, alpha = alpha, filterQuality = FilterQuality.Medium)
}

@Composable
fun Backdrop(name: String) = Image(Pictures.named(name), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)

/** Bobs gently up and down. */
@Composable
fun Bob(by: Float = 4f, millis: Int = 900, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val y by rememberInfiniteTransition(label = "bob").animateFloat(-by, by, infiniteRepeatable(tween(millis, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    Box(modifier.graphicsLayer { translationY = y * density }) { content() }
}

// MARK: - Text & buttons

val Fredoka = FontFamily(listOf(400, 500, 600, 700).map { w -> Font(R.font.fredoka, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w))) })

@Composable
fun Txt(text: String, size: Int, color: Color = Pal.ink, weight: FontWeight = FontWeight.Bold, align: TextAlign = TextAlign.Start, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    BasicText(text, modifier, maxLines = maxLines, style = TextStyle(fontFamily = Fredoka, fontWeight = weight, fontSize = size.sp, color = color, textAlign = align, lineHeight = (size * 1.2f).sp))
}

@Composable
fun Modifier.squish(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "squish")
    return graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.5f }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

/** A soft rounded card with a warm outline. */
fun Modifier.panel(color: Color = Pal.cream, border: Color = Pal.ink, radius: Dp = 16.dp) =
    this.background(border, RoundedCornerShape(radius)).padding(2.5.dp).background(color, RoundedCornerShape((radius - 2.5.dp).coerceAtLeast(2.dp)))

/** A glossy jelly button. */
@Composable
fun Btn(text: String, color: Color, size: Int = 18, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val edge = lerp(color, Pal.ink, 0.45f)
    Box(modifier.squish(enabled) { Audio.play(Sfx.Tap); onClick() }) {
        Box(Modifier.matchParentSize().offset(y = 4.dp).background(edge, RoundedCornerShape(18.dp)))
        Box(
            Modifier.fillMaxWidth().panel(color, edge, 18.dp)
                .drawBehind {
                    val m = 7.dp.toPx()
                    drawRoundRect(Color.White.copy(alpha = 0.26f), Offset(m, 3.dp.toPx()), Size(this.size.width - 2 * m, this.size.height * 0.36f), CornerRadius(12.dp.toPx()))
                }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) { Txt(text, size, Color.White, align = TextAlign.Center) }
    }
}

@Composable
fun Bubble(text: String, width: Dp = 230.dp, size: Int = 17, modifier: Modifier = Modifier) =
    Txt(text, size, align = TextAlign.Center, modifier = modifier.width(width).panel(Color.White, Pal.red, 20.dp).padding(horizontal = 12.dp, vertical = 10.dp))

/** A little label that can be read on top of any picture. */
@Composable
fun Tip(text: String, modifier: Modifier = Modifier, color: Color = Pal.red, size: Int = 15) =
    Txt(text, size, Color.White, align = TextAlign.Center, modifier = modifier.background(color, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 4.dp))

@Composable
fun Stars(n: Int, side: Dp) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (i in 1..3) Pic("star", side, alpha = if (i <= n) 1f else 0.18f) }

// MARK: - The whole app

/** Every screen is laid out on a stage 430 wide (and at least 860 tall), then scaled to fit the phone. */
private val STAGE_W = 430.dp
private val MIN_STAGE_H = 860.dp

@Composable
fun GameApp(game: GameState) {
    val step = game.s.step
    LaunchedEffect(step == Step.Table) { Audio.music(if (step == Step.Table) Music.Table else Music.Shop) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        Box(Modifier.fillMaxSize().background(hex(0xFDEBDD))) {
            Backdrop(if (step == Step.Table) "bg_kitchen" else "bg_market")
            // evening lantern light over the shop
            if (step != Step.Table) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(hex(0xFFB27A).copy(alpha = 0.34f), hex(0xFFD9A8).copy(alpha = 0.20f)))))
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val scale = minOf(maxWidth / STAGE_W, maxHeight / MIN_STAGE_H)
                Box(Modifier.align(Alignment.Center).requiredSize(maxWidth / scale, maxHeight / scale).graphicsLayer { scaleX = scale; scaleY = scale }) {
                    Crossfade(step, label = "step") { st ->
                        when (st) {
                            Step.Hello -> HelloScreen(game)
                            Step.Shelves -> Page(game, "Fill your bowl") { ShelvesScreen(game) }
                            Step.SoupBase -> Page(game, "Pick a soup") { SoupScreen(game) }
                            Step.Till -> Page(game, "How much is it?") { TillScreen(game) }
                            Step.Cooking -> CookingScreen(game)
                            Step.Table -> Page(game, "Time to eat!") { TableScreen(game) }
                        }
                    }
                }
            }
        }
    }
}

/** Back button, title and your stars, then the screen. */
@Composable
private fun Page(game: GameState, title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (game.s.step == Step.Till && game.s.guessed) Spacer(Modifier.width(92.dp)) else Btn("← Back", Pal.red, 16, Modifier.width(92.dp)) { game.back() }
            Txt(title, 22, align = TextAlign.Center, modifier = Modifier.weight(1f).panel(Color.White, Pal.red, 18.dp).padding(vertical = 6.dp), maxLines = 1)
            StarChip(game)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
fun StarChip(game: GameState) = Row(Modifier.panel(hex(0xFFF1C4), Pal.gold, 18.dp).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Pic("star", 24.dp); Txt("${game.s.stars}", 19)
}
