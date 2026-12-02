package me.kavishdevar.librepods.presentation.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.database.apple.AppleEntity
import me.kavishdevar.librepods.ui.components.SettingsGroupColumn
import me.kavishdevar.librepods.ui.components.SettingsActionPill
import me.kavishdevar.librepods.ui.components.SettingsActionPillBottomCenter
import me.kavishdevar.librepods.ui.components.SettingsChoicePopup
import me.kavishdevar.librepods.ui.components.rememberSettingsChoicePopupState
import me.kavishdevar.librepods.ui.components.SettingsDialogAction
import me.kavishdevar.librepods.ui.components.SettingsThumbnailRecoil
import me.kavishdevar.librepods.ui.components.SettingsNativeAlert
import me.kavishdevar.librepods.ui.components.SettingsPlatformScrollBody
import me.kavishdevar.librepods.ui.components.SettingsPlatformScrollState
import me.kavishdevar.librepods.ui.components.SettingsPlatformLabel
import me.kavishdevar.librepods.ui.components.SettingsPreviewFrame
import me.kavishdevar.librepods.ui.components.SettingsPressBackground
import me.kavishdevar.librepods.ui.components.SettingsScaffold
import me.kavishdevar.librepods.ui.components.rememberSettingsViewFling
import me.kavishdevar.librepods.ui.components.settingsScrollbar
import me.kavishdevar.librepods.ui.components.SettingsLandscapeToolbar
import me.kavishdevar.librepods.ui.components.rememberSettingsSplitAppBar
import me.kavishdevar.librepods.ui.components.SettingsLevelSeekBar
import me.kavishdevar.librepods.ui.components.SettingsSwitch
import me.kavishdevar.librepods.ui.components.SettingsViewSwitch
import me.kavishdevar.librepods.ui.components.settingsExtraBottomFade
import me.kavishdevar.librepods.ui.components.settingsSplitTopFade
import me.kavishdevar.librepods.ui.theme.SettingsGroupShape
import me.kavishdevar.librepods.ui.theme.SettingsStyle
import kotlin.math.roundToInt

