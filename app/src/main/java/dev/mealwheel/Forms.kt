package dev.mealwheel

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable
fun Toggle(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = change)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(label: String, options: List<String>, selected: String, change: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach {
            FilterChip(selected = if (it.isEmpty()) selected.isEmpty() else it in selected,
                onClick = { change(it) }, label = { Text(it.ifEmpty { "不限" }) })
        }
    }
}

@Composable
private fun NumberInput(label: String, value: String, modifier: Modifier = Modifier, change: (String) -> Unit) {
    OutlinedTextField(value, onValueChange = { input ->
        if (input.length <= 5 && input.all { it in '0'..'9' }) change(input)
    }, label = { Text(label) }, modifier = modifier, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
fun FilterDialog(menu: Menu, close: () -> Unit) {
    var f by remember { mutableStateOf(menu.filters) }
    PopupCard(close) {
        Text("筛选菜品", style = MaterialTheme.typography.titleLarge)
        Choices("用餐时间", listOf("") + meals, f.time) { f = f.copy(time = it) }
        Choices("菜系", listOf("") + categories, f.category) { f = f.copy(category = it) }
        NumberInput("最高预算（元，留空不限）", f.budget) { f = f.copy(budget = it) }
        Choices("能接受的最高辣度", spices, spices[f.heat]) { f = f.copy(heat = spices.indexOf(it)) }
        Toggle("避开近三天吃过的菜", f.recent) { f = f.copy(recent = it) }
        Toggle("仅从收藏中抽取", f.starsOnly) { f = f.copy(starsOnly = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { f = Filters() }) { Text("重置") }
            Button(onClick = { menu.applyFilters(f); close() }, Modifier.weight(1f)) { Text("应用筛选") }
        }
    }
}

private fun String.clean(limit: Int) = replace('|', '｜').replace('\n', ' ').replace('\r', ' ').take(limit)

@Composable
fun Editor(menu: Menu, original: Dish, close: () -> Unit) {
    val adding = original.id.isBlank()
    var draft by remember { mutableStateOf(original) }
    var low by remember { mutableStateOf(if (adding) "" else original.low.toString()) }
    var high by remember { mutableStateOf(if (adding) "" else original.high.toString()) }
    var energy by remember { mutableStateOf(if (adding) "" else original.kcal.toString()) }
    var deleting by remember { mutableStateOf(false) }
    PopupCard(close) {
        Text(if (adding) "添加菜品" else "编辑菜品", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(draft.name, { draft = draft.copy(name = it.clean(16)) },
            label = { Text("菜名") }, singleLine = true)
        OutlinedTextField(draft.intro, { draft = draft.copy(intro = it.clean(150)) },
            label = { Text("简介") }, minLines = 2)
        Choices("菜系", categories, draft.category) { draft = draft.copy(category = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInput("最低价 ¥", low, Modifier.weight(1f)) { low = it }
            NumberInput("最高价 ¥", high, Modifier.weight(1f)) { high = it }
        }
        NumberInput("热量（千卡）", energy) { energy = it }
        Choices("辣度", spices, spices[draft.heat]) { draft = draft.copy(heat = spices.indexOf(it)) }
        Choices("适合时段（多选）", meals, draft.times) { time ->
            draft = draft.copy(times = if (time in draft.times) draft.times.replace(time, "") else draft.times + time)
        }
        val error = when {
            draft.name.isBlank() || draft.intro.isBlank() -> "请填写菜名和简介"
            menu.all.any { it.name == draft.name.trim() && it.id != draft.id } -> "菜名已存在"
            low.isEmpty() || high.isEmpty() || low.toInt() > high.toInt() -> "请填写有效价格区间"
            (energy.toIntOrNull() ?: 0) < 1 -> "请填写热量"
            draft.times.isEmpty() -> "请选择用餐时段"
            else -> null
        }
        if (error != null) Text(error, style = MaterialTheme.typography.bodySmall)
        Button(enabled = error == null, modifier = Modifier.fillMaxWidth(), onClick = {
            menu.update(draft.copy(id = draft.id.ifEmpty { UUID.randomUUID().toString() },
                name = draft.name.trim(), intro = draft.intro.trim(),
                low = low.toInt(), high = high.toInt(), kcal = energy.toInt()))
            close()
        }) { Text("保存") }
        if (!adding) TextButton(onClick = { deleting = true }) { Text("删除菜品") }
    }
    if (deleting) AlertDialog(onDismissRequest = { deleting = false },
        title = { Text("删除「${original.name}」？") },
        text = { Text("已有的用餐记录会保留。") },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } },
        confirmButton = { TextButton(onClick = { menu.update(original, delete = true); close() }) { Text("删除") } })
}
