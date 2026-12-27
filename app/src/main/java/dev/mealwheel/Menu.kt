package dev.mealwheel

import android.content.Context
import androidx.compose.runtime.*
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

val categories = listOf("中餐", "西餐", "日韩", "小吃", "轻食", "饮品甜点")
val meals = listOf("早餐", "午餐", "晚餐", "夜宵")
val spices = listOf("不辣", "微辣", "中辣", "重辣")

data class Dish(
    val id: String, val name: String, val category: String,
    val low: Int, val high: Int, val heat: Int, val kcal: Int,
    val times: String, val intro: String
) {
    fun encode() = listOf(id, name, category, low, high, heat, kcal, times, intro).joinToString("|")
    val details get() = "¥$low–$high  ·  ${spices[heat]}  ·  约 $kcal 千卡"

    companion object {
        fun decode(line: String): Dish {
            val f = line.split('|')
            return Dish(f[0], f[1], f[2], f[3].toInt(), f[4].toInt(), f[5].toInt(),
                f[6].toInt(), f[7], f[8])
        }
    }
}

data class Record(val date: LocalDateTime, val dish: Dish)

data class Filters(
    val time: String = "", val category: String = "", val budget: String = "",
    val heat: Int = 3, val recent: Boolean = false, val starsOnly: Boolean = false
)

class Menu(context: Context) {
    private val prefs = context.getSharedPreferences("menu", Context.MODE_PRIVATE)
    private val builtIn = context.assets.open("menu.txt").bufferedReader().useLines { lines ->
        lines.map { Dish.decode("base:" + it.substringBefore('|') + "|" + it) }.toList()
    }
    private fun rows(key: String) = prefs.getString(key, "").orEmpty().lineSequence()
        .filter { it.isNotBlank() }

    var custom by mutableStateOf(rows("custom").map(Dish::decode).toList())
        private set
    val all get() = custom + builtIn
    var stars by mutableStateOf(prefs.getStringSet("stars", emptySet()).orEmpty().toSet())
        private set
    var history by mutableStateOf(rows("history").map {
        Record(LocalDateTime.parse(it.substringBefore('|')), Dish.decode(it.substringAfter('|')))
    }.toList())
        private set
    var filters by mutableStateOf(Filters(recent = prefs.getBoolean("recent", false)))
        private set

    fun applyFilters(value: Filters) {
        filters = value
        prefs.edit().putBoolean("recent", value.recent).apply()
    }

    fun daily(date: LocalDate) = builtIn.random(Random(date.toEpochDay()))

    fun eligible(today: LocalDate): List<Dish> {
        val recent = if (filters.recent) history.filter {
            it.date.toLocalDate() >= today.minusDays(2)
        }.map { it.dish.id }.toSet() else emptySet()
        return all.filter {
            filters.time in it.times && (filters.category.isEmpty() || filters.category == it.category)
                && it.high <= (filters.budget.toIntOrNull() ?: Int.MAX_VALUE)
                && it.heat <= filters.heat && it.id !in recent
                && (!filters.starsOnly || it.id in stars)
        }
    }

    fun toggle(dish: Dish) {
        stars = if (dish.id in stars) stars - dish.id else stars + dish.id
        prefs.edit().putStringSet("stars", stars).apply()
    }

    fun confirm(dish: Dish) {
        history = listOf(Record(LocalDateTime.now(), dish)) + history
        prefs.edit().putString("history", history.joinToString("\n") {
            "${it.date}|${it.dish.encode()}"
        }).apply()
    }

    fun update(dish: Dish, delete: Boolean = false) {
        custom = custom.filterNot { it.id == dish.id }
        if (!delete) custom = listOf(dish) + custom
        else stars = stars - dish.id
        prefs.edit().putString("custom", custom.joinToString("\n") { it.encode() })
            .putStringSet("stars", stars).apply()
    }
}