private val CornerRadiusDp = 26.dp
private val PreviewHeight = 242.dp
private val PreviewBottomGap = 20.dp
private val RowInset = SettingsStyle.RowInset
private val RowHeight = 56.dp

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
    val previewPaneWidth = if (portrait) null else {
        val direction = LocalLayoutDirection.current
        val safe = WindowInsets.safeDrawing
        val usableWidth = LocalWindowInfo.current.containerSize.width -
            safe.getLeft(density, direction) - safe.getRight(density, direction) - 2 * sidePx
        // UI85's landscape layout sizes the preview before giving the rest to the options.
        val fraction = if (configuration.smallestScreenWidthDp >= 600) .38f else .505f
        with(density) { ((usableWidth * fraction).toInt() + sidePx).toDp() - 10.dp }
    }
    val baseSpacing = with(density) { 140.dp.toPx() }
    // UI85 keeps the body 295 px below the window and its spacer carries both insets.
    val spacer = if (portrait) (baseSpacing + bottomInset - toolbarPx).coerceAtLeast(0f)
    else 0f
    val landscapeToolbarHeight = if (configuration.screenHeightDp >= 442) 64.dp else 56.dp
    val landscapePaneStart = if (configuration.smallestScreenWidthDp >= 600) 24.dp else 20.dp
    val splitAppBar = if (portrait) null else with(density) {
        rememberSettingsSplitAppBar(
            height = landscapeToolbarHeight,
            bottomMargin = maxOf(16.dp, bottomInset.toDp()),
            previewMinimumTop = maxOf(20.dp, topInset.toDp()),
        )
    }
    // The portrait NestedScrollView extends below the window by the app bar section.
    val scrollOverhang = if (portrait) with(density) { (topInset + toolbarPx).toDp() } else 0.dp
    val viewScroll = remember { SettingsPlatformScrollState() }
    var hole by remember { mutableStateOf(Rect.Zero) }
    var menu by remember { mutableStateOf<MenuRequest?>(null) }
    val colourPopup = rememberSettingsChoicePopupState()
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
            scrollFling = rememberSettingsViewFling(),
            splitAppBar = splitAppBar,
            scrollBody = if (portrait) { content ->
                SettingsPlatformScrollBody(viewScroll, page, side, scrollOverhang, content)
            } else null,
            containerColor = Color.Transparent,
            titleOffset = if (portrait) dimensionResource(R.dimen.widget_settings_title_offset) else 0.dp,
            compactToolbarHeight = landscapeToolbarHeight.takeUnless { portrait },
            compactToolbarInsets = if (portrait) null else WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            compactToolbarTopPadding = 0.dp,
            compactToolbarOffset = 0.dp,
            compactTitleContent = { modifier ->
                if (portrait) {
                    SettingsPlatformLabel(stringResource(R.string.widget_settings_title),
                        R.dimen.widget_settings_title_size, text, modifier.fillMaxHeight(),
                        weight = 700, singleLine = true, heading = true)
                }
            },
            keepTitleWhenScrolled = true,
            fixedContentWidth = previewPaneWidth,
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
                if (portrait) Modifier.settingsScrollbar(viewScroll, sidePx, topInset + toolbarPx, useViewFadeClock = true)
                else {
                    val appBar = checkNotNull(splitAppBar)
                    val visibleOverhang = with(density) {
                        (appBar.bottom - maxOf(16.dp.roundToPx(), bottomInset))
                            .coerceAtLeast(0).toDp()
                    }
                    // The scroll canvas starts after the pane margin. Its shader and scrollbar
                    // use that local origin, just as the native NestedScrollView does.
                    Modifier.padding(start = landscapePaneStart, end = side)
                        // sec_widget_settings_right_layout_padding_end is -10dp.
                        .settingsScrollbar(scroll, with(density) { -10.dp.roundToPx() },
                            useViewFadeClock = true, onOpacityChange = appBar::onPaneOverlayChanged)
                        .settingsExtraBottomFade(page, scroll, overhang = visibleOverhang > 0.dp,
                            useViewDrawPath = true, bottomOverhang = visibleOverhang)
                        .settingsSplitTopFade(page, scroll, appBar)
                }
            },
        ) {
            Column(Modifier.fillMaxWidth()) {
                SettingsGroupColumn(spacing = 0.dp) {
                    Column(Modifier.fillMaxWidth().widgetCardSurface(card, page)) {
                        if (devices.size > 1) {
                            val selected = devices.indexOfFirst { it.macAddress == deviceAddress }
                            SummaryRow(stringResource(R.string.widget_devices), deviceName(devicesById),
                                text, accent) { headingBounds, _, _ ->
                                menu = MenuRequest(headingBounds, devices.map(::deviceName),
                                    selected.coerceAtLeast(0)) { onDevice(devices[it].macAddress) }
                            }
                            SettingsDivider(divider)
                        }
                        BackgroundRow(draft, text, onDraft)
                        if (draft.background) {
                            SettingsDivider(divider)
                            OpacityBlock(draft, text, onDraft)
                            SettingsDivider(divider)
                            SummaryRow(stringResource(R.string.widget_colors), colorLabel(draft.color),
                                text, accent, animatePopup = true) { headingBounds, headingView, summaryView ->
                                menu = MenuRequest(headingBounds, colorLabels(), draft.color, headingView) {
                                    summaryView?.text = colorLabel(it)
                                    onDraft(draft.copy(color = it))
                                }
                            }
                        }
                    }
                    if (draft.background &&
                        WidgetPublisher.previewGeometry(LocalContext.current, widgetId).type == WidgetGeometry.MEDIUM) {
                        ShapesSection(draft, subheader, card, page, onDraft)
                    }
                    Spacer(Modifier.height(with(density) { spacer.toDp() } + scrollOverhang))
                }
            }
        }
        }
        if (splitAppBar == null) {
            SettingsActionPill(
                startLabel = stringResource(R.string.widget_cancel),
                endLabel = stringResource(R.string.widget_save),
                onStart = onCancel,
                onEnd = onSave,
                textColor = text,
                recoil = true,
                modifier = Modifier.align(SettingsActionPillBottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = dimensionResource(R.dimen.widget_settings_floating_margin_bottom)),
            )
        } else {
            SettingsLandscapeToolbar(
                title = stringResource(R.string.widget_settings_title),
                cancelLabel = stringResource(R.string.widget_cancel),
                saveLabel = stringResource(R.string.widget_save),
                onCancel = onCancel,
                onSave = onSave,
                appBar = splitAppBar,
                scroll = scroll,
                textColor = text,
                dark = configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES,
                height = landscapeToolbarHeight,
            )
        }
        menu?.let { request ->
            SettingsChoicePopup(
                anchor = request.anchor,
                anchorInset = RowInset,
                labels = request.labels,
                selected = request.selected,
                containerColor = card,
                textColor = text,
                accentColor = accent,
                pressedColor = colorResource(R.color.widget_settings_pressed),
                onChoose = request.choose,
                onDismiss = { menu = null },
                dropDownAnchor = request.dropDownAnchor,
                state = colourPopup.takeIf { request.dropDownAnchor != null },
                selectBeforeDismiss = request.dropDownAnchor != null,
            )
        }
        if (discardRequested) {
            SettingsNativeAlert(
                animateWindow = true,
                actionRecoil = true,
                bodyTopPadding = dimensionResource(R.dimen.widget_settings_discard_top_padding),
                message = stringResource(R.string.widget_unsaved_changes),
                onDismissRequest = { onDiscardDecision(false, false) },
                actions = listOf(
                    SettingsDialogAction(
                        stringResource(R.string.widget_dialog_cancel),
                        onClick = { onDiscardDecision(false, false) }),
                    SettingsDialogAction(
                        stringResource(R.string.widget_discard_changes),
                        onClick = { onDiscardDecision(false, true) }),
                    SettingsDialogAction(
                        stringResource(R.string.widget_save),
                        onClick = { onDiscardDecision(true, false) }),
                ),
            )
        }
    }
}

