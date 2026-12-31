package com.filmex.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.filmex.app.R
import com.filmex.app.data.model.*
import com.filmex.app.screens.regions
import com.filmex.app.utils.DeviceUtils
import com.filmex.app.utils.LanguageUtils.digits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val remoteOrders = mapOf(
    FilterType.DEFAULT to "پیش‌فرض", FilterType.BY_YEAR to "جدیدترین سال انتشار",
    FilterType.BY_IMDB to "بیشترین امتیاز IMDb"
)
private val localOrders = mapOf(
    Order.OLDEST to "قدیمی‌ترین سال انتشار", Order.LOWEST to "کمترین امتیاز IMDb",
    Order.PERSIAN to "نام فارسی، الف تا ی", Order.PERSIAN_DESC to "نام فارسی، ی تا الف",
    Order.ENGLISH to "نام انگلیسی، A تا Z", Order.ENGLISH_DESC to "نام انگلیسی، Z تا A",
    Order.SHORT to "کوتاه‌ترین زمان", Order.LONG to "طولانی‌ترین زمان"
)
private fun Country.localName() = regions[title.trim().lowercase()] ?: title
private fun range(low: Int, high: Int) = digits(when {
    high == 0 -> "از $low"
    low == 0 -> "تا $high"
    low == high -> low.toString()
    else -> "$low تا $high"
})
private fun ArchiveQuery.tags(genres: List<Genre>, countries: List<Country>): List<Pair<String, ArchiveQuery>> {
    val f = filters
    return buildList {
        if (genreId > 0) add((genres.find { it.id == genreId }?.title ?: "ژانر") to copy(genreId = 0))
        if (countryId > 0) add((countries.find { it.id == countryId }?.localName() ?: "کشور") to
            copy(filters = f.copy(countryId = 0)))
        if (server != FilterType.DEFAULT || f.order != Order.ORIGINAL)
            add((localOrders[f.order] ?: remoteOrders.getValue(server)) to
                copy(server = FilterType.DEFAULT, filters = f.copy(order = Order.ORIGINAL)))
        if (f.firstYear + f.lastYear > 0) add("سال " + range(f.firstYear, f.lastYear) to
            copy(filters = f.copy(firstYear = 0, lastYear = 0)))
        if (f.minScore > 0 || f.maxScore < 10) add(digits("IMDb ${f.minScore} تا ${f.maxScore}") to
            copy(filters = f.copy(minScore = 0f, maxScore = 10f)))
        if (f.minMinutes + f.maxMinutes > 0) add(range(f.minMinutes, f.maxMinutes) + " دقیقه" to
            copy(filters = f.copy(minMinutes = 0, maxMinutes = 0)))
        if (f.audio.isNotBlank()) add(f.audio to copy(filters = f.copy(audio = "")))
        if (f.height > 0) add("${f.height}p" to copy(filters = f.copy(height = 0)))
    }
}

@Composable
internal fun archiveResults(input: List<Movie>, filters: Refinement): List<Movie> {
    if (filters == Refinement() || input.isEmpty()) return input
    return key(filters) {
        produceState(emptyList<Movie>(), input, filters) {
            value = withContext(Dispatchers.Default) { filters.filter(input) }
        }.value
    }
}

@Composable
internal fun ArchiveEmpty(more: Boolean, busy: Boolean, next: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = com.filmex.app.navigation.LocalFooter.current)
        .verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (busy) FilmexLoading() else {
            Text(stringResource(R.string.no_match))
            if (more) OutlinedButton(onClick = next) { Text(stringResource(R.string.next_page)) }
        }
    }
}

