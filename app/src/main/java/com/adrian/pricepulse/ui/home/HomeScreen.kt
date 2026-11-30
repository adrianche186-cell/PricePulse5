package com.adrian.pricepulse.ui.home

import com.adrian.pricepulse.ui.theme.tr
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Switch
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.adrian.pricepulse.R
import com.adrian.pricepulse.ui.compare.CompareScreen
import com.adrian.pricepulse.ui.history.ProductHistoryScreen
import com.adrian.pricepulse.ui.theme.PP_Danger
import com.adrian.pricepulse.ui.theme.PP_DarkBorder
import com.adrian.pricepulse.ui.theme.PP_LightBorder
import com.adrian.pricepulse.ui.theme.PP_Text2
import com.adrian.pricepulse.ui.theme.PP_Text2Dark
import kotlinx.coroutines.flow.collectLatest

private val CardShape = RoundedCornerShape(16.dp)
private val ThumbShape = RoundedCornerShape(12.dp)

private val PriceDownColor = Color(0xFF22C55E)
private val PriceUpColor = Color(0xFFEF4444)

private val IntervalOptions = listOf(1, 3, 6, 9, 12)

@Composable
fun HomeScreen(
    initialHistoryProductId: Long = 0L,
    onHistoryIntentConsumed: () -> Unit = {},
    sharedUrl: String? = null,
    onSharedUrlConsumed: () -> Unit = {},
    vm: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedHistoryProductId by remember { mutableLongStateOf(0L) }
    var selectedCompareProductId by remember { mutableLongStateOf(0L) }

    val products by vm.products.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    val sortType by vm.sortType.collectAsState()
    val groups by vm.groups.collectAsState()
    val selectedGroup by vm.selectedGroup.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = { uri -> if (uri != null) vm.exportCsv(uri) }
    )
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) vm.importLinks(uri) }
    )

    val borderColor = PP_DarkBorder
    val subTextColor = PP_Text2Dark

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        vm.message.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(initialHistoryProductId) {
        if (initialHistoryProductId > 0L) {
            selectedHistoryProductId = initialHistoryProductId
            onHistoryIntentConsumed()
        }
    }

    // "Share" din browser/aplicatii de magazin -> produs nou
    if (!sharedUrl.isNullOrBlank()) {
        AlertDialog(onDismissRequest = onSharedUrlConsumed,
            title = { Text(tr("Add shared product?", "Adaugi produsul distribuit?")) },
            text = { Text(sharedUrl, maxLines = 4, overflow = TextOverflow.Ellipsis) },
            confirmButton = { TextButton(onClick = { vm.addUrl(sharedUrl); onSharedUrlConsumed() }) { Text(tr("Add", "Adaugă")) } },
            dismissButton = { TextButton(onClick = onSharedUrlConsumed) { Text(tr("Cancel", "Anulează")) } })
    }

    // Back de sistem inchide sub-ecranul, nu aplicatia
    BackHandler(enabled = selectedCompareProductId > 0L || selectedHistoryProductId > 0L) {
        selectedCompareProductId = 0L
        selectedHistoryProductId = 0L
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            selectedCompareProductId > 0L -> {
                CompareScreen(
                    productId = selectedCompareProductId,
                    onBack = { selectedCompareProductId = 0L }
                )
            }

            selectedHistoryProductId > 0L -> {
                HistoryHost(
                    productId = selectedHistoryProductId,
                    onBack = { selectedHistoryProductId = 0L }
                )
            }

            else -> {
                HomeContent(
                    products = products,
                    refreshing = refreshing,
                    sortType = sortType,
                    groups = groups,
                    selectedGroup = selectedGroup,
                    onGroupSelect = { vm.selectGroup(it) },
                    onExport = { exportLauncher.launch("pricepulse_history.csv") },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onSaveSettings = { id, target, percent, group ->
                        vm.saveSettings(id, target, percent, group)
                    },
                    borderColor = borderColor,
                    subTextColor = subTextColor,
                    onAdd = { vm.addUrl(it) },
                    onSortChange = { vm.setSortType(it) },
                    onCheckAll = { vm.checkNowAll() },
                    onOpenUrl = { productUrl ->
                        context.startActivity(Intent(Intent.ACTION_VIEW, productUrl.toUri()))
                    },
                    onDelete = { id -> vm.delete(id) },
                    onIntervalChange = { id, hours -> vm.updateInterval(id, hours) },
                    onNow = { id -> vm.checkNow(id) },
                    onHistory = { id -> selectedHistoryProductId = id },
                    onCompare = { id -> selectedCompareProductId = id }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
private fun HistoryHost(
    productId: Long,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_3), tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            ProductHistoryScreen(productId = productId)
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun HomeContent(
    products: List<UiProduct>,
    refreshing: Boolean,
    sortType: SortType,
    groups: List<String>,
    selectedGroup: String?,
    onGroupSelect: (String?) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onSaveSettings: (Long, String, String, String) -> Unit,
    borderColor: Color,
    subTextColor: Color,
    onAdd: (String) -> Unit,
    onSortChange: (SortType) -> Unit,
    onCheckAll: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onIntervalChange: (Long, Int) -> Unit,
    onNow: (Long) -> Unit,
    onHistory: (Long) -> Unit,
    onCompare: (Long) -> Unit
) {
    // textul din camp tinut local: nu mai recompune tot ecranul la fiecare tasta
    var url by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var currencyFilter by remember { mutableStateOf("") }
    var storeFilter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(0) }
    var minPrice by remember { mutableStateOf("") }
    var maxPrice by remember { mutableStateOf("") }
    val visibleProducts = products.filter { (query.isBlank() || (it.title + " " + it.url).contains(query, true)) && (currencyFilter.isBlank() || it.currency == currencyFilter) &&
        (storeFilter.isBlank() || runCatching { java.net.URI(it.url).host.orEmpty() }.getOrDefault("").contains(storeFilter, true)) &&
        (when(statusFilter) { 1 -> it.inStock; 2 -> !it.inStock; 3 -> it.priceDrop == true; 4 -> it.priceDrop == false; 5 -> it.targetReached; else -> true }) &&
        (minPrice.toDoubleOrNull()?.let { n -> currencyFilter.isNotBlank() && (it.currentPriceRaw ?: -1) / 100.0 >= n } ?: true) &&
        (maxPrice.toDoubleOrNull()?.let { n -> currencyFilter.isNotBlank() && it.currentPriceRaw != null && it.currentPriceRaw / 100.0 <= n } ?: true) }


    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            HeaderSection(refreshing = refreshing, onCheckAll = onCheckAll, onExport = onExport, onImport = onImport)
        }
        val pullState = rememberPullRefreshState(refreshing, onCheckAll)
        Box(Modifier.weight(1f).fillMaxWidth().pullRefresh(pullState)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

        item(key = "summary") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile(tr("Tracked", "Urmărite"), products.size, Icons.Default.Inventory2, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                SummaryTile(tr("Price drops", "În scădere"), products.count { it.priceDrop == true }, Icons.Default.TrendingDown, PriceDownColor, Modifier.weight(1f))
            }
        }
        item(key = "add") {
            AddSection(
                url = url,
                onUrlChange = { url = it },
                borderColor = borderColor,
                onAdd = {
                    val clean = url.trim()
                    if (clean.isNotEmpty()) {
                        onAdd(clean)
                        url = ""
                    }
                }
            )
        }

        if (groups.isNotEmpty()) {
            item(key = "groups") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGroup == null,
                            onClick = { onGroupSelect(null) },
                            label = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_4)) }
                        )
                    }
                    items(groups) { g ->
                        FilterChip(
                            selected = selectedGroup == g,
                            onClick = { onGroupSelect(if (selectedGroup == g) null else g) },
                            label = { Text(g) }
                        )
                    }
                }
            }
        }

        item(key = "search") {
            var expanded by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text(tr("Search products…", "Caută produse…"), style = MaterialTheme.typography.bodyMedium) }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Default.Search, null, tint = subTextColor) })
                Surface(shape = RoundedCornerShape(12.dp), color = if (expanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, borderColor)) {
                    IconButton(onClick = { expanded = !expanded }) { Icon(Icons.Default.Tune, contentDescription = tr("Filters", "Filtre"), tint = MaterialTheme.colorScheme.primary) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("") + products.map { it.currency }.distinct()) { c -> FilterChip(selected = currencyFilter == c, onClick = { currencyFilter = c; minPrice = ""; maxPrice = "" }, label = { Text(if (c.isBlank()) tr("All", "Toate") else c) }, shape = RoundedCornerShape(16.dp)) }
                }
                SortMenu(sortType, onSortChange)
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(storeFilter, { storeFilter = it }, label = { Text(tr("Store", "Magazin")) }, modifier = Modifier.fillMaxWidth())
                    if (currencyFilter.isNotBlank() && currencyFilter != "XXX") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(minPrice, { minPrice = it.replace(',', '.') }, label = { Text(tr("Min price", "Preț min.")) }, modifier = Modifier.weight(1f))
                            OutlinedTextField(maxPrice, { maxPrice = it.replace(',', '.') }, label = { Text(tr("Max price", "Preț max.")) }, modifier = Modifier.weight(1f))
                        }
                    }
                    val statuses = listOf(tr("All", "Toate"), tr("In stock", "În stoc"), tr("Out of stock", "Stoc epuizat"), tr("Price down", "Preț în scădere"), tr("Price up", "Preț în creștere"), tr("Target reached", "Țintă atinsă"))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(statuses.size) { i -> FilterChip(selected = statusFilter == i, onClick = { statusFilter = i }, label = { Text(statuses[i]) }) } }
                    TextButton(onClick = { query = ""; currencyFilter = ""; storeFilter = ""; statusFilter = 0; minPrice = ""; maxPrice = "" }) { Text(tr("Reset filters", "Resetează filtrele")) }
                }
            }
        }
        item(key = "title") {
            TitleRow(
                count = visibleProducts.size,
                totalText = basketTotal(products, selectedGroup),
                subTextColor = subTextColor
            )
        }

        if (products.isEmpty()) {
            item(key = "empty") {
                EmptyState(borderColor = borderColor, subTextColor = subTextColor)
            }
        } else if (visibleProducts.isEmpty()) {
            item { Text(tr("No products match these filters", "Niciun produs nu corespunde filtrelor"), color = subTextColor, modifier = Modifier.padding(12.dp)) }
        } else {
            items(visibleProducts, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    borderColor = borderColor,
                    subTextColor = subTextColor,
                    onOpenUrl = { onOpenUrl(product.url) },
                    onDelete = { onDelete(product.id) },
                    onIntervalChange = { hours -> onIntervalChange(product.id, hours) },
                    onNow = { onNow(product.id) },
                    onHistory = { onHistory(product.id) },
                    onCompare = { onCompare(product.id) },
                    onSaveSettings = { target, percent, group ->
                        onSaveSettings(product.id, target, percent, group)
                    }
                )
            }
        }
    }
        PullRefreshIndicator(refreshing, pullState, Modifier.align(Alignment.TopCenter), backgroundColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Totalul "cosului" (suma preturilor curente) cand e selectat un grup; doar daca moneda e aceeasi. */
private fun basketTotal(products: List<UiProduct>, selectedGroup: String?): String? {
    if (selectedGroup == null) return null
    val priced = products.filter { it.currentPriceRaw != null }
    if (priced.isEmpty()) return null
    val currency = priced.first().currency
    if (currency == "XXX") return null
    if (priced.any { it.currency != currency }) return null
    val total = priced.sumOf { it.currentPriceRaw ?: 0L }
    return String.format("%.2f %s", total / 100.0, currency)
}

@Composable
private fun HeaderSection(
    refreshing: Boolean,
    onCheckAll: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    if (settingsOpen) AppSettingsDialog(onDismiss = { settingsOpen = false }, onExport = onExport, onImport = onImport)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.adrian.pricepulse.ui.theme.MiniPulse(Modifier.width(58.dp).height(36.dp))
        Spacer(Modifier.width(2.dp))

        Text(
            text = "PricePulse",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )

        val haptic = LocalHapticFeedback.current
        val rotation = remember { Animatable(0f) }
        LaunchedEffect(refreshing) {
            rotation.snapTo(0f)
            if (refreshing && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                while (true) { rotation.animateTo(360f, tween(900, easing = LinearEasing)); rotation.snapTo(0f) }
            }
        }
        HeaderAction(Icons.Default.Refresh, tr("Update all", "Actualizează toate"), refreshing, rotation.value, enabled = !refreshing) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onCheckAll()
        }
        Spacer(Modifier.width(6.dp))
        Box {
            HeaderAction(Icons.Default.MoreVert, tr("Menu", "Meniu"), menuOpen) { menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text(tr("Settings", "Setări")) }, onClick = { menuOpen = false; settingsOpen = true })

                DropdownMenuItem(
                    text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_8)) },
                    onClick = { menuOpen = false; onExport() }
                )
                DropdownMenuItem(
                    text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_9)) },
                    onClick = { menuOpen = false; onImport() }
                )
            }
        }
    }
}

