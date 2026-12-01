package me.kavishdevar.librepods.presentation.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.DimenRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.database.apple.AppleEntity
import me.kavishdevar.librepods.ui.components.SettingsGroupColumn
import me.kavishdevar.librepods.ui.components.SettingsList
import me.kavishdevar.librepods.ui.components.SettingsScaffold
import me.kavishdevar.librepods.ui.components.settingsScrollbar
import me.kavishdevar.librepods.ui.components.SettingsLevelSeekBar
import me.kavishdevar.librepods.ui.components.SettingsSwitch
import me.kavishdevar.librepods.ui.components.settingsExtraBottomFade
import me.kavishdevar.librepods.ui.theme.SettingsGroupShape
import me.kavishdevar.librepods.ui.theme.SettingsStyle
import kotlin.math.roundToInt

private val CornerRadiusDp = 26.dp
private val PreviewHeight = 242.dp
private val PreviewBottomGap = 20.dp
private val RowInset = SettingsStyle.RowInset
private val RowHeight = 56.dp
private val FloatingMargin = 10.dp

// The reference labels are TextViews: keep the platform font padding and its line box.
private fun padded(style: TextStyle, size: androidx.compose.ui.unit.TextUnit? = null): TextStyle =
    style.copy(fontSize = size ?: style.fontSize,
        platformStyle = PlatformTextStyle(includeFontPadding = true))
private fun rowTitle(): TextStyle = padded(SettingsStyle.RowTitle)