@Composable
fun GenreFilterSection(
    title: Int, search: () -> Unit, input: List<Movie>, filteredCount: Int, genres: List<Genre>,
    countries: List<Country>, query: ArchiveQuery, update: (ArchiveQuery) -> Unit
) {
    var panel by rememberSaveable { mutableIntStateOf(0) }
    val tags = remember(query, genres, countries) { query.tags(genres, countries) }
    val category = genres.firstOrNull { it.id == query.genreId }?.title ?: "همه ژانرها"
    val order = localOrders[query.filters.order] ?: remoteOrders.getValue(query.server)
    val compact = LocalConfiguration.current.screenHeightDp < 480
    val narrow = LocalConfiguration.current.screenWidthDp < 360 ||
        androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
    Column(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = { panel = 3 }) {
                Icon(Icons.Default.Tune, null, Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (tags.isEmpty()) "فیلترها" else digits("فیلترها (${tags.size})"))
            }
            IconButton(search) { Icon(Icons.Default.Search, stringResource(R.string.search)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(category, order).forEachIndexed { i, label ->
                val selected = if (i == 0) query.genreId > 0
                    else query.server != FilterType.DEFAULT || query.filters.order != Order.ORIGINAL
                val accent = MaterialTheme.colorScheme.primary
                Surface(onClick = { panel = i + 1 }, modifier = Modifier.weight(1f)
                    .testTag(if (i == 0) "archive-genre" else "archive-sort"),
                    shape = Cinema.corner, border = BorderStroke(1.dp, if (selected) accent.copy(.64f)
                        else MaterialTheme.colorScheme.onSurface.copy(.12f)),
                    color = if (selected) accent.copy(.1f) else MaterialTheme.colorScheme.onSurface.copy(.06f)) {
                    Row(Modifier.height(if (compact) 48.dp else 52.dp).padding(horizontal = if (narrow) 7.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (i == 0) Icons.Default.Category else Icons.Default.Sort, null,
                            Modifier.size(19.dp), tint = accent)
                        Text(label, Modifier.weight(1f).padding(horizontal = 6.dp), maxLines = 1,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                        if (!narrow) Icon(Icons.Default.ExpandMore, null, Modifier.size(16.dp))
                    }
                }
            }
        }
        if (tags.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            item {
                Text(digits("$filteredCount از ${input.size} بارگذاری‌شده"),
                    style = MaterialTheme.typography.labelMedium)
            }
            items(tags) { (text, cleared) ->
                InputChip(selected = true, onClick = { update(cleared) }, label = { Text(text) },
                    trailingIcon = { Icon(Icons.Default.Close, "حذف $text", Modifier.size(15.dp)) })
            }
        }
    }
    if (panel == 0) return
    val close = { panel = 0 }
    val commit: (ArchiveQuery) -> Unit = { update(it); close() }
    val heading = listOf("", "انتخاب ژانر", "مرتب‌سازی", "فیلتر پیشرفته")[panel]
    val options = remember(input) { ArchiveOptions(input) }
    val body: @Composable ColumnScope.() -> Unit = {
        when (panel) {
            1 -> {
                var text by rememberSaveable { mutableStateOf("") }
                if (!compact) OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("جست‌وجوی ژانر") }, shape = Cinema.corner)
                LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    item { Choice("همه ژانرها", query.genreId == 0) { commit(query.copy(genreId = 0)) } }
                    items(genres.filter { it.title.contains(text.trim(), true) }, key = { it.id }) { genre ->
                        Choice(genre.title, genre.id == query.genreId) { commit(query.copy(genreId = genre.id)) }
                    }
                }
            }
            2 -> LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                item { Subtitle("در کل آرشیو") }
                remoteOrders.forEach { (key, label) ->
                    item { Choice(label, query.filters.order == Order.ORIGINAL && key == query.server) {
                        commit(query.copy(server = key, filters = query.filters.copy(order = Order.ORIGINAL)))
                    } }
                }
                if (options.orders.isNotEmpty()) item { Subtitle("فقط در نتایج بارگذاری‌شده") }
                options.orders.forEach { (key, label) ->
                    item { Choice(label, key == query.filters.order) {
                        commit(query.copy(server = FilterType.DEFAULT, filters = query.filters.copy(order = key)))
                    } }
                }
            }
            else -> Advanced(query, options, genres, countries, commit)
        }
    }
    val config = LocalConfiguration.current
    if (config.smallestScreenWidthDp >= 600 || DeviceUtils.isTv(LocalContext.current) || compact) {
        Dialog(onDismissRequest = close) {
            Surface(shape = Cinema.corner) {
                Column(Modifier.fillMaxWidth().heightIn(max = config.screenHeightDp.dp * .88f).padding(14.dp)) {
                    FilmexSectionHeader(heading)
                    body()
                }
            }
        }
    } else FilmexBottomSheet(heading, close, body)
}

private class ArchiveOptions(input: List<Movie>) {
    val audio = input.flatMap { it.audioLabels() }.distinct()
    val heights = input.flatMap { it.heights() }.distinct().sorted()
    val duration = input.any { it.runtimeMinutes() != null }
    val score = input.any { it.imdb in 0.01..10.0 }
    val year = input.any { it.year > 0 }
    val orders = localOrders.filterKeys { order ->
        when (order) {
            Order.PERSIAN, Order.PERSIAN_DESC -> input.any { it.sortName(true) != null }
            Order.ENGLISH, Order.ENGLISH_DESC -> input.any { it.sortName(false) != null }
            Order.SHORT, Order.LONG -> duration
            Order.LOWEST -> score
            else -> year
        }
    }
}

