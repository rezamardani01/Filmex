package com.filmex.app.following

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.*
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.filmex.app.History
import com.filmex.app.R
import com.filmex.app.WatchPoint
import com.filmex.app.components.FilmexLoading
import com.filmex.app.data.model.*
import com.filmex.app.updates.persianDate
import com.filmex.app.utils.LanguageUtils.digits
import com.filmex.app.utils.StorageUtils
import kotlinx.coroutines.*

private fun num(value: Int) = digits(value.toString())
private val panel = RoundedCornerShape(20.dp)

@Composable
private fun permissionRequest(): () -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return {
        if (Build.VERSION.SDK_INT >= 33 && !EpisodeAlerts.allowed(context)) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun library(): Library? {
    val app = LocalContext.current.applicationContext
    val lib by SeriesFeed.state.collectAsStateWithLifecycle()
    LaunchedEffect(app) { SeriesFeed.read(app) }
    return lib
}

@Composable
internal fun FollowButton(series: Series, seasons: List<Season>, loading: Boolean) {
    val context = LocalContext.current
    val lib = library()
    val sub = lib?.shows?.get(series.id)
    var confirming by remember { mutableStateOf(false) }
    val request = permissionRequest()
    LaunchedEffect(sub?.followed) {
        if (sub != null && sub.unseen.isNotEmpty())
            SeriesFeed.change(context,series.id) { it.copy(unseen = emptyList()) }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = {
            if (sub == null) {
                SeriesFeed.follow(context,series,seasons)
                if (lib?.alerts == true) request()
            } else confirming = true
        }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), enabled = lib != null && (sub != null || !loading),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(if (sub == null) .16f else .08f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(.35f))) {
            Icon(if (sub == null) Icons.Default.NotificationsNone else Icons.Default.NotificationsActive, null,
                tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(if (sub == null) "دنبال کردن سریال" else "در حال دنبال کردن")
        }
        if (sub != null) Bell(sub)
    }
    if (confirming) Unfollow(series) { confirming = false }
}

@Composable
private fun Unfollow(series: Series, close: () -> Unit) {
    val c = LocalContext.current
    AlertDialog(onDismissRequest = close, icon = { Icon(Icons.Default.NotificationsOff,null) },
        title = { Text("لغو دنبال کردن سریال؟") },
        text = { Text("«${series.title}» از سریال‌های من حذف می‌شود. سابقهٔ تماشا و علاقه‌ها باقی می‌مانند.") },
        confirmButton = { TextButton({ SeriesFeed.remove(c,series.id); close() }) { Text("لغو دنبال کردن") } },
        dismissButton = { TextButton(close) { Text("بازگشت") } })
}

@Composable
private fun Bell(show: Subscription) {
    val c = LocalContext.current
    val request = permissionRequest()
    IconToggleButton(checked = show.alerts, onCheckedChange = { enabled ->
        SeriesFeed.change(c,show.series.id) { it.copy(alerts = enabled) }
        if (enabled && SeriesFeed.state.value?.alerts == true) request()
    }) {
        Icon(if (show.alerts) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
            if (show.alerts) "خاموش کردن اعلان‌های سریال" else "فعال کردن اعلان‌های سریال")
    }
}

@Composable
internal fun LibraryShortcut(nav: NavController, home: Boolean) {
    val lib = library()
    if (home && lib?.shows.isNullOrEmpty()) return
    val new = lib?.shows?.values?.sumOf { it.unseen.size } ?: 0
    val colors = MaterialTheme.colorScheme
    Surface({ nav.navigate(SERIES_ROUTE) { launchSingleTop = true } },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp), color = colors.surface,
        border = BorderStroke(1.dp,colors.primary.copy(.21f))) {
        Row(Modifier.background(Brush.horizontalGradient(listOf(colors.surface,colors.primary.copy(.11f))))
            .padding(horizontal = 14.dp,vertical = 12.dp),verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Default.Subscriptions,null, tint = colors.primary)
            Text("سریال‌های من",Modifier.weight(1f),style = MaterialTheme.typography.titleMedium)
            if (new > 0) Text(num(new)+" قسمت جدید",color = colors.primary,style = MaterialTheme.typography.labelLarge)
            Icon(Icons.Default.KeyboardArrowLeft,null)
        }
    }
}