/** Buds Manager 9.0.10.1724's WidgetSettingActivityUI85, composed from settings-ui. */
@Composable
internal fun WidgetSettingsScreen(
    widgetId: Int,
    draft: WidgetPreferences,
    deviceAddress: MacAddress?,
    devices: List<AppleEntity>,
    onDraft: (WidgetPreferences) -> Unit,
    onDevice: (MacAddress) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    discardRequested: Boolean,
    onDiscardDecision: (save: Boolean, discard: Boolean) -> Unit,
) {
    val page = colorResource(R.color.widget_settings_page)
    val card = colorResource(R.color.widget_settings_card)
    val text = colorResource(R.color.widget_settings_text)
    val accent = colorResource(R.color.widget_settings_accent)
    val divider = colorResource(R.color.widget_settings_divider)
    val subheader = colorResource(R.color.widget_settings_subheader)
    val shape = SettingsGroupShape(CornerRadiusDp)
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val sidePx = SettingsStyle.responsiveMargin(configuration.screenWidthDp, configuration.screenHeightDp)
    val side = with(density) { sidePx.toDp() }
    val scroll = rememberScrollState()
    val window = WindowInsets.systemBars
    val topInset = window.getTop(density)
    val bottomInset = window.getBottom(density)
    val toolbarPx = with(density) { 64.dp.toPx() }.roundToInt()
    val portrait = configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val baseSpacing = with(density) { 140.dp.toPx() }
    // UI85 keeps the body 295 px below the window and its spacer carries both insets.
    val spacer = if (portrait) (baseSpacing + bottomInset - toolbarPx).coerceAtLeast(0f)
    else baseSpacing
    var hole by remember { mutableStateOf(Rect.Zero) }
    var menu by remember { mutableStateOf<MenuRequest?>(null) }
    val radiusPx = with(density) { CornerRadiusDp.toPx() }
    val devicesById = remember(devices, deviceAddress) {
        devices.firstOrNull { it.macAddress == deviceAddress } ?: devices.firstOrNull()
    }

    Box(Modifier.fillMaxSize().drawWithContent {
        if (hole.width > 0f && hole.height > 0f) {
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(RoundRect(hole, CornerRadius(radiusPx, radiusPx)))
            }
            clipPath(path) { drawRect(page) }
        } else drawRect(page)
        drawContent()
    }) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        SettingsScaffold(
            title = stringResource(R.string.widget_settings_title),
            backLabel = stringResource(R.string.back),
            showBackButton = false,
            scrollState = scroll,
            containerColor = Color.Transparent,
            titleOffset = dimensionResource(R.dimen.widget_settings_title_offset),
            compactToolbarTopPadding = 0.dp,
            compactToolbarOffset = 0.dp,
            compactTitleContent = { modifier ->
                WidgetSettingsLabel(stringResource(R.string.widget_settings_title),
                    R.dimen.widget_settings_title_size, text, modifier.fillMaxHeight(), weight = 700)
            },
            keepTitleWhenScrolled = true,
            fixedContent = {
                Box(Modifier.fillMaxWidth().padding(horizontal = side).height(PreviewHeight + PreviewBottomGap)) {
                    Box(Modifier.fillMaxWidth().height(PreviewHeight)
                        .onGloballyPositioned { hole = it.boundsInRoot() }
                        .clip(shape)) {
                        WidgetPreviewHost(widgetId, draft, deviceAddress, Modifier.matchParentSize())
                    }
                }
            },
            viewportFade = {
                Modifier.settingsScrollbar(scroll, sidePx, if (portrait) topInset + toolbarPx else 0)
                    .settingsExtraBottomFade(page, scroll, overhang = portrait, horizontalInset = sidePx)
            },
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = side)) {
                SettingsGroupColumn(spacing = 0.dp) {
                    key(draft.background) {
                    SettingsList(containerColor = card, clipEdgePaint = true) {
                        if (devices.size > 1) item { _, _ ->
                            val selected = devices.indexOfFirst { it.macAddress == deviceAddress }
                            SummaryRow(stringResource(R.string.widget_devices), deviceName(devicesById),
                                text, accent) { headingBounds ->
                                menu = MenuRequest(headingBounds, devices.map(::deviceName),
                                    selected.coerceAtLeast(0)) { onDevice(devices[it].macAddress) }
                            }
                            SettingsDivider(divider)
                        }
                        item { _, _ ->
                            BackgroundRow(draft, text, onDraft)
                        }
                        if (draft.background) item { _, _ ->
                            SettingsDivider(divider)
                            OpacityBlock(draft, text, onDraft)
                            SettingsDivider(divider)
                            SummaryRow(stringResource(R.string.widget_colors), colorLabel(draft.color),
                                text, accent) { headingBounds ->
                                menu = MenuRequest(headingBounds, colorLabels(), draft.color) {
                                    onDraft(draft.copy(color = it))
                                }
                            }
                        }
                    }
                    }
                    if (draft.background &&
                        WidgetPublisher.previewGeometry(LocalContext.current, widgetId).type == WidgetGeometry.MEDIUM) {
                        ShapesSection(draft, subheader, card, onDraft)
                    }
                    Spacer(Modifier.height(with(density) { spacer.toDp() }))
                }
            }
        }
        }
        FloatingActions(onCancel, onSave, card, text, divider,
            Modifier.align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = FloatingMargin))
        menu?.let { request ->
            ChoiceMenu(request, card, text, accent) { menu = null }
        }
        if (discardRequested) {
            me.kavishdevar.librepods.ui.components.SettingsDialog(
                visible = true,
                title = null,
                message = stringResource(R.string.widget_unsaved_changes),
                onDismissRequest = { onDiscardDecision(false, false) },
                presentation = me.kavishdevar.librepods.ui.components.SettingsDialogPresentation.Alert,
                actions = listOf(
                    me.kavishdevar.librepods.ui.components.SettingsDialogAction(
                        stringResource(R.string.widget_dialog_cancel),
                        onClick = { onDiscardDecision(false, false) }),
                    me.kavishdevar.librepods.ui.components.SettingsDialogAction(
                        stringResource(R.string.widget_discard_changes),
                        onClick = { onDiscardDecision(false, true) }),
                    me.kavishdevar.librepods.ui.components.SettingsDialogAction(
                        stringResource(R.string.widget_save),
                        onClick = { onDiscardDecision(true, false) }),
                ),
            ) {}
        }
    }
}

// UI85 uses platform TextViews for these labels. The View text layout preserves the
// platform line metrics and glyph positions while the surrounding rows stay in Compose.
@Composable
private fun WidgetSettingsLabel(label: String, @DimenRes size: Int, color: Color,
    modifier: Modifier = Modifier, weight: Int = 400) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val sizePx = remember(context, configuration, size) { context.resources.getDimension(size) }
    AndroidView(
        modifier = modifier,
        factory = {
            TextView(it).apply {
                gravity = Gravity.CENTER_VERTICAL
                if (size == R.dimen.widget_settings_title_size) {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    isAccessibilityHeading = true
                }
                typeface = Typeface.create(Typeface.create("sec", Typeface.NORMAL), weight, false)
            }
        },
        update = {
            it.text = label
            it.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
            it.setTextColor(color.toArgb())
        },
    )
}

