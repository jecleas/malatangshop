package com.malatangshop

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/** How tall the bowl picture is compared to its width. */
const val BOWL_TALL = 796f / 976f

/** A spot in the bowl: middle x, y and width as parts of the bowl's width, and how much it leans. */
class Spot(val x: Float, val y: Float, val w: Float, val lean: Float)

private val noodleSpots = listOf(Spot(.50f, .33f, .56f, 0f), Spot(.37f, .37f, .48f, -5f), Spot(.64f, .36f, .48f, 6f), Spot(.50f, .27f, .5f, 3f), Spot(.5f, .43f, .5f, -3f), Spot(.34f, .30f, .42f, 5f), Spot(.67f, .29f, .42f, -5f), Spot(.5f, .38f, .5f, 0f))
private val foodSpots = listOf(Spot(.32f, .20f, .25f, -9f), Spot(.69f, .20f, .25f, 8f), Spot(.50f, .40f, .25f, 4f), Spot(.51f, .14f, .25f, -4f), Spot(.21f, .32f, .23f, 10f), Spot(.80f, .32f, .23f, -8f), Spot(.34f, .43f, .24f, -6f), Spot(.67f, .43f, .24f, 8f))

/** Where everything in the bowl lies: noodles in the middle, the rest tucked in round them. */
fun spots(foods: List<Food>): List<Spot> {
    var n = 0; var f = 0
    return foods.map { if (it.isNoodle) noodleSpots[n++ % noodleSpots.size] else foodSpots[f++ % foodSpots.size] }
}

/**
 * The bowl with your food in it. With a [soup] the food is cooked and sits in the broth; the front of the bowl is always drawn
 * over the food, so things are really inside it. [gone] places are empty; [on] can make a food tappable or draggable.
 */
@Composable
fun BowlPx(foods: List<Food>, width: Dp, soup: Soup? = null, gone: List<Int> = emptyList(), hidden: Int? = null, modifier: Modifier = Modifier, on: @Composable (Int) -> Modifier = { Modifier }) {
    val w = width.value
    Box(modifier.size(width, width * BOWL_TALL)) {
        Image(Pictures.named("bowl"), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        if (soup != null) Image(Pictures.named("broth_${soup.art}"), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        val at = spots(foods)
        for (i in foods.indices.sortedBy { if (foods[it].isNoodle) at[it].y - 1f else at[it].y }) if (i !in gone) key(i) {
            val sp = at[i]; val art = if (soup != null) foods[i].cookedArt else foods[i].art
            val pic = Pictures.named(art); val big = maxOf(pic.width, pic.height).toFloat()
            val pw = w * sp.w * pic.width / big; val ph = w * sp.w * pic.height / big
            Box(Modifier.offset((w * sp.x - pw / 2).dp, (w * sp.y - ph / 2).dp).size(pw.dp, ph.dp).then(on(i))) {
                Image(pic, null, Modifier.fillMaxSize().graphicsLayer { rotationZ = sp.lean; alpha = if (hidden == i) 0f else 1f; compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                    drawContent()
                    // the bottom of it disappears down into the soup
                    if (soup != null) drawRect(Brush.verticalGradient(0f to Color.Black, (if (foods[i].isNoodle) .72f else .62f) to Color.Black, (if (foods[i].isNoodle) .98f else .86f) to Color.Transparent), blendMode = BlendMode.DstIn)
                }, contentScale = ContentScale.FillBounds)
            }
        }
        Image(Pictures.named("bowl_front"), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}

/** Soft steam rising. */
@Composable
fun Steam(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "steam").animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Canvas(modifier.size(width, height)) {
        for (i in 0 until 15) {
            val p = (t + i / 15f) % 1f
            val x = size.width * (0.22f + 0.28f * (i % 3)) + sin((p * 5f + i) * 1.3f) * size.width * 0.05f
            val r = size.width * (0.07f + 0.10f * p)
            val c = Offset(x, size.height * (1f - p) * 0.9f + r)
            val a = 0.42f * sin(p * Math.PI.toFloat())
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = a), Color.White.copy(alpha = 0f)), c, r), r, c)
        }
    }
}