@Composable
private fun AddSection(
    url: String,
    onUrlChange: (String) -> Unit,
    borderColor: Color,
    onAdd: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    val haptic = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = url, onValueChange = onUrlChange,
            placeholder = { Text(tr("Product link", "Link produs"), style = MaterialTheme.typography.bodyMedium) },
            singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (url.isNotBlank()) onAdd() }),
            trailingIcon = { IconButton(onClick = { clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(onUrlChange) }) {
                Icon(Icons.Default.ContentPaste, contentDescription = tr("Paste", "Lipește"))
            } }
        )
        Button(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAdd() }, enabled = url.isNotBlank(), modifier = Modifier.size(52.dp), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.Default.Add, contentDescription = tr("Add product", "Adaugă produs"))
        }
    }
}

@Composable
private fun SummaryTile(label: String, count: Int, icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CardShape, color = MaterialTheme.colorScheme.primaryContainer, border = BorderStroke(1.dp, accent.copy(alpha = .14f))) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
            }
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun HeaderAction(icon: ImageVector, description: String, active: Boolean = false, rotation: Float = 0f, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = .45f) else PP_DarkBorder)) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp)) {
            Icon(icon, description, modifier = Modifier.size(23.dp).rotate(rotation), tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun TitleRow(count: Int, totalText: String?, subTextColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("My products", "Produsele mele"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(tr(if (count == 1) "1 product" else "$count products", if (count == 1) "1 produs" else "$count produse"), style = MaterialTheme.typography.labelMedium, color = subTextColor)
    }
    totalText?.let { Text(tr("Total", "Total") + " $it", color = subTextColor, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun SortMenu(sortType: SortType, onSortChange: (SortType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
            Icon(Icons.AutoMirrored.Filled.Sort, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Sort", "Sortare"), style = MaterialTheme.typography.labelMedium)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortType.entries.forEach { type ->
                DropdownMenuItem(text = { Text(sortLabel(type), fontWeight = if (sortType == type) FontWeight.Bold else FontWeight.Normal, color = if (sortType == type) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }, onClick = { expanded = false; onSortChange(type) })
            }
        }
    }
}

@Composable
private fun EmptyState(
    borderColor: Color,
    subTextColor: Color
) {
    Card(
        shape = CardShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_13),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_14),
                style = MaterialTheme.typography.bodyMedium,
                color = subTextColor
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: UiProduct,
    borderColor: Color,
    subTextColor: Color,
    onOpenUrl: () -> Unit,
    onDelete: () -> Unit,
    onIntervalChange: (Int) -> Unit,
    onNow: () -> Unit,
    onHistory: () -> Unit,
    onCompare: () -> Unit,
    onSaveSettings: (String, String, String) -> Unit
) {
    val adaptiveVm: HomeViewModel = viewModel()
    val changeColor = when (product.priceDrop) {
        true -> PriceDownColor
        false -> PriceUpColor
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsDialog(
            product = product,
            onDismiss = { showSettings = false },
            onSave = { target, percent, group ->
                showSettings = false
                onSaveSettings(target, percent, group)
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_15)) },
            text = { Text(tr("\"${product.title}\" and its price history will be removed.", "Produsul \"${product.title}\" și istoricul vor fi șterse.")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_16), color = PP_Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_17)) }
            }
        )
    }

    Card(
        shape = CardShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onHistory) // tap pe card = istoric
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Thumbnail(
                    imageUrl = product.imageUrl,
                    borderColor = borderColor,
                    title = product.title
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(runCatching { java.net.URI(product.url).host?.removePrefix("www.") }.getOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = subTextColor)
                    Text(
                        text = product.title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = product.currentPrice,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        product.priceConfidence?.let { score ->
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.VerifiedUser, contentDescription = tr("Price confidence", "Încredere în preț"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Text("$score/100", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    product.priceChangeText?.let { change ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = changeColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = change,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = changeColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    product.oldPrice?.let { old ->
                        Text(
                            text = tr("was $old", "anterior $old"),
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor,
                            maxLines = 1
                        )
                    }

                    val hasBadges = product.lowestEver || product.targetText != null ||
                        !product.inStock || !product.groupName.isNullOrBlank()
                    if (hasBadges) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!product.inStock) {
                                item { StatusPill(tr("Out of stock", "Stoc epuizat"), PP_Danger) }
                            }
                            if (product.lowestEver) {
                                item { StatusPill(tr("Lowest price", "Preț minim"), PriceDownColor) }
                            }
                            product.targetText?.let { t ->
                                item {
                                    if (product.targetReached) {
                                        StatusPill(tr("Target hit", "Țintă atinsă"), MaterialTheme.colorScheme.primary)
                                    } else {
                                        StatusPill(tr("Target $t", "Țintă $t"), subTextColor)
                                    }
                                }
                            }
                            product.groupName?.takeIf { it.isNotBlank() }?.let { g ->
                                item { StatusPill(g, subTextColor) }
                            }
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_35))
                    }

                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_18)) },
                            onClick = { menuOpen = false; onOpenUrl() }
                        )
                        if (product.hasCompareResults) {
                            DropdownMenuItem(
                                text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_19)) },
                                onClick = { menuOpen = false; onCompare() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_20)) },
                            onClick = { menuOpen = false; onNow() }
                        )
                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_21)) },
                            onClick = { menuOpen = false; showSettings = true }
                        )

                        DropdownMenuItem(
                            text = { Column { Text(tr("Adaptive checks", "Verificare adaptivă")); Text(tr("Automatically adjusts check intervals", "Ajustează automat intervalul"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                            trailingIcon = { Switch(checked = product.adaptive, onCheckedChange = { adaptiveVm.setAdaptive(product.id, it) }) },
                            onClick = { adaptiveVm.setAdaptive(product.id, !product.adaptive) }
                        )
                        HorizontalDivider()

                        IntervalOptions.forEach { h ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = tr("Check every $h h", "Verifică la $h ore"),
                                        fontWeight = if (h == product.checkIntervalHours) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = { menuOpen = false; onIntervalChange(h) }
                            )
                        }

                        HorizontalDivider()

                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_16), color = PP_Danger) },
                            onClick = { menuOpen = false; confirmDelete = true }
                        )
                    }
                }
            }

            if (product.trend.size >= 2) PriceSparkline(product.trend)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (product.countdownText.contains(':')) tr("Check in", "Verificare în") + " ${product.countdownText}" else product.countdownText, style = MaterialTheme.typography.labelSmall, color = subTextColor)
                Text(tr("Every ${product.checkIntervalHours}h", "La ${product.checkIntervalHours} ore"), style = MaterialTheme.typography.labelSmall, color = subTextColor)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenUrl, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp)) { Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text(tr("Open", "Deschide"), maxLines = 1) }
                Button(onClick = onCompare, enabled = product.url.isNotBlank(), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp)) { Icon(Icons.Default.CompareArrows, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text(tr("Compare", "Compară"), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun PriceSparkline(prices: List<Long>) {
    val color = when { prices.last() < prices.first() -> PriceDownColor; prices.last() > prices.first() -> PriceUpColor; else -> MaterialTheme.colorScheme.primary }
    val points = remember(prices) { com.adrian.pricepulse.logic.PriceTrend.normalized(prices) }
    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
        val pad = 3.dp.toPx()
        val path = Path()
        points.forEachIndexed { index, value ->
            val x = pad + index.toFloat() / (points.size - 1) * (size.width - 2 * pad)
            val y = pad + (1f - value) * (size.height - 2 * pad)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 2.5.dp.toPx(), Offset(size.width-pad, pad + (1f-points.last())*(size.height-2*pad)))
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SettingsDialog(
    product: UiProduct,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var target by remember { mutableStateOf(product.targetInput) }
    var percent by remember { mutableStateOf(product.notifyDropPercent.toString()) }
    var group by remember { mutableStateOf(product.groupName.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_22)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(tr("Target price (${product.currency})", "Preț țintă (${product.currency})")) },
                    placeholder = { Text(tr("e.g. 2999.00", "ex. 2999,00")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = percent,
                    onValueChange = { percent = it.filter(Char::isDigit).take(2) },
                    label = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_33)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it.take(24) },
                    label = { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_34)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(target, percent, group) }) { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_23)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.adrian.pricepulse.R.string.ui_17)) }
        }
    )
}