@Composable
private fun SettingsDivider(color: Color) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
        .drawWithContent { drawRect(color); drawContent() })
}

@Composable
private fun BackgroundRow(draft: WidgetPreferences, text: Color, onDraft: (WidgetPreferences) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = RowHeight)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            onDraft(draft.copy(background = !draft.background))
        }
        .padding(horizontal = RowInset), verticalAlignment = Alignment.CenterVertically) {
        WidgetSettingsLabel(stringResource(R.string.widget_background),
            R.dimen.widget_settings_primary_text, text, Modifier.weight(1f))
        Box(Modifier.offset(x = SettingsStyle.SwitchFeedbackInset)) {
            SettingsSwitch(draft.background, { onDraft(draft.copy(background = it)) },
                stringResource(R.string.widget_background), compact = true)
        }
    }
}

@Composable
private fun OpacityBlock(draft: WidgetPreferences, text: Color,
    onDraft: (WidgetPreferences) -> Unit) {
    Column(Modifier.padding(horizontal = RowInset)) {
        Box(Modifier.fillMaxWidth().height(RowHeight), contentAlignment = Alignment.CenterStart) {
            WidgetSettingsLabel(stringResource(R.string.widget_opacity),
                R.dimen.widget_settings_primary_text, text)
        }
        val iconSize = dimensionResource(R.dimen.widget_settings_opacity_icon_size)
        // RelativeLayout's centerVertical truncates the half-pixel above the 21dp seek bar.
        Row(Modifier.fillMaxWidth().height(iconSize),
            verticalAlignment = Alignment.Vertical { child, available -> (available - child) / 2 }) {
            OpacityGlyph(Modifier.size(iconSize))
            SettingsLevelSeekBar(
                value = draft.opacity,
                maximum = 2,
                onValueChange = { onDraft(draft.copy(opacity = it)) },
                contentDescription = stringResource(R.string.widget_opacity),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(11.dp))
    }
}

@Composable
private fun SummaryRow(title: String, summary: String, text: Color, accent: Color,
    onClick: (Rect) -> Unit) {
    var heading by remember { mutableStateOf(Rect.Zero) }
    var summaryHeight by remember { mutableStateOf(0) }
    val rowHeight = with(LocalDensity.current) { RowHeight.roundToPx() }
    Column(Modifier.fillMaxWidth().height(RowHeight)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            // Preserve the popup's centred anchor when the View text stack
            // rounds an odd remainder toward the top.
            val remaining = rowHeight - heading.height.roundToInt() - summaryHeight
            val anchorAdjustment = (remaining / 2f).roundToInt() - remaining / 2
            onClick(heading.translate(Offset(0f, anchorAdjustment.toFloat())))
        }
        .padding(horizontal = RowInset),
        verticalArrangement = WidgetSummaryCenter) {
        WidgetSettingsLabel(title, R.dimen.widget_settings_primary_text, text,
            Modifier.onGloballyPositioned { heading = it.boundsInWindow() })
        WidgetSettingsLabel(summary, R.dimen.widget_settings_secondary_text, accent,
            Modifier.onGloballyPositioned { summaryHeight = it.size.height })
    }
}

// The source is a vertical LinearLayout with CENTER_VERTICAL gravity, whose
// integer division rounds an odd pixel of remaining height toward the top.
private object WidgetSummaryCenter : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var y = (totalSize - sizes.sum()) / 2
        for (index in sizes.indices) {
            outPositions[index] = y
            y += sizes[index]
        }
    }
}

private fun colorLabel(index: Int): String = when (index) {
    1 -> "라이트"
    2 -> "다크"
    else -> "폰 설정 따름"
}

private fun colorLabels(): List<String> = listOf("폰 설정 따름", "라이트", "다크")

private data class MenuRequest(val anchor: Rect, val labels: List<String>, val selected: Int,
    val choose: (Int) -> Unit)

