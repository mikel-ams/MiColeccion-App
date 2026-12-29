package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import com.example.ui.components.optionalSharedCardBounds
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.FloatingTopBlurHeader
import com.example.ui.components.ProgressiveBottomBlurBand
import com.example.ui.components.rememberBottomScrollBlurFactor
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.domain.logic.MarkdownManifestParser
import com.example.domain.logic.PriceFormatter
import com.example.domain.model.CommercialModality
import com.example.domain.model.Product
import com.example.domain.model.ProductOption
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.ConditionPill
import com.example.ui.components.CustomSelectDropdown
import com.example.ui.components.ProductCoverImage
import com.example.ui.components.SegmentedSlider
import com.example.ui.theme.PriceMonoLarge
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.liquidGlass
import com.example.ui.viewmodel.AdCardFormat
import com.example.ui.viewmodel.AdCardTheme
import com.example.ui.viewmodel.ExportAndSettingsViewModel
import com.example.ui.viewmodel.ExportEditorState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ExportImageScreen(
    products: List<Product>,
    exportState: ExportEditorState,
    viewModel: ExportAndSettingsViewModel,
    mediaStorage: MediaStorageManager,
    onOpenDrawer: () -> Unit,
    onBack: (() -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedProductId: String? = null
) {
    if (onBack != null) {
        androidx.activity.compose.BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var isRendering by remember { mutableStateOf(false) }
    val headerHazeState = rememberHazeState()
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val measuredHeaderPad = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusTop + 68.dp

    val selectedProduct = products.firstOrNull { it.id == exportState.selectedProductId }
        ?: products.firstOrNull()
    val selectedOption = selectedProduct?.options?.firstOrNull { it.id == exportState.selectedOptionId }
        ?: selectedProduct?.options?.firstOrNull()

    Box(modifier = if (sharedProductId != null) Modifier.fillMaxSize().optionalSharedCardBounds("export_$sharedProductId", sharedTransitionScope, animatedVisibilityScope, RoundedCornerShape(28.dp)) else Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(headerHazeState)) {
        if (selectedProduct == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = measuredHeaderPad, start = 32.dp, end = 32.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(10.dp))
                Text("Sin productos para renderizar", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Importa un ZIP o crea productos para generar fichas gráficas listas para WhatsApp, Telegram o Instagram.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(top = measuredHeaderPad + 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomSelectDropdown(
                label = "Producto",
                options = products,
                selected = selectedProduct,
                optionLabel = { it.name },
                onSelect = { prod ->
                    viewModel.selectExportProduct(prod.id, prod.options.firstOrNull()?.id)
                },
                testTag = "export_product_select"
            )

            if (selectedProduct.modality != CommercialModality.SINGLE_PRICE && selectedProduct.options.isNotEmpty()) {
                CustomSelectDropdown(
                    label = if (selectedProduct.modality == CommercialModality.PLANS) "Plan" else "Variante",
                    options = selectedProduct.options,
                    selected = selectedOption,
                    optionLabel = { "${it.name} · ${PriceFormatter.format(it.price, selectedProduct.currency)}" },
                    onSelect = { viewModel.selectExportOption(it.id) },
                    testTag = "export_variant_select"
                )
            }

            // Native Compose GraphicsLayer Promo Card (zero WebView/HTML!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
            ) {
                PromoAdCardPreview(
                    product = selectedProduct,
                    selectedOption = if (selectedProduct.modality != CommercialModality.SINGLE_PRICE) selectedOption else null,
                    state = exportState,
                    mediaStorage = mediaStorage
                )
            }

            // Action Buttons (Share / Save to Gallery)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isRendering) return@Button
                        isRendering = true
                        scope.launch {
                            try {
                                val bmp = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                val stem = MarkdownManifestParser.slugify(
                                    "${selectedProduct.name}_${selectedOption?.name.orEmpty()}"
                                )
                                val file = mediaStorage.writeExportBitmap(bmp, "ficha_$stem.png")
                                val uri = mediaStorage.getShareUri(file)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_TEXT, selectedProduct.name)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Compartir ficha"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error al renderizar ficha: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isRendering = false
                            }
                        }
                    },
                    enabled = !isRendering,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("export_share_image_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compartir")
                }

                OutlinedButton(
                    onClick = {
                        if (isRendering) return@OutlinedButton
                        isRendering = true
                        scope.launch {
                            try {
                                val bmp = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                val stem = MarkdownManifestParser.slugify(
                                    "${selectedProduct.name}_${selectedOption?.name.orEmpty()}"
                                )
                                val saved = mediaStorage.saveImageToGallery(bmp, "ficha_$stem.png")
                                Toast.makeText(
                                    context,
                                    if (saved != null) "Ficha guardada en Galería/MiColeccion"
                                    else "No se pudo guardar en Galería",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isRendering = false
                            }
                        }
                    },
                    enabled = !isRendering,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("export_save_gallery_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galería")
                }
            }

            // Mini-editor controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Formato de anuncio", style = MaterialTheme.typography.headlineSmall)
                SegmentedSlider(
                    options = AdCardFormat.entries,
                    selected = exportState.format,
                    labelProvider = {
                        when (it) {
                            AdCardFormat.SQUARE -> "1:1"
                            AdCardFormat.CATALOG -> "4:5"
                            AdCardFormat.STORY -> "9:16"
                        }
                    },
                    onSelect = viewModel::setAdFormat
                )

                Text("Estilo visual", style = MaterialTheme.typography.headlineSmall)
                SegmentedSlider(
                    options = AdCardTheme.entries,
                    selected = exportState.cardTheme,
                    labelProvider = {
                        when (it) {
                            AdCardTheme.GRAPHITE_AMBER -> "Grafito"
                            AdCardTheme.TERRACOTTA_WARM -> "Terracota"
                            AdCardTheme.CREAM_MINIMAL -> "Crema"
                            AdCardTheme.WHITE_PURE -> "Blanco"
                        }
                    },
                    onSelect = viewModel::setAdTheme
                )

                Text("Elementos visibles", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = exportState.showPrice,
                        onClick = { viewModel.setShowPrice(!exportState.showPrice) },
                        label = { Text("Precio") }
                    )
                    FilterChip(
                        selected = exportState.showTags,
                        onClick = { viewModel.setShowTags(!exportState.showTags) },
                        label = { Text("Etiquetas") }
                    )
                    FilterChip(
                        selected = exportState.showDescription,
                        onClick = { viewModel.setShowDescription(!exportState.showDescription) },
                        label = { Text("Descripción") }
                    )
                    FilterChip(
                        selected = exportState.showAvailabilityBadge,
                        onClick = { viewModel.setShowAvailability(!exportState.showAvailabilityBadge) },
                        label = { Text("Estado") }
                    )
                    FilterChip(
                        selected = exportState.cropCenterFill,
                        onClick = { viewModel.setCropCenterFill(!exportState.cropCenterFill) },
                        label = { Text(if (exportState.cropCenterFill) "Recorte relleno" else "Imagen completa") }
                    )
                }

                OutlinedTextField(
                    value = exportState.customFooter,
                    onValueChange = viewModel::setCustomFooter,
                    label = { Text("Pie de firma (abajo derecha)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exportState.phoneNumber,
                    onValueChange = viewModel::setPhoneNumber,
                    label = { Text("Teléfono (arriba derecha)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
        }

        val exportScrollBlurFactor = rememberBottomScrollBlurFactor(scrollState)
        ProgressiveBottomBlurBand(
            hazeState = headerHazeState,
            targetVisibility = if (selectedProduct == null) 0f else exportScrollBlurFactor,
            height = navBottomPad + 42.dp
        )

        FloatingTopBlurHeader(
            hazeState = headerHazeState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            TopAppBar(
                title = { Text("Exportar fichas", style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("export_back_button")
                        ) {
                            Icon(
                                androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    } else {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Abrir menú")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PromoAdCardPreview(
    product: Product,
    selectedOption: ProductOption?,
    state: ExportEditorState,
    mediaStorage: MediaStorageManager
) {
    val (bgBrush, textColor, mutedColor, accentColor) = when (state.cardTheme) {
        AdCardTheme.GRAPHITE_AMBER -> Quad(
            Brush.verticalGradient(listOf(Color(0xFF1E1D1B), Color(0xFF121110))),
            Color(0xFFFFF8F0),
            Color(0xFFC8BFB5),
            Color(0xFFE5B567)
        )
        AdCardTheme.TERRACOTTA_WARM -> Quad(
            Brush.verticalGradient(listOf(Color(0xFFD96B43), Color(0xFF4B2214))),
            Color(0xFFFFF8F0),
            Color(0xFFF3DFC8),
            Color(0xFFC49A6C)
        )
        AdCardTheme.CREAM_MINIMAL -> Quad(
            Brush.verticalGradient(listOf(Color(0xFFFFF8F0), Color(0xFFF5ECE2))),
            Color(0xFF2B2B2B),
            Color(0xFF5E5650),
            Color(0xFFE5B567)
        )
        AdCardTheme.WHITE_PURE -> Quad(
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFF8F0))),
            Color(0xFF2B2B2B),
            Color(0xFF5E5650),
            Color(0xFFE5B567)
        )
    }
    val isLightCard = state.cardTheme == AdCardTheme.CREAM_MINIMAL || state.cardTheme == AdCardTheme.WHITE_PURE
    val phonePillBg = if (isLightCard) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.14f)
    val phoneShape = MaterialShapes.Cookie9Sided.toShape()

    val priceToShow = selectedOption?.price ?: product.displayPrice
    val tagsToShow = selectedOption?.features?.ifEmpty { product.tags } ?: product.tags

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(state.format.aspectRatio)
            .background(bgBrush)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top row: Condition/Availability badges on left + Translucent Phone Pill with organic expressive icon on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConditionPill(product.condition)
                if (state.showAvailabilityBadge) {
                    AvailabilityBadge(product.availability, compact = true)
                }
            }
            if (state.phoneNumber.isNotBlank()) {
                Surface(
                    color = phonePillBg,
                    contentColor = textColor,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(phoneShape)
                                .background(accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = "Teléfono",
                                tint = Color(0xFF141210),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = state.phoneNumber,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Image ALWAYS with clean rounded corners in both Crop and Fit modes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (state.cropCenterFill) Color.Transparent else mutedColor.copy(alpha = 0.08f))
        ) {
            ProductCoverImage(
                relativePath = product.coverImagePath,
                contentDescription = product.name,
                mediaStorage = mediaStorage,
                contentScale = if (state.cropCenterFill) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
            )
        }

        // Ordered bottom stack: Precio -> Título -> Etiquetas -> Descripción -> Pie inferior derecha ("App Móvil Shop")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.showPrice) {
                Text(
                    text = PriceFormatter.format(priceToShow, product.currency),
                    style = PriceMonoLarge,
                    color = accentColor
                )
            }

            Text(
                text = product.name + (selectedOption?.let { " — ${it.name}" }.orEmpty()),
                fontFamily = InstrumentSerifFontFamily,
                fontWeight = FontWeight.Normal,
                style = MaterialTheme.typography.headlineSmall,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (state.showTags && tagsToShow.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tagsToShow.take(4).forEach { tag ->
                        Surface(
                            color = accentColor.copy(alpha = if (isLightCard) 0.14f else 0.22f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (state.showDescription && product.description.isNotBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = state.customFooter,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mutedColor
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
