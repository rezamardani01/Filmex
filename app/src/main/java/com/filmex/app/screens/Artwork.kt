package com.filmex.app.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.filmex.app.R
import com.filmex.app.components.*
import com.filmex.app.utils.StorageUtils

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.filmex.app.data.model.*
import com.filmex.app.utils.LanguageUtils.digits

private val styles = listOf(
    "همه" to Pair(R.drawable.genre_all, Color(0xFFD34445)),
    "اکشن" to Pair(R.drawable.genre_action, Color(0xFFEF493C)),
    "ترس" to Pair(R.drawable.genre_horror, Color(0xFFB01631)),
    "کمدی" to Pair(R.drawable.genre_comedy, Color(0xFFC39122)),
    "عاشق" to Pair(R.drawable.genre_romance, Color(0xFFD03578)),
    "علمی" to Pair(R.drawable.genre_space, Color(0xFF426BDF)),
    "جنایی" to Pair(R.drawable.genre_crime, Color(0xFF447F94)),
    "تاریخ" to Pair(R.drawable.genre_history, Color(0xFFAB7044)),
    "جنگ" to Pair(R.drawable.genre_war, Color(0xFF77813B)),
    "معما" to Pair(R.drawable.genre_mystery, Color(0xFF8655C5)),
    "فانتزی" to Pair(R.drawable.genre_fantasy, Color(0xFF9C45B4)),
    "ماجرا" to Pair(R.drawable.genre_adventure, Color(0xFF158F80)),
    "انیمیشن" to Pair(R.drawable.genre_animation, Color(0xFFCD6021)),
    "انیمه" to Pair(R.drawable.genre_anime, Color(0xFF5263B3)),
    "مستند" to Pair(R.drawable.genre_documentary, Color(0xFF387D4D)),
    "خانواد" to Pair(R.drawable.genre_family, Color(0xFFB0584F)),
    "درام" to Pair(R.drawable.genre_drama, Color(0xFF755D97)),
    "سال" to Pair(R.drawable.genre_years, Color(0xFF4B788E)),
    "250" to Pair(R.drawable.genre_top, Color(0xFFAE7319)),
    "سایر" to Pair(R.drawable.genre_other, Color(0xFF51619D))
)

@Composable
fun Modifier.cinemaTap(action: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val motion = com.filmex.app.ui.theme.LocalMotion.current
    val scale = animateFloatAsState(when {
        !motion -> 1f
        pressed -> .975f
        focused -> 1.035f
        else -> 1f
    }, tween(if (motion) Cinema.press else 0), label = "card")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .then(if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, Cinema.corner) else Modifier)
        .clickable(interactionSource = source, indication = LocalIndication.current, onClick = action)
}

private val scenes = listOf("اکشن","ترس","کمدی","عاشق","علمی","جنایی","انیمیشن","جنگ",
    "ماجرا","فانتزی","درام","مستند","انیمه","تاریخ","وسترن","ورزش","موسیقی","معما","خانواد","هیجان","250","همه","سال","دریا")

// Both sprite sheets are shared across the home row and genre grid.
private val sheets = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

internal fun trimArtwork() {
    // Composables still holding a sheet may continue drawing it.
    sheets.clear()
}

@Composable
fun Scene(index: Int, modifier: Modifier) {
    val id = if (index >= 24) R.drawable.genre_more else R.drawable.genre_atlas
    val resources = LocalContext.current.applicationContext.resources
    val sheet by produceState<ImageBitmap?>(null, id) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            synchronized(sheets) {
                sheets.getOrPut(id) {
                    android.graphics.BitmapFactory.decodeResource(resources, id,
                        android.graphics.BitmapFactory.Options().apply { inScaled = false
                            if (resources.displayMetrics.density <= 1f) inSampleSize = 2 }).asImageBitmap()
                }
            }
        }
    }
    val atlas = sheet ?: return
    val cols = if (index >= 24) 3 else 4
    val rows = if (index >= 24) 4 else 6
    val cell = index % 24
    Canvas(modifier) {
        val w = atlas.width / cols
        val h = atlas.height / rows
        val ratio = size.width / size.height
        val sw = minOf(w - 6, ((h - 6) * ratio).toInt()).coerceAtLeast(1)
        val sh = minOf(h - 6, ((w - 6) / ratio).toInt()).coerceAtLeast(1)
        drawImage(atlas, srcOffset = androidx.compose.ui.unit.IntOffset(cell % cols * w + (w - sw)/2,
            cell / cols * h + (h - sh)/2), srcSize = androidx.compose.ui.unit.IntSize(sw, sh),
            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()))
    }
}