@Composable
private fun ChoiceMenu(request: MenuRequest, card: Color, text: Color, accent: Color,
    onDismiss: () -> Unit) {
    val width = 270.dp
    val rowInset = with(LocalDensity.current) { RowInset.roundToPx() }
    val provider = remember(request.anchor, width, rowInset) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                // in.q anchors the popup's start at the row, not the title's own inset.
                val x = (request.anchor.left.roundToInt() - rowInset)
                    .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                val y = (request.anchor.bottom.roundToInt() - popupContentSize.height).coerceAtLeast(0)
                return IntOffset(x, y)
            }
        }
    }
    Popup(provider, onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        Surface(Modifier.width(width)
            .shadow(with(LocalDensity.current) { 8f.toDp() }, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp)), color = card) {
            Column(Modifier.padding(vertical = 6.dp)) {
                request.labels.forEachIndexed { index, label ->
                    Row(Modifier.fillMaxWidth().height(44.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            onDismiss(); request.choose(index)
                        }
                        .padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = rowTitle().copy(fontWeight = if (index == request.selected)
                            FontWeight.Bold else FontWeight.Normal),
                            color = if (index == request.selected) accent else text, modifier = Modifier.weight(1f),
                            maxLines = 1)
                        if (index == request.selected) CheckMark(accent, Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

private fun deviceName(device: AppleEntity?): String {
    if (device == null) return "AirPods"
    val metadata = device.metadata
    return metadata.name.ifBlank { metadata.modelNumber.ifBlank { "AirPods" } }
}

@Composable
private fun ShapesSection(draft: WidgetPreferences, subheader: Color, card: Color,
    onDraft: (WidgetPreferences) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        WidgetSettingsLabel(stringResource(R.string.widget_shape),
            R.dimen.widget_settings_subheader_text, subheader,
            Modifier.padding(start = RowInset,
                top = dimensionResource(R.dimen.widget_settings_subheader_padding_top),
                bottom = dimensionResource(R.dimen.widget_settings_subheader_padding_bottom)),
            weight = 600)
        Surface(Modifier.fillMaxWidth().height(160.dp), shape = SettingsGroupShape(CornerRadiusDp), color = card) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                    thumbnails.forEachIndexed { index, thumbnail ->
                        if (index > 0) Spacer(Modifier.width(12.dp))
                        ShapeThumbnail(thumbnail, draft.shape, Modifier.width(58.dp).height(68.dp)) {
                            onDraft(draft.copy(shape = thumbnail.shape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeThumbnail(thumbnail: WidgetShapeThumbnail, selectedShape: Int, modifier: Modifier,
    onClick: () -> Unit) {
    val selected = thumbnail.shape == selectedShape
    val fill = colorResource(R.color.widget_settings_shape)
    val tint = colorResource(R.color.widget_settings_shape_selected)
    val check = colorResource(R.color.widget_settings_shape_check)
    // UI85 applies ImageView's source-atop color filter before rasterizing the thumbnail.
    val filter = if (selected) remember(tint) { ColorFilter.tint(tint, BlendMode.SrcAtop) } else null
    Box(modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)) {
        Canvas(Modifier.matchParentSize()) {
            val unit = size.width / 58f
            val radii = thumbnail.corners.map { it * unit }
            val path = if (thumbnail.smooth) {
                WidgetSurface.smoothPath(size.width, size.height, radii).asComposePath()
            } else {
                Path().apply {
                    addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height),
                        CornerRadius(radii[0]), CornerRadius(radii[1]), CornerRadius(radii[2]), CornerRadius(radii[3])))
                }
            }
            drawPath(path, fill, colorFilter = filter)
            if (selected) {
                val cw = 25 * unit
                val ch = 26 * unit
                val ox = (size.width - cw) / 2f
                val oy = (size.height - ch) / 2f
                val sx = cw / 24f
                val sy = ch / 24f
                val mark = Path().apply {
                    moveTo(ox + 20.75f * sx, oy + 6.791f * sy)
                    lineTo(ox + 10.282f * sx, oy + 19.099f * sy)
                    lineTo(ox + 3.25f * sx, oy + 10.832f * sy)
                }
                drawPath(mark, check, style = Stroke(width = 1.5f * sx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun CheckMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(20.75f * sx, 6.791f * sy)
            lineTo(10.282f * sx, 19.099f * sy)
            lineTo(3.25f * sx, 10.832f * sy)
        }
        drawPath(path, color, style = Stroke(width = 1.5f * sx,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** Locally drawn checkerboard disc at the source icon's 32-unit proportions. */
@Composable
private fun OpacityGlyph(modifier: Modifier) {
    val outline = colorResource(R.color.widget_settings_opacity_outline)
    val light = colorResource(R.color.widget_settings_opacity_light)
    val dark = colorResource(R.color.widget_settings_opacity_dark)
    Canvas(modifier) {
        val unit = size.width / 32f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = 10.5f * unit
        val cell = 5.5f * unit
        val clip = Path().apply { addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius)) }
        clipPath(clip) {
            for (i in -2 until 2) for (j in -2 until 2) {
                drawRect(if ((i + j) % 2 == 0) dark else light,
                    topLeft = Offset(cx + i * cell, cy + j * cell),
                    size = Size(cell, cell))
            }
        }
        drawCircle(outline, radius = radius, center = Offset(cx, cy), style = Stroke(width = unit))
    }
}

@Composable
private fun FloatingActions(onCancel: () -> Unit, onSave: () -> Unit, card: Color, text: Color,
    divider: Color, modifier: Modifier) {
    val bg = colorResource(R.color.widget_settings_floating)
    val floatingDivider = colorResource(R.color.widget_settings_floating_divider)
    Surface(modifier, shape = RoundedCornerShape(percent = 50), color = bg,
        shadowElevation = 4.dp) {
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FloatingButton(stringResource(R.string.widget_cancel), text, onCancel)
            Box(Modifier.width(1.dp).height(16.dp).padding(vertical = 0.dp)
                .drawWithContent { drawRect(floatingDivider); drawContent() })
            FloatingButton(stringResource(R.string.widget_save), text, onSave)
        }
    }
}

@Composable
private fun FloatingButton(label: String, text: Color, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 40.dp).widthIn(min = 90.5.dp)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
        .padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        Text(label, style = padded(SettingsStyle.RowTitle, 17.sp).copy(fontWeight = FontWeight.SemiBold),
            color = text, maxLines = 1,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp))
    }
}

@Composable
private fun WidgetPreviewHost(widgetId: Int, draft: WidgetPreferences, address: MacAddress?, modifier: Modifier) {
    val context = LocalContext.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.onGloballyPositioned { size = it.size }) {
        AndroidView(factory = { FrameLayout(it) }, modifier = Modifier.fillMaxSize(), update = { host ->
            if (size.width <= 0 || size.height <= 0) return@AndroidView
            refreshPreview(context, host, widgetId, draft, address, size.width, size.height)
        })
    }
}

private fun refreshPreview(context: Context, host: FrameLayout, widgetId: Int,
    draft: WidgetPreferences, address: MacAddress?, widthPx: Int, heightPx: Int) {
    val density = host.resources.displayMetrics.density
    val source = WidgetPublisher.previewGeometry(context, widgetId)
    val fit = minOf(1f, widthPx / density / source.width, heightPx / density / source.height)
    val width = (source.width * fit * density).roundToInt()
    val height = (source.height * fit * density).roundToInt()
    val views = WidgetPublisher.preview(context, widgetId, draft, source.width * fit, source.height * fit, address)
    host.removeAllViews()
    val view = views.apply(context, host)
    WidgetSurface.applyPreviewOutline(view, AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId),
        source, draft.shape, fit)
    fun disable(node: View) {
        node.setOnClickListener(null); node.isClickable = false; node.isFocusable = false
        if (node is ViewGroup) for (i in 0 until node.childCount) disable(node.getChildAt(i))
    }
    disable(view)
    host.addView(view, FrameLayout.LayoutParams(width, height, android.view.Gravity.CENTER))
}

internal data class WidgetShapeThumbnail(val shape: Int, val corners: List<Float>, val smooth: Boolean)

private val thumbnails = listOf(
    WidgetShapeThumbnail(0, listOf(10f, 10f, 10f, 10f), smooth = true),
    WidgetShapeThumbnail(2, listOf(14f, 5f, 14f, 5f), smooth = false),
    WidgetShapeThumbnail(1, listOf(5f, 14f, 5f, 14f), smooth = false),
    WidgetShapeThumbnail(4, listOf(14f, 5f, 14f, 14f), smooth = false),
    WidgetShapeThumbnail(3, listOf(5f, 14f, 14f, 14f), smooth = true),
)
