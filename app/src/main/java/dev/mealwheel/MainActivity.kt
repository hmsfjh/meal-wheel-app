package dev.mealwheel

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val menu = Menu(this)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xFFFFAF91), onPrimary = Color(0xFF581A08),
                background = Color(0xFF201916), surface = Color(0xFF302521),
                secondaryContainer = Color(0xFF693524), onSecondaryContainer = Color(0xFFFFDACE)
            ) else lightColorScheme(
                primary = Color(0xFFBC391A), background = Color(0xFFFFF7EC),
                surface = Color.White, onSurface = Color(0xFF40251C),
                onBackground = Color(0xFF40251C), secondaryContainer = Color(0xFFFFE0CE),
                onSecondaryContainer = Color(0xFFA83517)
            )
            MaterialTheme(colorScheme = colors) { App(menu) }
        }
    }
}

@Composable
private fun App(menu: Menu) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var filtering by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Dish?>(null) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            if (!busy) date = LocalDate.now()
        }
    }
    val context = LocalContext.current
    val confirm: (Dish) -> Unit = {
        menu.confirm(it)
        Toast.makeText(context, "已记录 · ${it.name}", Toast.LENGTH_SHORT).show()
    }
    val labels = listOf("转盘", "菜单", "收藏", "足迹")
    val icons = listOf(Icons.Default.PlayArrow, Icons.AutoMirrored.Filled.List, Icons.Default.Star, Icons.Default.DateRange)
    Scaffold(bottomBar = {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            labels.forEachIndexed { index, name ->
                NavigationBarItem(selected = page == index, enabled = !busy,
                    onClick = { page = index }, icon = { Icon(icons[index], null) },
                    label = { Text(name) })
            }
        }
    }) { insets ->
        val content = Modifier.padding(insets).fillMaxSize().padding(horizontal = 20.dp)
        if (page == 0) {
            Column(content.verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Wheel(menu, date, busy, { busy = it }, { filtering = true }, confirm)
            }
        } else key(page) {
            LazyColumn(content, contentPadding = PaddingValues(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(listOf("", "全部菜品", "我的收藏", "用餐足迹")[page],
                            Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                        if (page == 1) Button(onClick = {
                            editing = Dish("", "", categories.first(), 0, 0, 0, 0, "午餐晚餐", "")
                        }) { Text("＋ 添加菜品") }
                        if (page == 2 && menu.stars.isNotEmpty()) Button(onClick = {
                            menu.applyFilters(Filters(starsOnly = true, recent = menu.filters.recent))
                            page = 0
                        }) { Text("仅转收藏") }
                    }
                }
                if (page == 3) {
                    item { Statistics(menu) }
                    items(menu.history) { record ->
                        Panel {
                            Text(record.date.format(DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm")),
                                style = MaterialTheme.typography.bodySmall)
                            Text("${record.dish.name} · ${record.dish.category}", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val dishes = menu.all.filter { page == 1 || it.id in menu.stars }
                    if (dishes.isEmpty()) item { Text("点菜单里的星标，把喜欢的菜放到这里。") }
                    items(dishes, key = { it.id }) { dish ->
                        DishCard(menu, dish, confirm, if (dish in menu.custom) {
                            { editing = dish }
                        } else null)
                    }
                }
            }
        }
    }
    if (filtering) FilterDialog(menu) { filtering = false }
    editing?.let { Editor(menu, it) { editing = null } }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun PopupCard(close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close) {
        Surface(shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@Composable
fun DishInfo(menu: Menu, dish: Dish) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(dish.category + " · " + meals.filter { it in dish.times }.joinToString(" / "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Text(dish.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        val starred = dish.id in menu.stars
        IconButton(onClick = { menu.toggle(dish) }) {
            Icon(Icons.Default.Star, if (starred) "取消收藏" else "收藏",
                tint = if (starred) Color(0xFFFFA000) else MaterialTheme.colorScheme.onSurface.copy(.32f))
        }
    }
    Text(dish.intro)
    Text(dish.details, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun DishCard(menu: Menu, dish: Dish, confirm: (Dish) -> Unit, edit: (() -> Unit)? = null) {
    Panel {
        DishInfo(menu, dish)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (edit != null) TextButton(onClick = edit) { Text("编辑") }
            FilledTonalButton(onClick = { confirm(dish) }) { Text("就它了") }
        }
    }
}

@Composable
private fun Statistics(menu: Menu) {
    Panel {
        Toggle("避开近三天吃过的菜", menu.filters.recent) {
            menu.applyFilters(menu.filters.copy(recent = it))
        }
        val records = menu.history
        if (records.isEmpty()) Text("点击「就它了」记录第一餐。")
        else {
            val top = records.groupingBy { it.dish.id }.eachCount().maxBy { it.value }
            val name = records.first { it.dish.id == top.key }.dish.name
            Text("共 ${records.size} 餐 · 最常吃 $name（${top.value} 次）", fontWeight = FontWeight.Bold)
            records.groupingBy { it.dish.category }.eachCount().forEach { (category, count) ->
                Text("$category · $count 餐")
                LinearProgressIndicator(progress = { count.toFloat() / records.size },
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
