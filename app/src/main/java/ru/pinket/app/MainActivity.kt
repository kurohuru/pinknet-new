package ru.pinket.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore("pinket_settings")
private val ITEMS_KEY = stringPreferencesKey("items_json")
private val DARK_KEY = booleanPreferencesKey("dark_theme")
private val BUDGET_KEY = intPreferencesKey("budget")

private val categories = listOf("Молочные продукты", "Мясо и птица", "Овощи", "Фрукты", "Бакалея", "Напитки", "Сладости", "Бытовая химия", "Другое")

data class Grocery(
    val id: Long,
    val name: String,
    val category: String,
    val qty: Int = 1,
    val done: Boolean = false,
    val magnet: Int? = null,
    val perek: Int? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PinketApp(this) }
    }
}

@Composable
fun PinketApp(context: Context) {
    val scope = rememberCoroutineScope()
    var dark by remember { mutableStateOf(false) }
    var budget by remember { mutableIntStateOf(5000) }
    var items by remember { mutableStateOf(listOf<Grocery>()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        dark = prefs[DARK_KEY] ?: false
        budget = prefs[BUDGET_KEY] ?: 5000
        val raw = prefs[ITEMS_KEY]
        items = if (raw.isNullOrBlank()) emptyList() else runCatching { decodeItems(raw) }.getOrDefault(emptyList())
        loaded = true
    }
    LaunchedEffect(items, dark, budget, loaded) {
        if (loaded) context.dataStore.edit { prefs ->
            prefs[ITEMS_KEY] = encodeItems(items)
            prefs[DARK_KEY] = dark
            prefs[BUDGET_KEY] = budget
        }
    }

    val bg = if (dark) Color(0xFF111014) else Color(0xFFFFF5F8)
    val surface = if (dark) Color(0xFF211D23) else Color.White
    val ink = if (dark) Color(0xFFFFF1F6) else Color(0xFF21151B)
    val muted = if (dark) Color(0xFFBBAAB2) else Color(0xFF8C7881)
    val pink = if (dark) Color(0xFFFF78AD) else Color(0xFFDF6F9D)

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = pink, background = bg, surface = surface) else lightColorScheme(primary = pink, background = bg, surface = surface)) {
        var tab by remember { mutableIntStateOf(0) }
        var showAdd by remember { mutableStateOf(false) }
        var search by remember { mutableStateOf("") }

        Scaffold(
            containerColor = bg,
            bottomBar = {
                NavigationBar(containerColor = surface) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Checklist, null) }, label = { Text("Покупки") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.CompareArrows, null) }, label = { Text("Цены") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Настройки") })
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PINKET", fontSize = 28.sp, fontWeight = FontWeight.Black, color = ink, letterSpacing = 2.sp)
                        Text("покупки с умом ♡", fontSize = 13.sp, color = muted)
                    }
                    Box(Modifier.size(42.dp).background(if (dark) Color(0xFF382632) else Color(0xFFF9E2EC), CircleShape), contentAlignment = Alignment.Center) {
                        Text("♡", fontSize = 25.sp, color = pink)
                    }
                }
                Spacer(Modifier.height(18.dp))

                when (tab) {
                    0 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Мой список", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = ink, modifier = Modifier.weight(1f))
                            TextButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null); Text("Добавить") }
                        }
                        val active = items.filter { !it.done }
                        val estimate = active.sumOf { (bestPrice(it) ?: 0) * it.qty }
                        Card(colors = CardDefaults.cardColors(containerColor = if (dark) Color(0xFF392431) else Color(0xFFF9E3EC)), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Оценка корзины", color = muted, fontSize = 12.sp)
                                    Text("$estimate ₽", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = ink)
                                    Text("По минимальным введённым ценам", fontSize = 10.sp, color = muted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Бюджет", fontSize = 11.sp, color = muted)
                                    Text("$budget ₽", fontWeight = FontWeight.SemiBold, color = ink)
                                    Text(if (estimate <= budget) "В пределах бюджета" else "Выше бюджета", fontSize = 10.sp, color = if (estimate <= budget) pink else Color(0xFFD05A62))
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Найти продукт") }, leadingIcon = { Icon(Icons.Default.Search, null) })
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ТОВАРЫ · ${active.size} осталось", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = muted, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { items = items.filterNot { it.done } }) { Icon(Icons.Default.DeleteSweep, null); Text("Очистить купленное") }
                        }
                        val filtered = items.filter { it.name.contains(search, ignoreCase = true) || it.category.contains(search, ignoreCase = true) }
                        if (filtered.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("♡", fontSize = 48.sp, color = pink)
                                    Text(if (search.isBlank()) "Список пока пуст" else "Ничего не найдено", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = ink)
                                    Text(if (search.isBlank()) "Нажми «Добавить», чтобы начать" else "Попробуй изменить запрос", fontSize = 12.sp, color = muted)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                items(filtered, key = { it.id }) { item ->
                                    GroceryCard(item, surface, ink, muted, pink,
                                        onDone = { checked -> items = items.map { if (it.id == item.id) it.copy(done = checked) else it } },
                                        onDelete = { items = items.filterNot { it.id == item.id } },
                                        onQty = { delta -> items = items.map { if (it.id == item.id) it.copy(qty = (it.qty + delta).coerceAtLeast(1)) else it } }
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        Text("Сравнение цен", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = ink)
                        Text("Новосибирск · Магнит / Пятёрочка", fontSize = 12.sp, color = muted)
                        Spacer(Modifier.height(8.dp))
                        Text("Введи цены при добавлении товара. Здесь показано, где дешевле.", fontSize = 12.sp, color = muted)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            items(items, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(17.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, color = ink)
                                        Text("${item.qty} шт. · ${item.category}", color = muted, fontSize = 11.sp)
                                        Spacer(Modifier.height(9.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            PriceColumn("Магнит", item.magnet, muted, ink)
                                            PriceColumn("Пятёрочка", item.perek, muted, ink)
                                        }
                                        val m = item.magnet
                                        val p = item.perek
                                        val comparison = when {
                                            m == null && p == null -> "Цены пока не указаны"
                                            m == null -> "Есть цена только для Пятёрочки"
                                            p == null -> "Есть цена только для Магнита"
                                            m < p -> "Выгоднее Магнит · разница ${p - m} ₽"
                                            p < m -> "Выгоднее Пятёрочка · разница ${m - p} ₽"
                                            else -> "Одинаковая цена"
                                        }
                                        Text(comparison, fontSize = 11.sp, color = pink, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        Text("Цены вводятся вручную и не являются данными магазинов в реальном времени.", fontSize = 10.sp, color = muted, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    else -> {
                        Text("Настройки", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = ink)
                        Spacer(Modifier.height(14.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Оформление", fontWeight = FontWeight.Bold, color = ink)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Розовая тема", Modifier.weight(1f), color = ink)
                                    Switch(checked = dark, onCheckedChange = { dark = it })
                                    Text("Тёмная", color = ink)
                                }
                                HorizontalDivider(color = muted.copy(alpha = .2f))
                                Spacer(Modifier.height(12.dp))
                                Text("Мой бюджет на покупки", fontWeight = FontWeight.Bold, color = ink)
                                var budgetText by remember(budget) { mutableStateOf(budget.toString()) }
                                OutlinedTextField(value = budgetText, onValueChange = { value -> budgetText = value.filter(Char::isDigit).take(7); budgetText.toIntOrNull()?.let { budget = it } }, label = { Text("Бюджет в рублях") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("О приложении", fontWeight = FontWeight.Bold, color = ink)
                        Text("PINKET · версия 1.1 · Новосибирск", color = muted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Списки и настройки сохраняются на устройстве. Цены в этой версии вводятся вручную. Автоматическое получение цен требует отдельного разрешённого источника данных.", color = muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        if (showAdd) AddGroceryDialog(
            surface = surface, ink = ink,
            onDismiss = { showAdd = false },
            onAdd = { name, category, magnet, perek ->
                items = items + Grocery(System.currentTimeMillis(), name, category, 1, false, magnet, perek)
                showAdd = false
            }
        )
    }
}

@Composable
private fun GroceryCard(item: Grocery, surface: Color, ink: Color, muted: Color, pink: Color, onDone: (Boolean) -> Unit, onDelete: () -> Unit, onQty: (Int) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.done, onCheckedChange = onDone, colors = CheckboxDefaults.colors(checkedColor = pink))
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.SemiBold, color = if (item.done) muted else ink)
                    Text(item.category, color = muted, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(bestPrice(item)?.let { "$it ₽" } ?: "Нет цены", fontWeight = FontWeight.Bold, color = pink)
                    Text(bestStore(item), fontSize = 10.sp, color = muted)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Close, null, tint = muted) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                Text("Количество", color = muted, fontSize = 11.sp)
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = { onQty(-1) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("−", fontSize = 18.sp) }
                Text(item.qty.toString(), color = ink, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onQty(1) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("+", fontSize = 18.sp) }
            }
        }
    }
}

@Composable
private fun PriceColumn(store: String, price: Int?, muted: Color, ink: Color) {
    Column {
        Text(store, fontSize = 11.sp, color = muted)
        Text(price?.let { "$it ₽" } ?: "Нет данных", fontWeight = FontWeight.Bold, color = ink)
    }
}

@Composable
private fun AddGroceryDialog(surface: Color, ink: Color, onDismiss: () -> Unit, onAdd: (String, String, Int?, Int?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.last()) }
    var magnet by remember { mutableStateOf("") }
    var perek by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surface,
        title = { Text("Новый продукт", color = ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название продукта") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(category, color = ink) }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { category = c; categoryExpanded = false }) }
                    }
                }
                OutlinedTextField(value = magnet, onValueChange = { magnet = it.filter(Char::isDigit).take(7) }, label = { Text("Магнит, ₽ (необязательно)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = perek, onValueChange = { perek = it.filter(Char::isDigit).take(7) }, label = { Text("Пятёрочка, ₽ (необязательно)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onAdd(name.trim(), category, magnet.toIntOrNull(), perek.toIntOrNull()) }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun bestPrice(item: Grocery): Int? = listOfNotNull(item.magnet, item.perek).minOrNull()
private fun bestStore(item: Grocery): String {
    val m = item.magnet
    val p = item.perek
    return when {
        m == null && p == null -> "цена не указана"
        p == null || (m != null && m <= p) -> "Магнит"
        else -> "Пятёрочка"
    }
}

private fun encodeItems(items: List<Grocery>): String {
    val array = JSONArray()
    items.forEach { g ->
        val obj = JSONObject().put("id", g.id).put("name", g.name).put("category", g.category).put("qty", g.qty).put("done", g.done)
        if (g.magnet != null) obj.put("magnet", g.magnet) else obj.put("magnet", JSONObject.NULL)
        if (g.perek != null) obj.put("perek", g.perek) else obj.put("perek", JSONObject.NULL)
        array.put(obj)
    }
    return array.toString()
}

private fun decodeItems(raw: String): List<Grocery> {
    val array = JSONArray(raw)
    return (0 until array.length()).map { index ->
        val obj = array.getJSONObject(index)
        Grocery(
            id = obj.getLong("id"),
            name = obj.getString("name"),
            category = obj.optString("category", "Другое"),
            qty = obj.optInt("qty", 1).coerceAtLeast(1),
            done = obj.optBoolean("done", false),
            magnet = if (obj.isNull("magnet")) null else obj.optInt("magnet"),
            perek = if (obj.isNull("perek")) null else obj.optInt("perek")
        )
    }
}
