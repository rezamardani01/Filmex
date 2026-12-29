package com.filmex.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.filmex.app.R

@Composable
internal fun CinemaHeader(
    image: String, cover: String, title: String, english: String?,
    modifier: Modifier = Modifier, home: Boolean = false,
    badge: @Composable () -> Unit = {}, actions: @Composable () -> Unit = {}
) {
    // Physical positions must stay the same even on devices configured for English.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val wide = maxWidth >= 600.dp
            val inset = if (wide) 32.dp else 16.dp
            val width = (maxWidth * if (home) .275f else .29f).coerceIn(76.dp, if (wide) 158.dp else 122.dp)
            val shape = RoundedCornerShape(13.dp)
            val poster: @Composable () -> Unit = {
                AsyncImage(image, null, Modifier.width(width).aspectRatio(2f / 3)
                    .shadow(8.dp, shape).clip(shape).background(Color(0xff27232b))
                    .border(1.dp, Color.White.copy(.19f), shape),
                    placeholder = painterResource(R.drawable.poster_stub),
                    error = painterResource(R.drawable.poster_stub), contentScale = ContentScale.Crop)
            }
            // AsyncImage resolves decode sizes from the final constraints.
            AsyncImage(cover.ifBlank { image }, null, Modifier.matchParentSize().background(Color(0xff141219)),
                placeholder = painterResource(R.drawable.cover_stub),
                error = painterResource(R.drawable.cover_stub), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(.35f), .35f to Color.Transparent,
                .70f to Color.Black.copy(.64f), 1f to Color(0xff0c0b10))))
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                listOf(Color.Transparent, Color.Black.copy(if (home) .65f else .38f)))))
            Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .padding(start = inset, end = inset, top = 72.dp, bottom = if (home) 32.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (!home) poster()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    badge()
                    Text(title, Modifier.fillMaxWidth(), color = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content),
                        textAlign = TextAlign.Right, fontWeight = FontWeight.Bold,
                        fontSize = if (wide) 28.sp else 21.sp, lineHeight = if (wide) 36.sp else 29.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!english.isNullOrBlank() && !title.equals(english, true)) {
                        Text(english, Modifier.fillMaxWidth(), color = Color(0xffd8d5de),
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                            textAlign = TextAlign.Right, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    actions()
                }
                if (home) poster()
            }
        }
    }
}