@Composable
fun GenreTile(label: String, selected: Boolean, action: () -> Unit) {
    val index = genreScene(label) ?: 21
    val (icon, hue) = styles.firstOrNull { it.first == scenes.getOrNull(index) }?.second ?: styles.last().second
    Box(Modifier.width(156.dp).heightIn(min = 88.dp).cinemaTap(action).clip(Cinema.corner)
        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else hue.copy(alpha=.45f), Cinema.corner)) {
        Scene(index, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(.83f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            Image(painterResource(icon), null, Modifier.size(22.dp))
            Text(label, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

private val countryCodes by lazy {
    buildMap {
        for (code in java.util.Locale.getISOCountries()) {
            val locale = java.util.Locale("", code)
            for (name in listOf(code, locale.getDisplayCountry(java.util.Locale("fa")),
                locale.getDisplayCountry(java.util.Locale.ENGLISH))) put(name.lowercase(), code)
        }
        putAll(mapOf("usa" to "US", "آمریکا" to "US", "امریکا" to "US", "uk" to "GB",
            "انگلستان" to "GB", "انگلیس" to "GB", "turkey" to "TR", "türkiye" to "TR"))
    }
}
internal val regions by lazy {
    val fa = java.util.Locale("fa")
    countryCodes.mapValues { java.util.Locale("", it.value).getDisplayCountry(fa) }
}

@Composable
fun FlagCard(country: Country, action: () -> Unit) {
    val name = country.title.trim().lowercase()
    val title = regions[name] ?: country.title
    val flag = remember(name) {
        countryCodes[name]?.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }?.joinToString("")
    }
    Column(Modifier.width(88.dp).cinemaTap(action).padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.55f).clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            var unavailable by remember(country.image) { mutableStateOf(country.image.isBlank()) }
            if (!unavailable) AsyncImage(country.image, null, Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit, onError = { unavailable = true })
            else Text(flag ?: "🌐", fontSize = 32.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun FilmTabs(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            val line = animateFloatAsState(if (active) 1f else 0f,
                tween(if (com.filmex.app.ui.theme.LocalMotion.current) Cinema.tab else 0), label = "tab")
            Column(Modifier.weight(1f).cinemaTap { choose(index) }.padding(top = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.titleSmall,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.padding(top = 9.dp).width(50.dp).height(3.dp).graphicsLayer { scaleX = line.value }.background(MaterialTheme.colorScheme.primary, Cinema.corner))
            }
        }
    }
}

private val extraGenres = listOf("آخرالزمان","بیوگراف","اجتماعی","رزمی","موزیکال","کلاسیک","کودک","بقا","خونآشام","پزشکی","ابرقهرمان","استندآپ")

internal fun genreScene(title: String): Int? {
    val name = title.replace("ي","ی").replace("ك","ک").replace("‌","").replace(" ","")
    if (name.any { it.isDigit() } || listOf("برترین", "آموزش", "دانلود", "اسکار", "دوبله", "زیرنویس").any { it in name }) return null
    extraGenres.indexOfFirst { it in name }.takeIf { it >= 0 }?.let { return it + 24 }
    return when {
        "زندگینامه" in name -> 25
        "مهیج" in name -> 19
        "وحشت" in name -> 1
        "رمانتیک" in name -> 3
        else -> scenes.take(20).indexOfFirst { it in name }.takeIf { it >= 0 }
    }
}

// The API has one index for genres, editorial shelves, countries and formats.
// New genre names do not need a matching illustration to be selectable.
private val invalidTags = Regex("""\d|[۰-۹٠-٩]|برتر|پیشنهاد|دانلود|محبوب|اسکار|گلدن گلوب|تازه های|بروز شده|به روز شده|زیر\s*نویس|دوبله|کیفیت|آموزش زبان|پخش زنده|https?://|^(?:کره ای|ترکی|هندی|چینی ژاپنی|ژاپنی|چینی|صوتی|همه ژانرها|unknown|null|n/a|hd|full hd)$""", RegexOption.IGNORE_CASE)
private fun normalizedTag(raw: String) = raw.trim().replace('ي','ی').replace('ك','ک')
    .replace('‌',' ').replace(Regex("\\s+")," ")
private fun canonicalTag(name: String) = when (name.replace(" ","")) {
    "وحشت" -> "ترسناک"
    "رمانتیک" -> "عاشقانه"
    "مهیج" -> "هیجانانگیز"
    "بیوگرافی" -> "زندگینامه"
    else -> name.replace(" ","").lowercase()
}

internal fun mainGenres(genres: List<Genre>): List<Genre> = genres.asSequence()
    .filter { it.id > 0 }.map { it.copy(title = normalizedTag(it.title)) }
    .filter { it.title.length in 2..54 && it.title.any(Char::isLetter) && !invalidTags.containsMatchIn(it.title) }
    .distinctBy { it.id }.distinctBy { canonicalTag(it.title) }
    .sortedBy { genreScene(it.title) ?: Int.MAX_VALUE }.toList()

internal fun genreTitles(genres: List<Genre>, limit: Int = 2): List<String> =
    genres.asSequence().map { normalizedTag(it.title) }
        .filter { it.isNotBlank() && !invalidTags.containsMatchIn(it) && it.any(Char::isLetter) }
        .distinctBy(::canonicalTag).take(limit).toList()
