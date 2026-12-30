package com.malatangshop

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where you are: hello → shelves → soup → till → cooking → table. */
@Serializable enum class Step { Hello, Shelves, SoupBase, Till, Cooking, Table }

/** Everything that is remembered. New things need a default, so old saves still load. */
@Serializable
data class Save(
    val step: Step = Step.Hello,
    val customer: Int = 0,
    val bowl: List<Food> = emptyList(),
    val soup: Soup? = null,
    val guess: Int = 10,
    val guessed: Boolean = false,
    val eaten: List<Int> = emptyList(),   // places in the bowl that are empty again
    val drunk: Boolean = false,           // the soup is all gone too
    val stars: Int = 0,
    val bowls: Int = 0,
    val perfect: Int = 0,
    val soundOn: Boolean = true,
    val musicOn: Boolean = true,
)

/** All the rules. */
class GameState(private val prefs: SharedPreferences?) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    var s by mutableStateOf(prefs?.getString("save", null)?.let { runCatching { json.decodeFromString(Save.serializer(), it) }.getOrNull() } ?: Save())
        private set

    private fun set(new: Save) { s = new; prefs?.edit()?.putString("save", json.encodeToString(Save.serializer(), new))?.apply() }

    val customer get() = Customer.entries[s.customer.mod(Customer.entries.size)]
    val full get() = s.bowl.size >= BOWL_SIZE
    val total get() = price(s.bowl, s.soup ?: Soup.Bone)
    val stars get() = starsFor(s.guess, total)
    val foodLeft get() = s.bowl.indices.filter { it !in s.eaten }

    fun choose(c: Customer) = set(s.copy(customer = c.ordinal))
    fun sound(on: Boolean) = set(s.copy(soundOn = on))
    fun music(on: Boolean) = set(s.copy(musicOn = on))

    /** A clean, empty bowl. */
    fun newBowl() = set(s.copy(step = Step.Shelves, bowl = emptyList(), soup = null, guess = 10, guessed = false, eaten = emptyList(), drunk = false))

    /** Puts [f] in the bowl; false if it's full. */
    fun add(f: Food): Boolean { if (full || s.step != Step.Shelves) return false; set(s.copy(bowl = s.bowl + f)); return true }
    fun takeOut(i: Int) { if (s.step == Step.Shelves && i in s.bowl.indices) set(s.copy(bowl = s.bowl.filterIndexed { k, _ -> k != i })) }
    fun chooseSoup(x: Soup) { if (s.step == Step.SoupBase) set(s.copy(soup = x)) }

    fun toSoup() { if (s.bowl.isNotEmpty()) set(s.copy(step = Step.SoupBase)) }
    fun toTill() { if (s.bowl.isNotEmpty() && s.soup != null) set(s.copy(step = Step.Till)) }

    fun nudge(by: Int) { if (!s.guessed) set(s.copy(guess = (s.guess + by).coerceIn(1, MAX_GUESS))) }
    /** Locks in your guess and gives you the stars. */
    fun lockGuess() {
        if (s.guessed || s.step != Step.Till) return
        set(s.copy(guessed = true, stars = s.stars + stars, perfect = s.perfect + if (stars == 3) 1 else 0))
    }
    fun cook() { if (s.guessed) set(s.copy(step = Step.Cooking)) }
    fun serve() { if (s.step == Step.Cooking) set(s.copy(step = Step.Table)) }

    fun eat(i: Int): Boolean { if (s.step != Step.Table || i !in foodLeft) return false; set(s.copy(eaten = s.eaten + i)); return true }
    fun drinkSoup() { if (s.step == Step.Table && foodLeft.isEmpty() && !s.drunk) set(s.copy(drunk = true, bowls = s.bowls + 1)) }

    /** The Back button. Returns false when there's nowhere to go back to (then the app closes). Once you've guessed, there's no going back to change the bowl. */
    fun back(): Boolean {
        when (s.step) {
            Step.Hello -> return false
            Step.Shelves -> set(s.copy(step = Step.Hello))
            Step.SoupBase -> set(s.copy(step = Step.Shelves))
            Step.Till -> if (!s.guessed) set(s.copy(step = Step.SoupBase))
            Step.Cooking -> {}
            Step.Table -> set(s.copy(step = Step.Hello))
        }
        return true
    }
    /** From the first screen: carry on with the bowl you had, or start a new one. */
    fun start() = when { s.bowl.isEmpty() || s.drunk || s.soup == null && s.guessed -> newBowl(); s.guessed -> set(s.copy(step = Step.Table)); else -> set(s.copy(step = Step.Shelves)) }
}
