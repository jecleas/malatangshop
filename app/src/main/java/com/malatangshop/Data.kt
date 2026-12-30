package com.malatangshop

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlin.math.abs

fun hex(v: Long): Color = Color(0xFF000000L or v)

object Pal {
    val ink = hex(0x5B3644)
    val red = hex(0xDE4B4B)
    val green = hex(0x43AD74)
    val darkGreen = hex(0x2C8557)
    val gold = hex(0xF5B63C)
    val blue = hex(0x4F8FE0)
    val pink = hex(0xF7749C)
    val brown = hex(0xA0664A)
    val cream = hex(0xFFF9F0)
    val blush = hex(0xFFE3DC)
    val line = hex(0xEBD3C6)
}

/** The shelves you walk along. */
enum class Aisle(val title: String, val shelf: String, val color: Color) {
    Veg("Veggies", "shelf_drinks", hex(0x5FB98F)),
    Meat("Meat & Seafood", "shelf_sweets", hex(0xE77C9B)),
    Noodle("Noodles", "shelf_frozen", hex(0x6EA0DC)),
    Extra("Dumplings & Goodies", "shelf_hot", hex(0xD08A5C)),
}

/** Everything you can put in your bowl. Weights are always whole 50 g steps, so every price is a whole number of dollars. */
@Serializable enum class Food(val title: String, val art: String, val aisle: Aisle, val grams: Int) {
    BokChoy("Bok choy", "i_bokchoy", Aisle.Veg, 50), Broccoli("Broccoli", "i_broccoli", Aisle.Veg, 50),
    Mushroom("Mushroom", "i_mushroom", Aisle.Veg, 50), Corn("Corn", "i_corn", Aisle.Veg, 100),
    Carrot("Carrot", "carrot", Aisle.Veg, 50), Potato("Potato", "i_potato", Aisle.Veg, 100),
    Beef("Beef", "i_beef", Aisle.Meat, 150), Pork("Pork belly", "i_pork", Aisle.Meat, 100),
    Lamb("Lamb", "i_lamb", Aisle.Meat, 150), Chicken("Chicken", "i_chicken", Aisle.Meat, 100),
    Prawn("Prawn", "i_prawn", Aisle.Meat, 50), Crab("Crab", "i_crab", Aisle.Meat, 150),
    Udon("Udon", "i_udon", Aisle.Noodle, 150), EggNoodles("Egg noodles", "i_ramen", Aisle.Noodle, 100),
    GlassNoodles("Glass noodles", "i_glass", Aisle.Noodle, 100), GreenNoodles("Spinach noodles", "i_green", Aisle.Noodle, 100),
    FishCake("Fish cake", "i_naruto", Aisle.Extra, 50), FishBalls("Fish ball stick", "i_oden", Aisle.Extra, 100),
    Dumpling("Dumpling", "i_dumpling", Aisle.Extra, 50), Egg("Egg", "i_egg", Aisle.Extra, 50),
    Cheese("Cheese", "i_cheese", Aisle.Extra, 50), Tomato("Tomato", "i_tomato", Aisle.Extra, 100);

    val isNoodle get() = aisle == Aisle.Noodle
    /** How it looks once it has been in the hot soup. */
    val cookedArt get() = if (this == Beef || this == Pork || this == Lamb) art + "_cooked" else art
}

/** The soup bases. */
@Serializable enum class Soup(val title: String, val about: String, val price: Int, val art: String, val color: Color) {
    Mala("Spicy mala", "Red, hot and tingly!", 4, "mala", hex(0xD0402E)),
    Bone("Creamy bone", "Mild, milky and cosy", 3, "bone", hex(0xC79A6E)),
    Tomato("Tomato", "Sweet and tangy", 3, "tomato", hex(0xEE7B40)),
    Mushroom("Mushroom", "Warm and earthy", 2, "mushroom", hex(0x9A6638)),
    Curry("Golden curry", "Yummy and gentle", 4, "curry", hex(0xE0A021)),
}

/** Who is eating today. Each has happy, open and chew pictures. */
enum class Customer(val title: String, val art: String) {
    Royal("Princess", "look_royal"), Snowday("Earmuffs", "look_snowday_boy"), Sleepy("Pyjamas", "look_sleepy"), Showtime("Top hat", "look_showtime"),
}

const val BOWL_SIZE = 8
const val GRAMS_PER_DOLLAR = 50
const val MAX_GUESS = 40

fun weight(foods: List<Food>) = foods.sumOf { it.grams }
fun foodPrice(foods: List<Food>) = weight(foods) / GRAMS_PER_DOLLAR
fun price(foods: List<Food>, soup: Soup) = foodPrice(foods) + soup.price

/** Right on = 3 stars (and the soup is free), up to $2 away = 2 stars, anything else = 1 star for trying. */
fun starsFor(guess: Int, real: Int) = when (abs(guess - real)) { 0 -> 3; 1, 2 -> 2; else -> 1 }

fun money(n: Int) = "\$$n"