@Composable
internal fun SeriesLibrary(nav: NavController) {
    val c = LocalContext.current
    val lib = library()
    val revision by SeriesFeed.revision.collectAsStateWithLifecycle()
    var resume by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resume++ }
    val entries by produceState<List<SeriesProgress>?>(null,lib,revision,resume) {
        if (lib != null) value = withContext(Dispatchers.IO) {
            val watched = StorageUtils.loadAllWatchedEpisodes(c).groupBy { it.seriesId }
            val partial = History.list(c).groupBy { it.id }
            lib.shows.values.map { it.progress(watched[it.series.id].orEmpty(),partial[it.series.id].orEmpty()) }
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableIntStateOf(0) }
    var ordering by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val result = remember(entries,query,section,ordering) {
        entries.orEmpty().filter {
            (it.show.series.title.contains(query.trim(),true) ||
                it.show.series.facts.originalTitle?.contains(query.trim(),true) == true) && when (section) {
                1 -> it.last != null && !it.complete
                2 -> it.show.unseen.isNotEmpty()
                3 -> it.complete
                else -> true
            }
        }.let { list -> when(ordering) {
            1 -> list.sortedBy { it.show.series.title }
            2 -> list.sortedByDescending { it.fraction }
            3 -> list.sortedByDescending { it.show.unseen.size }
            else -> list.sortedByDescending { it.show.followed }
        } }
    }
    val sorts = listOf("آخرین دنبال‌شده","نام سریال","پیشرفت تماشا","تعداد قسمت‌های جدید")
    LazyVerticalGrid(GridCells.Adaptive(365.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack,"بازگشت") }
                    Text("سریال‌های من",Modifier.weight(1f),style = MaterialTheme.typography.headlineSmall)
                    if (!entries.isNullOrEmpty()) Box {
                        IconButton({menu = true}) { Icon(Icons.Default.Sort,"مرتب‌سازی") }
                        DropdownMenu(menu,{menu = false}) {
                            sorts.forEachIndexed { i,name -> DropdownMenuItem(
                                text = {Text(name)}, onClick = {ordering = i; menu = false},
                                trailingIcon = { if (i == ordering) Icon(Icons.Default.Check,null) }) }
                        }
                    }
                }
                if (!entries.isNullOrEmpty()) {
                    OutlinedTextField(query,{query = it},Modifier.fillMaxWidth(),singleLine = true,
                        shape = panel, leadingIcon = {Icon(Icons.Default.Search,null)},
                        placeholder = { Text("جست‌وجو در سریال‌های من") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(4) { i -> FilterChip(section == i,{section = i},
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(.18f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ), label = {
                            Text(listOf("همه","در حال تماشا","قسمت جدید","تماشاشده")[i])
                        }) }
                    }
                    if (section == 3) Text("تمام قسمت‌های موجود در آرشیو را دیده‌اید.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (entries == null) item { FilmexLoading() }
        else if (entries.isNullOrEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(shape = panel,color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Default.NotificationsActive,null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("اولین سریالت را دنبال کن", style = MaterialTheme.typography.titleLarge)
                    Text("در صفحهٔ سریال روی زنگوله بزن تا ادامهٔ تماشا و قسمت‌های تازه را اینجا پیدا کنی.")
                    Button({ nav.navigate("series") { popUpTo(SERIES_ROUTE) { inclusive = true }; launchSingleTop = true } }) {
                        Text("کشف سریال‌ها")
                    }
                }
            }
        } else if (result.isEmpty()) item { Text("سریالی با این مشخصات پیدا نشد.") }
        items(result,key = {it.show.series.id}) { item ->
            LibraryCard(item) { nav.navigate("single_series/${item.show.series.id}") { launchSingleTop = true } }
        }
    }
}