@Composable
private fun Choice(text: String, current: Boolean, action: () -> Unit) {
    Surface(onClick = action, modifier = Modifier.testTag("choice"), shape = Cinema.corner,
        color = MaterialTheme.colorScheme.primary.copy(
        if (current) .12f else 0f)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (current) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Subtitle(text: String) {
    Text(text, Modifier.padding(top = 14.dp, bottom = 6.dp), style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> Chips(label: String, values: List<T>, name: (T) -> String, selected: T, pick: (T) -> Unit) {
    Subtitle(label)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(values) { item -> FilmexFilterChip(name(item), selected == item) { pick(item) } }
    }
}

@Composable
private fun Bounds(label: String, low: Int, high: Int, set: (Int, Int) -> Unit) {
    Subtitle(label)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(low, high).forEachIndexed { i, n ->
            OutlinedTextField(if (n == 0) "" else digits(n.toString()), { input ->
                if (input.length <= 4 && input.all { it.isDigit() }) {
                    val value = input.toIntOrNull() ?: 0
                    if (i == 0) set(value, high) else set(low, value)
                }
            }, Modifier.weight(1f), singleLine = true, shape = Cinema.corner,
                label = { Text(if (i == 0) "از" else "تا") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
    }
}

private val times = mapOf((0 to 0) to "همه", (1 to 59) to "زیر ۶۰", (60 to 89) to "۶۰ تا ۸۹",
    (90 to 119) to "۹۰ تا ۱۱۹", (120 to 180) to "۱۲۰ تا ۱۸۰", (181 to 0) to "بیش از ۱۸۰")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.Advanced(
    query: ArchiveQuery, options: ArchiveOptions, genres: List<Genre>, countries: List<Country>,
    commit: (ArchiveQuery) -> Unit
) {
    var genre by rememberSaveable { mutableIntStateOf(query.genreId) }
    var f by rememberSaveable { mutableStateOf(query.filters) }
    val valid = (f.lastYear == 0 || f.lastYear >= f.firstYear) &&
        (f.maxMinutes == 0 || f.maxMinutes >= f.minMinutes) &&
        listOf(f.firstYear, f.lastYear).all { it == 0 || it in 1800..2999 }
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        if (genres.isNotEmpty()) Chips("ژانر", listOf(0) + genres.map { it.id },
            { id -> genres.find { it.id == id }?.title ?: "همه ژانرها" }, genre) { genre = it }
        if (countries.isNotEmpty()) Chips("کشور سازنده", listOf(0) + countries.map { it.id },
            { id -> countries.find { it.id == id }?.localName() ?: "همه کشورها" }, f.countryId) {
            f = f.copy(countryId = it)
        }
        Subtitle("فیلترهای زیر فقط روی صفحات بارگذاری‌شده اعمال می‌شوند")
        if (options.score || f.minScore != 0f || f.maxScore != 10f) {
            Subtitle(digits("امتیاز IMDb از ${f.minScore} تا ${f.maxScore}"))
            RangeSlider(value = f.minScore..f.maxScore, onValueChange = {
                f = f.copy(minScore = it.start, maxScore = it.endInclusive)
            }, steps = 19, valueRange = 0f..10f)
        }
        if (options.year || f.firstYear + f.lastYear > 0) {
            Bounds("سال انتشار • برای یک سال، دو عدد یکسان وارد کنید", f.firstYear, f.lastYear) { a,b ->
                f = f.copy(firstYear = a, lastYear = b)
            }
        }
        if (options.duration || f.minMinutes + f.maxMinutes > 0) {
            Chips("مدت فیلم (دقیقه)", times.keys.toList(), { times.getValue(it) }, f.minMinutes to f.maxMinutes) {
                f = f.copy(minMinutes = it.first, maxMinutes = it.second)
            }
            Bounds("مدت دلخواه (دقیقه)", f.minMinutes, f.maxMinutes) { a,b ->
                f = f.copy(minMinutes = a, maxMinutes = b)
            }
        }
        if (options.audio.isNotEmpty()) Chips("صدا و زیرنویس", listOf("") + options.audio,
            { it.ifBlank { "همه" } }, f.audio) { f = f.copy(audio = it) }
        if (options.heights.isNotEmpty()) Chips("کیفیت تصویر", listOf(0) + options.heights,
            { if (it == 0) "همه" else if (it == 2160) "2160p / 4K" else "${it}p" }, f.height) {
            f = f.copy(height = it)
        }
        Spacer(Modifier.height(12.dp))
    }
    HorizontalDivider(Modifier.padding(vertical = 6.dp))
    if (!valid) Text("سال چهاررقمی و ترتیب بازه‌ها را بررسی کنید", color = MaterialTheme.colorScheme.error)
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { commit(query.copy(genreId = genre, filters = f)) }, enabled = valid,
            modifier = Modifier.weight(1.1f), contentPadding = PaddingValues(8.dp)) { Text("اعمال فیلترها") }
        TextButton(onClick = { commit(ArchiveQuery()) }, modifier = Modifier.weight(1f)) { Text("پاک کردن همه") }
    }
}
