package com.adrian.pricepulse.ui.history

import com.adrian.pricepulse.ui.theme.tr
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.adrian.pricepulse.data.entity.PriceHistoryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val HistoryCardShape = RoundedCornerShape(16.dp)
private val HeaderImageShape = RoundedCornerShape(14.dp)

private val PriceDownColor = Color(0xFF22C55E)
private val PriceUpColor = Color(0xFFEF4444)

private data class PriceChangeItem(
    val newPrice: Long,
    val oldPrice: Long,
    val currency: String,
    val timestamp: Long
)

@Composable
fun ProductHistoryScreen(
    productId: Long,
    vm: ProductHistoryViewModel = viewModel()
) {
    val product by vm.product.collectAsState()
    val fullHistory by vm.history.collectAsState()
    var days by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0) }
    val currency = fullHistory.firstOrNull()?.currency
    val history = fullHistory.filter { it.currency == currency && (days == 0 || it.timestamp >= System.currentTimeMillis() - days * 86400000L) }
    val isLoading by vm.isLoading.collectAsState()
    val error by vm.error.collectAsState()

    LaunchedEffect(productId) {
        vm.load(productId)
    }

    val currentEntry = history.firstOrNull()
    val startingEntry = history.lastOrNull()
    val lowestEntry = history.minByOrNull { it.price }
    val highestEntry = history.maxByOrNull { it.price }

    val startingPrice = startingEntry?.let { formatPrice(it.price, it.currency) } ?: "-"
    val currentPrice = currentEntry?.let { formatPrice(it.price, it.currency) } ?: "-"
    val lowestPrice = lowestEntry?.let { formatPrice(it.price, it.currency) } ?: "-"
    val highestPrice = highestEntry?.let { formatPrice(it.price, it.currency) } ?: "-"

    val priceChanges = buildPriceChanges(history)
    val checkCount = history.size
    val changeCount = priceChanges.size

    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        error != null -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ScreenTitle()
                }

                item {
                    InfoCard(
                        title = tr("Could not load history", "Istoricul nu a putut fi încărcat"),
                        message = error ?: tr("Unknown error", "Eroare necunoscută")
                    )
                }
            }
        }

        product == null -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ScreenTitle()
                }

                item {
                    InfoCard(
                        title = tr("Product not found", "Produsul nu a fost găsit"),
                        message = tr("This product no longer exists in the local database.", "Produsul nu mai există în baza de date locală.")
                    )
                }
            }
        }

        fullHistory.isEmpty() -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ScreenTitle()
                }

                item {
                    ProductHeaderCard(
                        title = product?.title ?: tr("Product loading...", "Se încarcă produsul…"),
                        url = product?.url.orEmpty(),
                        imageUrl = product?.imageUrl,
                        checkCount = 0,
                        changeCount = 0
                    )
                }

                item {
                    InfoCard(
                        title = tr("No history yet", "Nu există încă istoric"),
                        message = tr("The product exists, but no successful price check has been saved yet. Tap Now on the product card and try again.", "Nu există verificări salvate. Folosește Verifică acum din meniul produsului.")
                    )
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ScreenTitle()
                }

                item {
                    ProductHeaderCard(
                        title = product?.title ?: tr("Product loading...", "Se încarcă produsul…"),
                        url = product?.url.orEmpty(),
                        imageUrl = product?.imageUrl,
                        checkCount = checkCount,
                        changeCount = changeCount
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(7,30,90,0).forEach { d -> androidx.compose.material3.FilterChip(selected = days == d, onClick = { days = d }, label = { Text(if (d == 0) tr("All", "Tot") else tr("${d}d", "${d}z")) }) }
                    }
                }
                if (history.size < 3) item { Text(tr("Not enough price history for analysis", "Istoric insuficient pentru analiză"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (history.isEmpty()) item { Text(tr("No prices in this period. Select another period.", "Niciun preț în această perioadă. Selectează altă perioadă."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                val recent = fullHistory.filter { it.currency == currency && it.timestamp >= System.currentTimeMillis() - 30L * 86400000L }
                val min30 = recent.minOfOrNull { it.price }
                if (min30 != null && recent.size >= 2) item {
                    Text(tr("Lowest monitored in 30 days", "Minim monitorizat în 30 de zile") + ": " + formatPrice(min30, currency ?: "XXX"))
                    if (product?.declaredOldPrice?.let { it > min30 && (product?.currentPrice ?: Long.MIN_VALUE) >= min30 } == true) Text(tr("Possible artificial discount: previously observed lower price", "Posibilă reducere artificială: preț anterior observat mai mic"), color = MaterialTheme.colorScheme.error)
                }
                if (history.isNotEmpty()) {
                    item {
                        PriceChartCard(history = history, target = product?.targetPrice)
                        if (history.size >= 3) {
                            val avg = history.map { it.price }.average()
                            val ratio = history.first().price / avg
                            Text(if (ratio < .9) tr("Good price", "Preț avantajos") else if (ratio > 1.1) tr("High price", "Preț ridicat") else tr("Normal price", "Preț normal"), color = MaterialTheme.colorScheme.primary)
                            Text(tr("Average", "Medie") + ": " + formatPrice(avg.toLong(), currency ?: "XXX"))
                            Text(tr("Compared with average", "Față de medie") + ": " + String.format("%+.1f%%", (ratio-1)*100))
                            Text(if (ratio < .9) tr("Below observed average; consider buying", "Sub media observată; poți lua în calcul cumpărarea") else tr("Keep tracking before deciding", "Continuă monitorizarea înainte de decizie"))
                        }
                    }
                }

                item {
                    StatsCard(
                        startingPrice = startingPrice,
                        currentPrice = currentPrice,
                        lowestPrice = lowestPrice,
                        highestPrice = highestPrice
                    )
                }

                item {
                    if (priceChanges.isEmpty()) {
                        InfoCard(
                            title = tr("No price changes yet", "Nicio modificare de preț"),
                            message = tr("Checks exist for this product, but the price has stayed the same so far.", "Există verificări pentru produs, dar prețul a rămas neschimbat.")
                        )
                    } else {
                        SectionTitle(title = tr("Price Changes", "Modificări de preț"))
                    }
                }

                if (priceChanges.isNotEmpty()) {
                    items(priceChanges) { change ->
                        PriceChangeRow(change = change)
                    }
                }
            }
        }
    }
}

/**
 * Grafic de pret in timp (axa X proportionala cu timpul), cu linii punctate la minim si maxim.
 */
@Composable
private fun PriceChartCard(history: List<PriceHistoryEntity>, target: Long?) {
    val all = history.sortedBy { it.timestamp }
    var zoom by remember(history) { mutableStateOf(1f) }
    var offset by remember(history) { mutableStateOf(0f) }
    var selected by remember(history) { mutableStateOf<PriceHistoryEntity?>(null) }
    val count = (all.size / zoom).toInt().coerceIn(minOf(2, all.size), all.size)
    val start = (offset * (all.size - count)).toInt().coerceIn(0, all.size - count)
    val points = all.subList(start, start + count)
    val minP = minOf(points.minOf { it.price }, target ?: Long.MAX_VALUE)
    val maxP = maxOf(points.maxOf { it.price }, target ?: Long.MIN_VALUE)
    val currency = points.last().currency
    val lineColor = MaterialTheme.colorScheme.primary
    val guideColor = MaterialTheme.colorScheme.outlineVariant
    val last = points.last().price
    val first = points.first().price
    val endColor = if (last <= first) PriceDownColor else PriceUpColor

    Card(
        shape = HistoryCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_29),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .pointerInput(history) { detectTransformGestures { _, pan, scale, _ ->
                        zoom = (zoom * scale).coerceIn(1f, (all.size / 2f).coerceAtLeast(1f))
                        offset = (offset - pan.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    } }
                    .pointerInput(points) { detectTapGestures { tap ->
                        val span = (points.last().timestamp - points.first().timestamp).coerceAtLeast(1L)
                        val ts = points.first().timestamp + (tap.x / size.width.coerceAtLeast(1) * span).toLong()
                        selected = points.minByOrNull { kotlin.math.abs(it.timestamp - ts) }
                    } }
            ) {
                val padV = 8.dp.toPx()
                val h = size.height - padV * 2
                val w = size.width
                val t0 = points.first().timestamp.toDouble()
                val span = (points.last().timestamp - points.first().timestamp).coerceAtLeast(1L).toDouble()
                val range = (maxP - minP).coerceAtLeast(1L).toDouble()

                fun x(ts: Long) = if (points.size == 1) w / 2f else (6.dp.toPx() + ((ts - t0) / span) * (w - 12.dp.toPx())).toFloat()
                fun y(price: Long) = if (maxP == minP) size.height / 2f else (padV + h - ((price - minP) / range) * h).toFloat()

                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                drawLine(guideColor, Offset(0f, y(maxP)), Offset(w, y(maxP)), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawLine(guideColor, Offset(0f, y(minP)), Offset(w, y(minP)), strokeWidth = 1.dp.toPx(), pathEffect = dash)

                val mean = points.map { it.price }.average().toLong()
                drawLine(lineColor.copy(alpha = .55f), Offset(0f,y(mean)), Offset(w,y(mean)), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                target?.let { drawLine(endColor.copy(alpha = .7f), Offset(0f,y(it)), Offset(w,y(it)), strokeWidth = 1.dp.toPx(), pathEffect = dash) }
                selected?.takeIf { it in points }?.let { drawLine(guideColor, Offset(x(it.timestamp),0f), Offset(x(it.timestamp),size.height), strokeWidth = 1.dp.toPx()); drawCircle(endColor, radius = 6.dp.toPx(), center = Offset(x(it.timestamp),y(it.price))) }
                // linie in trepte: pretul ramane constant pana la urmatoarea schimbare
                val path = Path()
                points.forEachIndexed { i, pt ->
                    val px = x(pt.timestamp)
                    val py = y(pt.price)
                    if (i == 0) {
                        path.moveTo(px, py)
                    } else {
                        path.lineTo(px, y(points[i - 1].price))
                        path.lineTo(px, py)
                    }
                }
                if (points.size > 1) path.lineTo(x(points.last().timestamp), y(last))

                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEach { pt ->
                    drawCircle(lineColor, radius = 3.dp.toPx(), center = Offset(x(pt.timestamp), y(pt.price)))
                }
                drawCircle(endColor, radius = 5.dp.toPx(), center = Offset(x(points.last().timestamp), y(last)))
            }

            selected?.let { Text(formatTimestamp(it.timestamp) + " · " + formatPrice(it.price,it.currency)) }
            androidx.compose.material3.TextButton(onClick = { zoom = 1f; offset = 0f; selected = null }) { Text(tr("Reset zoom", "Resetează zoom")) }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min ${formatPrice(minP, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PriceDownColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Max ${formatPrice(maxP, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PriceUpColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ScreenTitle() {
    Text(
        text = tr("Price History", "Istoricul prețului"),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun ProductHeaderCard(
    title: String,
    url: String,
    imageUrl: String?,
    checkCount: Int,
    changeCount: Int
) {
    Card(
        shape = HistoryCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = HeaderImageShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(84.dp)
            ) {
                if (imageUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = compactUrl(url),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = tr("Checks done: $checkCount • Price changes: $changeCount", "Verificări: $checkCount • Modificări: $changeCount"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun StatsCard(
    startingPrice: String,
    currentPrice: String,
    lowestPrice: String,
    highestPrice: String
) {
    Card(
        shape = HistoryCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatsRow(
                leftTitle = tr("Starting price", "Preț inițial"),
                leftValue = startingPrice,
                rightTitle = tr("Current", "Preț actual"),
                rightValue = currentPrice
            )

            Spacer(modifier = Modifier.height(10.dp))

            StatsRow(
                leftTitle = tr("Lowest", "Preț minim"),
                leftValue = lowestPrice,
                rightTitle = tr("Highest", "Preț maxim"),
                rightValue = highestPrice
            )
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    message: String
) {
    Card(
        shape = HistoryCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatsRow(
    leftTitle: String,
    leftValue: String,
    rightTitle: String,
    rightValue: String
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = leftTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = leftValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rightTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = rightValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PriceChangeRow(change: PriceChangeItem) {
    val percentText = buildPercentChangeText(change)
    val isDrop = change.newPrice < change.oldPrice
    val percentColor = if (isDrop) PriceDownColor else PriceUpColor
    val directionText = if (isDrop) tr("↓ Price drop", "↓ Scădere de preț") else tr("↑ Price increase", "↑ Creștere de preț")

    Card(
        shape = HistoryCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatPrice(change.newPrice, change.currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = percentText,
                    style = MaterialTheme.typography.bodySmall,
                    color = percentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = directionText,
                style = MaterialTheme.typography.bodySmall,
                color = percentColor
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${formatPrice(change.oldPrice, change.currency)} → ${formatPrice(change.newPrice, change.currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = formatTimestamp(change.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun buildPriceChanges(history: List<PriceHistoryEntity>): List<PriceChangeItem> {
    if (history.size < 2) return emptyList()

    val changes = mutableListOf<PriceChangeItem>()

    for (index in 0 until history.lastIndex) {
        val newer = history[index]
        val older = history[index + 1]

        if (newer.currency == older.currency && newer.price != older.price) {
            changes.add(
                PriceChangeItem(
                    newPrice = newer.price,
                    oldPrice = older.price,
                    currency = newer.currency,
                    timestamp = newer.timestamp
                )
            )
        }
    }

    return changes
}

private fun buildPercentChangeText(change: PriceChangeItem): String {
    if (change.oldPrice <= 0L) return "0%"

    val diff = change.newPrice - change.oldPrice
    val percent = (abs(diff).toDouble() / change.oldPrice.toDouble()) * 100.0
    val sign = if (diff < 0L) "↓" else "↑"

    return "$sign ${String.format(Locale.getDefault(), "%.1f", percent)}%"
}

private fun compactUrl(url: String): String {
    return url
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
}

private fun formatPrice(priceCents: Long, currency: String): String {
    return String.format(Locale.getDefault(), "%.2f %s", priceCents / 100.0, currency)
}

private fun formatTimestamp(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}