@Composable
private fun LibraryCard(row: SeriesProgress, details: () -> Unit) {
    val show = row.show
    val item = show.series
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pending by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Surface(shape = panel,border = BorderStroke(1.dp,colors.onSurface.copy(.1f))) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().clip(panel).clickable(onClick = details),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(item.image,item.title,Modifier.width(82.dp).aspectRatio(2f/3).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop, error = painterResource(R.drawable.poster_stub))
                Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (show.unseen.isNotEmpty()) Text(num(show.unseen.size)+" قسمت جدید",color = colors.primary,
                        style = MaterialTheme.typography.labelLarge,fontWeight = FontWeight.Bold)
                    Text(item.title,maxLines = 2,overflow = TextOverflow.Ellipsis,style = MaterialTheme.typography.titleMedium)
                    item.facts.originalTitle?.takeIf { it.isNotBlank() && it != item.title }?.let {
                        Text(it,style = MaterialTheme.typography.bodySmall,color = colors.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (row.total > 0) Text(num(show.archive.distinctBy { it.season }.size)+" فصل  •  "+
                        num(row.total)+" قسمت",style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (row.total > 0) {
                Text(num(row.count)+" دیده‌شده  •  "+num(row.total-row.count)+" باقی‌مانده  •  "+
                    num((row.fraction*100).toInt())+"٪",style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = {row.fraction}, modifier = Modifier.fillMaxWidth().height(5.dp),
                    trackColor = colors.onSurface.copy(.12f))
                row.last?.let { Text("آخرین تماشا  ·  "+it.label(),style = MaterialTheme.typography.bodySmall) }
                row.next?.let { Text("بعدی  ·  "+it.label(),style = MaterialTheme.typography.bodyMedium) }
            } else Text("در انتظار دریافت فهرست قسمت‌ها")
            if (failed) Text("قسمت باز نشد. اتصال را بررسی کنید یا از صفحهٔ سریال منبع دیگری را انتخاب کنید.",color = colors.error)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button({
                    val next = row.next
                    if (next == null) details() else scope.launch {
                        pending = true
                        try {
                            History.resume(context, WatchPoint(item.id,item.title,item.image,next.season,next.episode,
                                next.seasonNumber,next.number))
                        } catch (_: Exception) { currentCoroutineContext().ensureActive(); failed = true }
                        finally {pending = false}
                    }
                }, modifier = Modifier.weight(1f),enabled = !pending) {
                    Text(if (pending) "در حال دریافت…" else if (row.next == null) "جزئیات" else if (row.last == null) "شروع تماشا" else "ادامه تماشا")
                }
                Bell(show)
                IconButton({confirming = true}) { Icon(Icons.Default.RemoveCircleOutline,"لغو دنبال کردن") }
            }
        }
    }
    if (confirming) Unfollow(item) { confirming = false }
}

@Composable
internal fun SeriesPreferences(nav: NavController?) {
    val c = LocalContext.current
    val lib = library() ?: return
    val status by SeriesFeed.check.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val request = permissionRequest()
    var allowed by remember { mutableStateOf(EpisodeAlerts.allowed(c)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = EpisodeAlerts.allowed(c) }
    Surface(shape = panel) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("قسمت‌های جدید آرشیو فیلمکس",style = MaterialTheme.typography.titleLarge)
            Text("تقریباً هر ۶ ساعت بررسی می‌شود. زمان اجرا به شبکه و محدودیت‌های باتری اندروید بستگی دارد.",
                style = MaterialTheme.typography.bodyMedium,color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("اعلان قسمت‌های جدید",Modifier.weight(1f))
                Switch(lib.alerts,{SeriesFeed.alerts(c,it); if (it) request()})
            }
            if (!allowed && lib.alerts) {
                Text("اعلان دستگاه غیرفعال است. قسمت‌های تازه همچنان در سریال‌های من دیده می‌شوند.")
                TextButton({
                    val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + c.packageName))
                    runCatching { c.startActivity(intent) }
                }) { Text("تنظیمات دستگاه") }
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("بررسی فقط با وای‌فای",Modifier.weight(1f))
                Switch(lib.wifi,{ SeriesFeed.wifi(c,it) })
            }
            Text("آخرین بررسی موفق  ·  " + if (lib.lastSuccess > 0) persianDate(lib.lastSuccess,true) else "هنوز بررسی نشده",
                style = MaterialTheme.typography.bodySmall)
            Button({scope.launch { SeriesFeed.refresh(c.applicationContext,true) }},
                Modifier.fillMaxWidth(),enabled = status != Check.BUSY) {
                Text(if(status == Check.BUSY) "در حال بررسی…" else "بررسی قسمت‌های جدید")
            }
            if (status !in listOf(Check.IDLE, Check.BUSY)) Text(when(status) {
                Check.UPDATED -> "فهرست قسمت‌ها به‌روز است."
                Check.WIFI -> "برای بررسی به وای‌فای وصل شوید."
                Check.EMPTY -> "هنوز سریالی دنبال نکرده‌اید."
                Check.OFFLINE -> "اتصال به اینترنت برقرار نیست."
                else -> "بعضی سریال‌ها بررسی نشدند. اطلاعات قبلی محفوظ است."
            })
            OutlinedButton({ nav?.navigate(SERIES_ROUTE) { launchSingleTop = true } },Modifier.fillMaxWidth()) {
                Text("مدیریت اعلان سریال‌های من")
            }
        }
    }
}