@Composable
private fun Thumbnail(
    imageUrl: String?,
    borderColor: Color,
    title: String
) {
    Surface(
        shape = ThumbShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.size(66.dp)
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
}

@Composable
private fun sortLabel(type: SortType): String {
    return when (type) {
        SortType.NAME -> tr("Name A–Z", "Denumire A–Z")
        SortType.PRICE_ASC -> tr("Price (within currency)", "Preț (în aceeași monedă)")
        SortType.RECENTLY_ADDED -> tr("Recently added", "Adăugate recent")
        SortType.NEXT_CHECK -> tr("Next check", "Următoarea verificare")
        SortType.LATEST_CHECK -> tr("Latest check", "Ultima verificare")
        SortType.BIGGEST_DROP -> tr("Biggest drop", "Cea mai mare scădere")
        SortType.BIGGEST_INCREASE -> tr("Biggest increase", "Cea mai mare creștere")
    }
}

@Composable
private fun sortShortLabel(type: SortType): String {
    return when (type) {
        SortType.NAME -> tr("Name", "Denumire")
        SortType.PRICE_ASC -> tr("Price", "Preț")
        SortType.RECENTLY_ADDED -> tr("Recent", "Recent")
        SortType.NEXT_CHECK -> tr("Next", "Următoarea")
        SortType.LATEST_CHECK -> tr("Latest", "Ultima")
        SortType.BIGGEST_DROP -> tr("Drop", "Scădere")
        SortType.BIGGEST_INCREASE -> tr("Rise", "Creștere")
    }
}
@Composable
private fun AppSettingsDialog(onDismiss: () -> Unit, onExport: () -> Unit, onImport: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE)
    val language = prefs.getString("language", "ro") ?: "ro"
    val locked = prefs.getBoolean("lock", false)
    var alerts by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var amoled by remember { mutableStateOf(prefs.getBoolean("amoled", false)) }
    var activityContext: android.content.Context? = ctx
    while (activityContext is android.content.ContextWrapper && activityContext !is com.adrian.pricepulse.MainActivity) {
        val next = activityContext.baseContext
        if (next === activityContext) break
        activityContext = next
    }
    val activity = activityContext as? com.adrian.pricepulse.MainActivity
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Settings", "Setări")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text(tr("App language", "Limba aplicației"), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text(if (language == "ro") "RO" else "EN", color = MaterialTheme.colorScheme.primary) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = language == "ro", onClick = { if (language != "ro") { onDismiss(); activity?.setAppLanguage("ro") } })
                    Text("Română")
                    RadioButton(selected = language == "en", onClick = { if (language != "en") { onDismiss(); activity?.setAppLanguage("en") } })
                    Text("English")
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Fingerprint, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Biometric lock", "Blocare biometrică"))
                        Text(if (locked) tr("Enabled", "Activată") else tr("Disabled", "Dezactivată"), style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = locked, onCheckedChange = { onDismiss(); activity?.toggleLock() })
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Notifications", "Notificări"), modifier = Modifier.weight(1f))
                    Switch(checked = alerts, onCheckedChange = { alerts = it; prefs.edit().putBoolean("notifications", it).apply() })
                }
                TextButton(onClick = {
                    ctx.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) { Text(tr("Android notification settings", "Setări notificări Android")) }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("AMOLED black theme", "Temă negru AMOLED"), modifier = Modifier.weight(1f))
                    Switch(checked = amoled, onCheckedChange = { amoled = it; activity?.setAmoled(it) })
                }
                HorizontalDivider()
                TextButton(onClick = { onDismiss(); onExport() }) { Icon(Icons.Default.FileDownload, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(tr("Export history (CSV)", "Exportă istoricul (CSV)")) }
                TextButton(onClick = { onDismiss(); onImport() }) { Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(tr("Import links", "Importă linkuri")) }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(tr("About PricePulse", "Despre PricePulse"), fontWeight = FontWeight.Bold) }
                Text("3.2.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Close", "Închide")) } }
    )
}
