package dev.m3.calculator.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.ui.AppMode
import dev.m3.calculator.ui.CalcUiState
import dev.m3.calculator.ui.CalcViewModel
import dev.m3.calculator.ui.components.CalcSwitch
import dev.m3.calculator.ui.components.CircularCalcKey
import dev.m3.calculator.ui.theme.JakartaUiFont
import dev.m3.calculator.ui.theme.LocalCalcPalette
import dev.m3.calculator.ui.theme.OutfitDisplayFont
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun CalculatorScreen(
    ui: CalcUiState,
    prefs: UserPrefs,
    vm: CalcViewModel,
    onToast: (String) -> Unit,
    onLaunchFloating: () -> Unit
) {
    val pal = LocalCalcPalette.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val sciOpen = ui.mode == AppMode.SCIENTIFIC

    var menuOpen by remember { mutableStateOf(false) }

    // Check clipboard ONLY on ON_RESUME (zero Binder IPC jank during typing!)
    var pasteCandidate by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                pasteCandidate = try {
                    NumberFormatter.sanitizePaste(clipboard.getText()?.text)
                } catch (_: Throwable) { null }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Radial AC clear animation (draw-phase only)
    val clearRadius = remember { Animatable(0f) }
    LaunchedEffect(ui.clearAnimSeq) {
        if (ui.clearAnimSeq > 0 && !prefs.reduceMotion) {
            clearRadius.snapTo(0f)
            clearRadius.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
            clearRadius.snapTo(0f)
        }
    }

    // GPU-only result pop animation on "=" (zero text relayout!)
    val evalPop = remember { Animatable(1f) }
    LaunchedEffect(ui.evalAnimSeq) {
        if (ui.evalAnimSeq > 0 && !prefs.reduceMotion) {
            evalPop.snapTo(0.88f)
            evalPop.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }
    }

    val fontScale = LocalConfiguration.current.fontScale.coerceIn(0.88f, 1.22f)
    val density = LocalDensity.current
    val clampedSp: (Float) -> androidx.compose.ui.unit.TextUnit = remember(fontScale, density) {
        { dpValue: Float -> with(density) { (dpValue * fontScale).dp.toSp() } }
    }

    val displayShape = remember { RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.appBg)
    ) {
        // === ROUNDED-BOTTOM DISPLAY CARD ===
        val topPad = safeInsets.calculateTopPadding()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = displayShape,
            color = pal.displayBg
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val r = clearRadius.value
                        if (r > 0f) {
                            val maxR = hypot(size.width, size.height)
                            drawCircle(
                                color = pal.accent.copy(alpha = (1f - r) * 0.22f),
                                radius = maxR * r,
                                center = Offset(size.width * 0.22f, size.height * 0.88f)
                            )
                        }
                    }
                    .pointerInput(prefs.hapticsEnabled) {
                        var dxSum = 0f
                        var dySum = 0f
                        var fired = false
                        detectDragGestures(
                            onDragStart = { dxSum = 0f; dySum = 0f; fired = false },
                            onDrag = { _, drag ->
                                if (fired) return@detectDragGestures
                                dxSum += drag.x
                                dySum += drag.y
                                if (dySum > 88f && dySum > abs(dxSum) * 1.4f) {
                                    fired = true
                                    vm.setHistorySheetVisible(true)
                                } else if (dxSum < -80f && abs(dxSum) > abs(dySum) * 1.4f) {
                                    fired = true
                                    if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.backspace()
                                }
                            }
                        )
                    }
                    .padding(
                        start = 18.dp,
                        end = 22.dp, // Safe right margin so "0 |" never clips!
                        top = topPad + 6.dp,
                        bottom = 8.dp
                    )
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // --- Top Bar: Modes left | optional M | History + Overflow right ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { vm.setModeSheetVisible(true) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "Switch mode",
                                tint = pal.primaryText,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (kotlin.math.abs(prefs.memoryValue) > 1e-12) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.surfaceChip)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "M",
                                    fontFamily = JakartaUiFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = pal.accentInk
                                )
                            }
                        }

                        IconButton(
                            onClick = { vm.setHistorySheetVisible(true) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "History",
                                tint = pal.primaryText,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More options",
                                    tint = pal.primaryText,
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                shape = RoundedCornerShape(22.dp),
                                containerColor = pal.displayBg,
                                tonalElevation = 8.dp,
                                shadowElevation = 12.dp,
                                border = BorderStroke(1.dp, pal.borderSubtle),
                                modifier = Modifier.width(268.dp)
                            ) {
                                OverflowRow(
                                    icon = Icons.Rounded.Tune,
                                    label = "Theme & Settings",
                                    trailing = {
                                        Icon(
                                            Icons.Rounded.ChevronRight,
                                            null,
                                            tint = pal.mutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        vm.setSettingsSheetVisible(true)
                                    }
                                )
                                OverflowRow(
                                    icon = Icons.Rounded.FormatListNumbered,
                                    label = "Number Format",
                                    trailing = {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(pal.accent)
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (prefs.numberFormat == NumberFormatter.FORMAT_INDIAN) "IN" else "INTL",
                                                fontFamily = JakartaUiFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = pal.accentText
                                            )
                                        }
                                    },
                                    onClick = {
                                        val next = if (prefs.numberFormat == NumberFormatter.FORMAT_INDIAN)
                                            NumberFormatter.FORMAT_INTERNATIONAL else NumberFormatter.FORMAT_INDIAN
                                        vm.setNumberFormat(next)
                                        onToast(
                                            if (next == NumberFormatter.FORMAT_INDIAN) "Indian grouping (12,34,567)"
                                            else "International (1,234,567)"
                                        )
                                    }
                                )
                                OverflowRow(
                                    icon = Icons.Rounded.Memory,
                                    label = "Memory Bar",
                                    trailing = {
                                        CalcSwitch(
                                            checked = prefs.showMemoryRow,
                                            onCheckedChange = { vm.setMemoryRow(it) },
                                            compact = true
                                        )
                                    },
                                    onClick = { vm.setMemoryRow(!prefs.showMemoryRow) }
                                )
                                OverflowRow(
                                    icon = Icons.Rounded.WbSunny,
                                    label = "Keep Screen Awake",
                                    trailing = {
                                        CalcSwitch(
                                            checked = prefs.keepScreenAwake,
                                            onCheckedChange = {
                                                vm.setKeepAwake(it)
                                                onToast(if (it) "Screen will stay awake" else "Default screen timeout")
                                            },
                                            compact = true
                                        )
                                    },
                                    onClick = { vm.setKeepAwake(!prefs.keepScreenAwake) }
                                )
                                OverflowRow(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    label = "Floating Mini-Calc",
                                    trailing = {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.OpenInNew,
                                            null,
                                            tint = pal.mutedText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onLaunchFloating()
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // --- Smart Paste Pill (appears cleanly if clipboard has a number/expression) ---
                    AnimatedVisibility(
                        visible = pasteCandidate != null && ui.rawExpr.isEmpty(),
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Surface(
                            onClick = {
                                pasteCandidate?.let {
                                    vm.pasteSanitized(it)
                                    onToast("Pasted $it")
                                }
                            },
                            shape = CircleShape,
                            color = pal.surfaceChip,
                            border = BorderStroke(1.dp, pal.borderSubtle),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = pal.accentInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Paste ${pasteCandidate.orEmpty().take(12)}",
                                    fontFamily = JakartaUiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = pal.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // --- Primary Expression Display / Non-Clipping Empty "0 |" ---
                    val hScroll = rememberScrollState()
                    LaunchedEffect(ui.rawExpr) {
                        hScroll.scrollTo(hScroll.maxValue)
                    }

                    val copyAction = {
                        val text = ui.liveResultFormatted.ifEmpty { ui.rawExpr }
                        if (text.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(text))
                            if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToast("Copied: $text")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp)
                            .pointerInput(ui.rawExpr, ui.liveResultFormatted) {
                                detectTapGestures(onLongPress = { copyAction() })
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (ui.rawExpr.isEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "0",
                                    style = TextStyle(
                                        fontFamily = OutfitDisplayFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = clampedSp(60f),
                                        fontFeatureSettings = "tnum",
                                        letterSpacing = (-1.2).sp,
                                        color = pal.primaryText
                                    ),
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(5.dp))
                                BlinkingCursor(color = pal.accent, height = 46.dp, reduceMotion = prefs.reduceMotion)
                            }
                        } else {
                            val fmtExpr = remember(ui.rawExpr, prefs.numberFormat) {
                                NumberFormatter.formatExpression(ui.rawExpr, prefs.numberFormat)
                            }
                            val len = fmtExpr.length
                            val baseEDp = when {
                                len <= 7 -> 54f
                                len <= 10 -> 44f
                                len <= 14 -> 36f
                                len <= 19 -> 30f
                                else -> 24f
                            }
                            Row(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = evalPop.value
                                        scaleY = evalPop.value
                                        transformOrigin = TransformOrigin(1f, 0.5f)
                                    }
                                    .horizontalScroll(hScroll),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = fmtExpr,
                                    style = TextStyle(
                                        fontFamily = OutfitDisplayFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = clampedSp(baseEDp),
                                        fontFeatureSettings = "tnum",
                                        letterSpacing = (-0.8).sp,
                                        color = pal.primaryText
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height((baseEDp * 0.78f).dp)
                                        .alpha(0.75f)
                                        .clip(CircleShape)
                                        .background(pal.accent)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // --- Live Preview / Result / Inline Error ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .padding(end = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (ui.errorMessage != null) {
                            Text(
                                text = ui.errorMessage,
                                fontFamily = JakartaUiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = clampedSp(16f),
                                color = pal.danger,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (ui.liveResultFormatted.isNotEmpty() && !ui.justEvaluated) {
                            IconButton(
                                onClick = copyAction,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy result",
                                    tint = pal.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "= ${ui.liveResultFormatted}",
                                style = TextStyle(
                                    fontFamily = OutfitDisplayFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = clampedSp(26f),
                                    fontFeatureSettings = "tnum",
                                    color = pal.mutedText
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    // --- Bottom Pull-Down Handle Pill ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { vm.setHistorySheetVisible(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.5.dp)
                                .alpha(0.42f)
                                .clip(CircleShape)
                                .background(pal.mutedText)
                        )
                    }
                }
            }
        }

        // === OPTIONAL MEMORY BAR ===
        AnimatedVisibility(visible = prefs.showMemoryRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SciPill("MC", false, Modifier.weight(1f)) { vm.memoryClear(); onToast("Memory cleared") }
                SciPill("MR", false, Modifier.weight(1f)) { vm.memoryRecall() }
                SciPill("M+", false, Modifier.weight(1f)) { vm.memoryAdd(1); onToast("Added to memory") }
                SciPill("M−", false, Modifier.weight(1f)) { vm.memoryAdd(-1); onToast("Subtracted from memory") }
            }
        }

        // === DEDICATED SCIENTIFIC MODE PANEL (2×6 compact pills, no duplicate parens) ===
        AnimatedVisibility(visible = sciOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SciPill(if (prefs.degrees) "DEG" else "RAD", !prefs.degrees, Modifier.weight(1f)) { vm.toggleDegrees() }
                    SciPill(if (ui.invMode) "x²" else "√", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "^2" else "\u221a(", clearAfterEval = !ui.invMode)
                    }
                    SciPill("π", false, Modifier.weight(1f)) { vm.insertToken("\u03c0") }
                    SciPill("e", false, Modifier.weight(1f)) { vm.insertToken("e") }
                    SciPill("^", false, Modifier.weight(1f)) { vm.insertOperator("^") }
                    SciPill("INV", ui.invMode, Modifier.weight(1f)) { vm.toggleInv() }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SciPill(if (ui.invMode) "sin⁻¹" else "sin", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "sin\u207b\u00b9(" else "sin(")
                    }
                    SciPill(if (ui.invMode) "cos⁻¹" else "cos", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "cos\u207b\u00b9(" else "cos(")
                    }
                    SciPill(if (ui.invMode) "tan⁻¹" else "tan", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "tan\u207b\u00b9(" else "tan(")
                    }
                    SciPill(if (ui.invMode) "10ˣ" else "log", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "10^(" else "log(")
                    }
                    SciPill(if (ui.invMode) "eˣ" else "ln", false, Modifier.weight(1f)) {
                        vm.insertToken(if (ui.invMode) "e^(" else "ln(")
                    }
                    SciPill("x!", false, Modifier.weight(1f)) { vm.insertPostfix("!") }
                }
            }
        }

        // === 100% FULL-ROUND 1:1 RESPONSIVE 4×5 CIRCULAR KEYPAD ===
        val botPad = safeInsets.calculateBottomPadding()
        val config = LocalConfiguration.current
        val isLandscape = config.screenWidthDp > config.screenHeightDp
        val isTablet = min(config.screenWidthDp.dp, config.screenHeightDp.dp) >= 560.dp
        val targetFrac = if (sciOpen) 0.56f else if (isLandscape) 0.62f else 0.61f
        val keypadHeightFrac by animateFloatAsState(
            targetValue = targetFrac,
            animationSpec = tween(if (prefs.reduceMotion) 0 else 200, easing = FastOutSlowInEasing),
            label = "kpFrac"
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height((config.screenHeightDp.dp * keypadHeightFrac).coerceAtLeast(200.dp))
                .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = botPad + 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val gap = if (maxHeight < 280.dp) 6.dp else 8.dp
            val cellW = (maxWidth - gap * 3) / 4
            val cellH = (maxHeight - gap * 4) / 5
            val maxDiam = if (isLandscape) 78.dp else if (isTablet) 104.dp else 200.dp
            val btnSize = min(maxDiam, min(cellW, cellH)).coerceAtLeast(36.dp)

            val glyphSize = (btnSize.value * 0.41f).coerceIn(18f, 44f)
            val opGlyphSize = (btnSize.value * 0.41f).coerceIn(18f, 44f)
            val smallOpSize = (btnSize.value * 0.30f).coerceIn(14f, 32f)

            val rows = listOf(
                listOf("AC", "( )", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf(".", "0", "BS", "=")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { key ->
                            val (bg, fg, desc) = when (key) {
                                "AC" -> Triple(pal.acBg, pal.acText, "All clear")
                                "=" -> Triple(pal.accent, pal.accentText, "Equals")
                                "( )" -> Triple(pal.opBg, pal.opText, "Parentheses")
                                "%" -> Triple(pal.opBg, pal.opText, "Percent")
                                "÷" -> Triple(pal.opBg, pal.opText, "Divide")
                                "×" -> Triple(pal.opBg, pal.opText, "Multiply")
                                "−" -> Triple(pal.opBg, pal.opText, "Minus")
                                "+" -> Triple(pal.opBg, pal.opText, "Plus")
                                "." -> Triple(pal.digitBg, pal.digitText, "Decimal point")
                                "BS" -> Triple(pal.digitBg, pal.digitText, "Backspace")
                                else -> Triple(pal.digitBg, pal.digitText, key)
                            }

                            val onPress: () -> Unit = {
                                when (key) {
                                    "AC" -> vm.clearAll()
                                    "( )" -> vm.insertSmartParen()
                                    "%" -> vm.insertPostfix("%")
                                    "÷", "×", "−", "+" -> vm.insertOperator(key)
                                    "." -> vm.insertDecimal()
                                    "BS" -> vm.backspace()
                                    "=" -> vm.evaluate()
                                    else -> vm.insertToken(key)
                                }
                            }

                            val onLong: (() -> Unit)? = when (key) {
                                "BS" -> ({
                                    vm.clearAll()
                                    onToast("Cleared")
                                })
                                "=" -> ({
                                    val text = ui.liveResultFormatted.ifEmpty { ui.rawExpr }
                                    if (text.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(text))
                                        onToast("Copied: $text")
                                    }
                                })
                                else -> null
                            }

                            CircularCalcKey(
                                size = btnSize,
                                containerColor = bg,
                                contentColor = fg,
                                contentDesc = desc,
                                hapticsEnabled = prefs.hapticsEnabled,
                                reduceMotion = prefs.reduceMotion,
                                expressivePress = prefs.expressivePress,
                                onSound = { vm.playKeySoundIfEnabled() },
                                onClick = onPress,
                                onLongClick = onLong
                            ) {
                                when (key) {
                                    "." -> {
                                        val dotD = (btnSize * 0.135f).coerceAtLeast(8.dp)
                                        Box(
                                            modifier = Modifier
                                                .size(dotD)
                                                .clip(CircleShape)
                                                .background(fg)
                                        )
                                    }
                                    "BS" -> {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = fg,
                                            modifier = Modifier.size((btnSize * 0.30f).coerceAtLeast(16.dp))
                                        )
                                    }
                                    else -> {
                                        val sz = when (key) {
                                            "AC", "( )" -> smallOpSize
                                            "%" -> (btnSize.value * 0.32f).coerceIn(15f, 34f)
                                            "=" -> (btnSize.value * 0.44f).coerceIn(20f, 48f)
                                            "÷", "×", "−", "+" -> opGlyphSize
                                            else -> glyphSize
                                        }
                                        Text(
                                            text = key,
                                            style = TextStyle(
                                                fontFamily = OutfitDisplayFont,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = clampedSp(sz),
                                                fontFeatureSettings = "tnum",
                                                color = fg
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SciPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pal = LocalCalcPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) pal.accent else pal.surfaceChip,
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JakartaUiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = if (active) pal.accentText else pal.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OverflowRow(
    icon: ImageVector,
    label: String,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val pal = LocalCalcPalette.current
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontFamily = JakartaUiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = pal.primaryText
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.primaryText,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = trailing,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
    )
}

@Composable
private fun BlinkingCursor(
    color: androidx.compose.ui.graphics.Color,
    height: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean
) {
    if (reduceMotion) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(height)
                .clip(CircleShape)
                .background(color)
        )
        return
    }
    val infinite = rememberInfiniteTransition(label = "blink")
    val cursorAlpha = infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(530, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )
    Box(
        modifier = Modifier
            .width(2.5.dp)
            .height(height)
            .graphicsLayer { alpha = cursorAlpha.value }
            .clip(CircleShape)
            .background(color)
    )
}