@Composable
private fun SettingsDivider(color: Color) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
        .drawWithContent { drawRect(color); drawContent() })
}

@Composable
private fun BackgroundRow(draft: WidgetPreferences, text: Color, onDraft: (WidgetPreferences) -> Unit) {
    val press = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxWidth().clickable(interactionSource = press, indication = null) {
        onDraft(draft.copy(background = !draft.background))
    }) {
        WidgetRowPress(press, Modifier.matchParentSize())
        Row(Modifier.fillMaxWidth().heightIn(min = RowHeight).padding(horizontal = RowInset),
            verticalAlignment = Alignment.CenterVertically) {
            SettingsPlatformLabel(stringResource(R.string.widget_background),
                R.dimen.widget_settings_primary_text, text, Modifier.weight(1f))
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            val selector = remember(context, configuration) {
                val night = configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
                loadManagerWidgetDrawable(context,
                    if (night == android.content.res.Configuration.UI_MODE_NIGHT_YES)
                        "sesl_switch_thumb_selector_dark" else "sesl_switch_thumb_selector_light",
                    themed = true)
            }
            val description = stringResource(R.string.widget_background)
            if (selector != null) {
                SettingsViewSwitch(draft.background, { onDraft(draft.copy(background = it)) }, description, selector)
            } else {
                Box(Modifier.offset(x = SettingsStyle.SwitchFeedbackInset)) {
                    SettingsSwitch(draft.background, { onDraft(draft.copy(background = it)) },
                        description, compact = true, viewThumb = true)
                }
            }
        }
    }
}

@Composable
private fun OpacityBlock(draft: WidgetPreferences, text: Color,
    onDraft: (WidgetPreferences) -> Unit) {
    Column(Modifier.padding(horizontal = RowInset)) {
        Box(Modifier.fillMaxWidth().height(RowHeight), contentAlignment = Alignment.CenterStart) {
            SettingsPlatformLabel(stringResource(R.string.widget_opacity),
                R.dimen.widget_settings_primary_text, text)
        }
        val iconSize = dimensionResource(R.dimen.widget_settings_opacity_icon_size)
        // RelativeLayout's centerVertical truncates the half-pixel above the 21dp seek bar.
        Row(Modifier.fillMaxWidth().height(iconSize),
            verticalAlignment = Alignment.Vertical { child, available -> (available - child) / 2 }) {
            WidgetOpacityGlyph(Modifier.size(iconSize))
            SettingsLevelSeekBar(
                value = draft.opacity,
                maximum = 2,
                onValueChange = { onDraft(draft.copy(opacity = it)) },
                contentDescription = stringResource(R.string.widget_opacity),
                modifier = Modifier.weight(1f),
                viewLevelTouch = true,
            )
        }
        Spacer(Modifier.height(11.dp))
    }
}

@Composable
private fun SummaryRow(title: String, summary: String, text: Color, accent: Color,
    animatePopup: Boolean = false,
    onClick: (Rect, View?, TextView?) -> Unit) {
    var heading by remember { mutableStateOf(Rect.Zero) }
    var headingView by remember { mutableStateOf<View?>(null) }
    var summaryView by remember { mutableStateOf<TextView?>(null) }
    var summaryHeight by remember { mutableStateOf(0) }
    val rowHeight = with(LocalDensity.current) { RowHeight.roundToPx() }
    val press = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxWidth().height(RowHeight)
        .clickable(interactionSource = press, indication = null) {
            // Preserve the popup's centred anchor when the View text stack
            // rounds an odd remainder toward the top.
            val remaining = rowHeight - heading.height.roundToInt() - summaryHeight
            val anchorAdjustment = (remaining / 2f).roundToInt() - remaining / 2
            onClick(heading.translate(Offset(0f, anchorAdjustment.toFloat())), headingView, summaryView)
        }
    ) {
        if (animatePopup) WidgetRowPress(press, Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().padding(horizontal = RowInset), verticalArrangement = WidgetSummaryCenter) {
            SettingsPlatformLabel(title, R.dimen.widget_settings_primary_text, text,
                Modifier.onGloballyPositioned { heading = it.boundsInWindow() },
                onViewReady = if (animatePopup) { view -> headingView = view } else null)
            SettingsPlatformLabel(summary, R.dimen.widget_settings_secondary_text, accent,
                Modifier.onGloballyPositioned { summaryHeight = it.size.height },
                onViewReady = if (animatePopup) { view -> summaryView = view as TextView } else null)
        }
    }
}

