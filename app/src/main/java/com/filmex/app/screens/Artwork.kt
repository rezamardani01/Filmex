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
    val scale = animateFloatAsState(when {
        pressed -> .95f
        focused -> 1.035f
        else -> 1f
    }, tween(Cinema.motion), label = "card")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .then(if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, Cinema.corner) else Modifier)
        .clickable(interactionSource = source, indication = LocalIndication.current, onClick = action)
}

@Composable
fun GenreTile(label: String, selected: Boolean, action: () -> Unit) {
    val (icon, hue) = remember(label) {
        val normalized = label.replace("۲۵۰", "250").replace("ي", "ی")
        styles.firstOrNull { it.first in normalized }?.second ?: styles.last().second
    }
    val opacity by animateFloatAsState(if (selected) 1f else .68f, tween(Cinema.motion), label = "genre")
    Box(Modifier.width(126.dp).heightIn(min = 78.dp).cinemaTap(action).clip(Cinema.corner)
        .background(Color(0xFF16151F))
        .background(Brush.linearGradient(listOf(hue.copy(alpha = opacity), Color.Transparent)))
        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else hue.copy(alpha = .46f), Cinema.corner)) {
        Image(painterResource(icon), null, Modifier.size(74.dp).align(Alignment.TopEnd)
            .graphicsLayer { alpha = .12f; rotationZ = -18f })
        Column(Modifier.padding(10.dp)) {
            Image(painterResource(icon), null, Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

internal val regions by lazy {
    val fa = java.util.Locale("fa")
    java.util.Locale.getISOCountries().flatMap { code ->
        val locale = java.util.Locale("", code)
        listOf(code, locale.getDisplayCountry(fa), locale.getDisplayCountry(java.util.Locale.ENGLISH)).map {
            it.lowercase() to locale.getDisplayCountry(fa)
        }
    }.toMap()
}

@Composable
fun FlagCard(country: Country, action: () -> Unit) {
    val title = remember(country.title) { regions[country.title.trim().lowercase()] ?: country.title }
    Column(Modifier.width(88.dp).cinemaTap(action).padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncImage(country.image.ifBlank { null }, null,
            Modifier.fillMaxWidth().aspectRatio(1.55f).clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Fit, error = painterResource(R.drawable.genre_other),
            fallback = painterResource(R.drawable.genre_other))
        Spacer(Modifier.height(5.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}
