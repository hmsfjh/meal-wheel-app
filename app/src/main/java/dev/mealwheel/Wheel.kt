package dev.mealwheel

import android.graphics.Paint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

private val slices = listOf(0xFFFFBA65, 0xFFFFE7BB, 0xFFA6DAC4, 0xFFFFAB93,
    0xFFFFDA78, 0xFFFFE7BB, 0xFFA6DAC4, 0xFFFFAB93).map { Color(it) }
private val rim = Color(0xFFB73622)

@Composable
private fun Dial(dishes: List<Dish>, rotation: Animatable<Float, AnimationVector1D>,
                 enabled: Boolean, spin: () -> Unit) {
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF562C20.toInt()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    Box(Modifier.widthIn(max = 358.dp).fillMaxWidth().aspectRatio(1f),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * .448f
            val step = 360f / dishes.size
            drawCircle(rim, radius * 1.09f, center + Offset(0f, radius * .025f))
            drawCircle(Color(0xFFF66239), radius * 1.085f)
            rotate(rotation.value) {
                repeat(32) {
                    rotate(it * 11.25f) {
                        drawCircle(Color(0xFFFFEDAB), radius * .016f, center - Offset(0f, radius * 1.04f))
                    }
                }
                dishes.forEachIndexed { index, dish ->
                    rotate(index * step) {
                        drawArc(slices[index], -90f - step / 2, step, true,
                            center - Offset(radius, radius), Size(radius * 2, radius * 2))
                        val label = dish.name.take(6)
                        paint.textSize = radius * minOf(.125f, .68f / label.length)
                        drawContext.canvas.nativeCanvas.drawText(label, center.x,
                            center.y - radius * .683f, paint)
                        drawCircle(Color.White.copy(alpha = .85f), radius * .024f,
                            center - Offset(0f, radius * .87f))
                    }
                }
            }
            val pin = Path().apply {
                moveTo(center.x - radius * .105f, 0f)
                lineTo(center.x + radius * .105f, 0f)
                lineTo(center.x, radius * .235f)
                close()
            }
            drawPath(pin, rim)
        }
        Surface(onClick = spin, enabled = enabled, shape = CircleShape,
            color = Color(0xFFFFFAEF), shadowElevation = 6.dp,
            modifier = Modifier.fillMaxSize(.27f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Icon(painterResource(R.drawable.bowl), null, tint = Color.Unspecified,
                    modifier = Modifier.size(30.dp))
                Text("开转", color = rim, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun Wheel(menu: Menu, date: LocalDate, busy: Boolean, setBusy: (Boolean) -> Unit,
          filter: () -> Unit, confirm: (Dish) -> Unit) {
    var excluded by remember(menu.filters) { mutableStateOf(emptySet<String>()) }
    val pool = menu.eligible(date).filterNot { it.id in excluded }
    val preview = remember(pool) { pool.shuffled().take(8) }
    var round by remember { mutableStateOf<Pair<List<Dish>, List<Dish>>?>(null) }
    val displayed = round?.takeIf { it.first == pool }?.second ?: preview
    var winner by remember { mutableStateOf<Dish?>(null) }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun spin(choices: List<Dish>) {
        if (busy || choices.isEmpty()) return
        winner = null
        setBusy(true)
        val sample = choices.shuffled().take(8)
        round = choices to sample
        val index = sample.indices.random()
        scope.launch {
            rotation.snapTo(0f)
            rotation.animateTo(1800f - index * 360f / sample.size,
                tween(3450, easing = CubicBezierEasing(.18f, .6f, .19f, 1f)))
            winner = sample[index]
            setBusy(false)
        }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("今天吃什么？", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = filter, enabled = !busy) { Text("筛选 · ${pool.size}") }
    }
    val f = menu.filters
    val summary = listOfNotNull(f.time.ifEmpty { null }, f.category.ifEmpty { null },
        f.budget.takeIf { it.isNotEmpty() }?.let { "¥$it 以内" },
        if (f.heat < 3) "最高${spices[f.heat]}" else null,
        if (f.recent) "避开近三天" else null, if (f.starsOnly) "仅收藏" else null)
    if (summary.isNotEmpty()) Text(summary.joinToString(" · "))
    if (pool.isEmpty()) {
        Text("没有符合条件的菜品，试试放宽筛选。")
        Button(onClick = { menu.applyFilters(Filters()); excluded = emptySet() }) { Text("重置全部") }
    } else {
        Dial(displayed, rotation, !busy) { spin(pool) }
        Button(onClick = { spin(pool) }, enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text(if (busy) "正在挑选…" else "转一转", fontSize = 18.sp)
        }
        if (pool.size > 8) Text("每轮从 ${pool.size} 道菜中随机抽取 8 道上盘",
            style = MaterialTheme.typography.bodySmall)
    }
    if (excluded.isNotEmpty()) TextButton(enabled = !busy, onClick = { excluded = emptySet() }) {
        Text("恢复已排除的 ${excluded.size} 道菜")
    }
    if (!busy) {
        Text("每日推荐", Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium)
        DishCard(menu, menu.daily(date), confirm)
    }
    winner?.let { dish ->
        PopupCard({ winner = null }) {
            Confetti()
            Text("今天就吃它！", color = MaterialTheme.colorScheme.primary)
            DishInfo(menu, dish)
            Button(onClick = { winner = null; confirm(dish) }, Modifier.fillMaxWidth()) { Text("就它了") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { spin(pool) }, enabled = pool.isNotEmpty()) { Text("再转一次") }
                val other = pool.filterNot { it.id == dish.id }
                TextButton(enabled = other.isNotEmpty(), onClick = {
                    excluded = excluded + dish.id
                    spin(other)
                }) { Text("换一个") }
            }
        }
    }
}

@Composable
private fun Confetti() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(950)) }
    Canvas(Modifier.fillMaxWidth().height(46.dp)) {
        val random = Random(100)
        repeat(36) {
            val x = random.nextFloat()
            val y = random.nextFloat()
            val p = progress.value
            drawCircle(slices[it % 8], 3.dp.toPx(),
                Offset(size.width * (.5f + (x - .5f) * p), size.height * (1 - p + p * y)))
        }
    }
}