@Composable
private fun WidgetRowPress(interactionSource: MutableInteractionSource, modifier: Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val drawable = remember(context, configuration) {
        loadManagerWidgetDrawable(context, "sec_list_shape", themed = true)
    }
    if (drawable != null) SettingsPressBackground(drawable, interactionSource, modifier)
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
    val dropDownAnchor: View? = null, val choose: (Int) -> Unit)

private fun deviceName(device: AppleEntity?): String {
    if (device == null) return "AirPods"
    val metadata = device.metadata
    return metadata.name.ifBlank { metadata.modelNumber.ifBlank { "AirPods" } }
}

@Composable
private fun ShapesSection(draft: WidgetPreferences, subheader: Color, card: Color, page: Color,
    onDraft: (WidgetPreferences) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        SettingsPlatformLabel(stringResource(R.string.widget_shape),
            R.dimen.widget_settings_subheader_text, subheader,
            Modifier.padding(start = RowInset,
                top = dimensionResource(R.dimen.widget_settings_subheader_padding_top),
                bottom = dimensionResource(R.dimen.widget_settings_subheader_padding_bottom)),
            weight = 600)
        Box(Modifier.fillMaxWidth().height(160.dp).widgetCardSurface(card, page),
            contentAlignment = Alignment.CenterStart) {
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

@Composable
private fun ShapeThumbnail(thumbnail: WidgetShapeThumbnail, selectedShape: Int, modifier: Modifier,
    onClick: () -> Unit) {
    val selected = thumbnail.shape == selectedShape
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val outline = remember(context, configuration, thumbnail.outline) {
        requireNotNull(context.getDrawable(thumbnail.outline)).mutate()
    }
    val tint = colorResource(R.color.widget_settings_shape_selected)
    val check = colorResource(R.color.widget_settings_shape_check)
    val density = LocalDensity.current
    val checkWidth = with(density) { dimensionResource(R.dimen.widget_settings_shape_check_width).roundToPx() }
    val checkHeight = with(density) { dimensionResource(R.dimen.widget_settings_shape_check_height).roundToPx() }
    val mark = if (selected) remember(checkWidth, checkHeight, check) {
        rasterWidgetShapeCheck(checkWidth, checkHeight, check.toArgb()).asImageBitmap()
    } else null
    val filter = if (selected) remember(tint) {
        PorterDuffColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_ATOP)
    } else null
    Box(modifier) {
        SettingsThumbnailRecoil(outline, Modifier.matchParentSize(), filter, onClick)
        if (mark != null) {
            Spacer(Modifier.matchParentSize().drawWithCache {
                // FrameLayout centers the check ImageView with integer margins.
                val x = (size.width.toInt() - checkWidth) / 2
                val y = (size.height.toInt() - checkHeight) / 2
                onDrawBehind { drawImage(mark, topLeft = Offset(x.toFloat(), y.toFloat())) }
            })
        }
    }
}

@Composable
private fun WidgetPreviewHost(widgetId: Int, draft: WidgetPreferences, address: MacAddress?, modifier: Modifier) {
    val context = LocalContext.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.onGloballyPositioned { size = it.size }) {
        SettingsPreviewFrame(Modifier.fillMaxSize()) { host ->
            if (size.width > 0 && size.height > 0) {
                refreshPreview(context, host, widgetId, draft, address, size.width, size.height)
            }
        }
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

private data class WidgetShapeThumbnail(val shape: Int, @DrawableRes val outline: Int)

private val thumbnails = listOf(
    WidgetShapeThumbnail(0, R.drawable.lp_widget_thumb_default),
    WidgetShapeThumbnail(2, R.drawable.lp_widget_thumb_leaf_left),
    WidgetShapeThumbnail(1, R.drawable.lp_widget_thumb_leaf_right),
    WidgetShapeThumbnail(4, R.drawable.lp_widget_thumb_balloon_right),
    WidgetShapeThumbnail(3, R.drawable.lp_widget_thumb_balloon_left),
)
