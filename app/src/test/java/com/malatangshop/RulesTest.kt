package com.malatangshop

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private fun shopping(vararg f: Food) = GameState(null).apply { newBowl(); f.forEach { add(it) } }

    @Test fun everyPriceIsWholeDollars() { for (f in Food.entries) { assertEquals(0, f.grams % GRAMS_PER_DOLLAR); assertTrue(foodPrice(listOf(f)) in 1..3) } }   // the clue says $1, $2 or $3

    @Test fun shelvesAreFilledButNotOverfull() { for (a in Aisle.entries) assertTrue(Food.entries.count { it.aisle == a } in 3..6) }

    @Test fun priceIsWeightPlusSoup() {
        assertEquals(450, weight(listOf(Food.Beef, Food.Udon, Food.Corn, Food.BokChoy)))
        assertEquals(9 + 4, price(listOf(Food.Beef, Food.Udon, Food.Corn, Food.BokChoy), Soup.Mala))
    }

    @Test fun theDearestBowlCanBeGuessed() { assertTrue(price(List(BOWL_SIZE) { Food.entries.maxBy { it.grams } }, Soup.entries.maxBy { it.price }) <= MAX_GUESS) }

    @Test fun starsDependOnHowCloseYouAre() {
        assertEquals(listOf(1, 2, 2, 3, 2, 2, 1), (7..13).map { starsFor(it, 10) })
    }

    @Test fun theBowlHoldsEight() { val g = shopping(); repeat(8) { assertTrue(g.add(Food.Egg)) }; assertFalse(g.add(Food.Egg)); g.takeOut(0); assertEquals(7, g.s.bowl.size) }

    @Test fun youCantSkipAhead() {
        val g = shopping(); g.toSoup(); assertEquals(Step.Shelves, g.s.step)      // empty bowl
        g.add(Food.Egg); g.toSoup(); g.toTill(); assertEquals(Step.SoupBase, g.s.step)   // no soup yet
        g.chooseSoup(Soup.Curry); g.toTill(); g.cook(); assertEquals(Step.Till, g.s.step)  // no guess yet
    }

    @Test fun aWholeMeal() {
        val g = shopping(Food.Egg, Food.Beef); g.toSoup(); g.chooseSoup(Soup.Bone); g.toTill()
        assertEquals(7, g.total); repeat(3) { g.nudge(-1) }; g.lockGuess(); g.lockGuess()
        assertEquals(3, g.s.stars); assertEquals(1, g.s.perfect)     // locking twice doesn't pay twice
        g.nudge(5); assertEquals(7, g.s.guess); g.back(); assertEquals(Step.Till, g.s.step)
        g.cook(); g.serve(); g.drinkSoup(); assertFalse(g.s.drunk)   // food first
        assertTrue(g.eat(1)); assertFalse(g.eat(1)); assertTrue(g.eat(0)); g.drinkSoup(); g.drinkSoup()
        assertTrue(g.s.drunk); assertEquals(1, g.s.bowls)
        g.back(); g.start(); assertEquals(Step.Shelves, g.s.step); assertTrue(g.s.bowl.isEmpty()); assertEquals(3, g.s.stars)
    }

    @Test fun leavingTheTableKeepsYourSoup() {
        val g = shopping(Food.Egg, Food.Corn); g.toSoup(); g.chooseSoup(Soup.Mala); g.toTill(); g.lockGuess(); g.cook(); g.serve(); g.eat(0)
        g.back(); g.start(); assertEquals(Step.Table, g.s.step); assertEquals(listOf(1), g.foodLeft)
    }

    @Test fun guessStaysInRange() { val g = shopping(Food.Egg); repeat(20) { g.nudge(-5) }; assertEquals(1, g.s.guess); repeat(20) { g.nudge(5) }; assertEquals(MAX_GUESS, g.s.guess) }
}
