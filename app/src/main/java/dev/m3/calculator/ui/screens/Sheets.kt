package dev.m3.calculator.ui.screens

import android.os.Build
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.m3.calculator.data.AccentPreset
import dev.m3.calculator.data.HistoryEntity
import dev.m3.calculator.data.ThemeMode
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.ui.AppMode
import dev.m3.calculator.ui.CalcViewModel
import dev.m3.calculator.ui.components.CalcSwitch
import dev.m3.calculator.ui.components.PillChip
import dev.m3.calculator.ui.components.SectionCard
import dev.m3.calculator.ui.theme.AccentFills
import dev.m3.calculator.ui.theme.AccentTexts
import dev.m3.calculator.ui.theme.JakartaUiFont
import dev.m3.calculator.ui.theme.LocalCalcPalette
import dev.m3.calculator.ui.theme.OutfitDisplayFont
import dev.m3.calculator.ui.theme.resolveStaticPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =============================================================================
// 1. MATERIAL 3 MODAL BOTTOM SHEET — SWITCH MODES
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeBottomSheet(
    activeMode: AppMode,
    onSelect: (AppMode) -> Unit,
    onLaunchFloating: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalCalcPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = pal.appBg,
        contentColor = pal.primaryText,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .alpha(0.45f)
                    .clip(CircleShape)
                    .background(pal.mutedText)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Switch Mode",
                    fontFamily = JakartaUiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = pal.primaryText,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, "Close", tint = pal.primaryText)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ModeGridCard(Icons.Rounded.Calculate, "Standard", "Basic calculator", activeMode == AppMode.STANDARD, Modifier.weight(1f)) { onSelect(AppMode.STANDARD) }
                ModeGridCard(Icons.Rounded.Functions, "Scientific", "Trig, log, roots", activeMode == AppMode.SCIENTIFIC, Modifier.weight(1f)) { onSelect(AppMode.SCIENTIFIC) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ModeGridCard(Icons.Rounded.SwapHoriz, "Unit Converter", "9 categories + FX", activeMode == AppMode.CONVERTER, Modifier.weight(1f)) { onSelect(AppMode.CONVERTER) }
                ModeGridCard(Icons.Rounded.Percent, "Discount / Markup", "Sale & tax", activeMode == AppMode.DISCOUNT, Modifier.weight(1f)) { onSelect(AppMode.DISCOUNT) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ModeGridCard(Icons.AutoMirrored.Rounded.ReceiptLong, "GST Calculator", "CGST / SGST +/−", activeMode == AppMode.GST, Modifier.weight(1f)) { onSelect(AppMode.GST) }
                ModeGridCard(Icons.Rounded.Groups, "Bill Split & Tip", "Exact split", activeMode == AppMode.SPLIT, Modifier.weight(1f)) { onSelect(AppMode.SPLIT) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ModeGridCard(Icons.Rounded.AccountBalance, "EMI / Loan", "Monthly & interest", activeMode == AppMode.EMI, Modifier.weight(1f)) { onSelect(AppMode.EMI) }
                ModeGridCard(Icons.Rounded.CalendarMonth, "Date & Age", "Days & breakdown", activeMode == AppMode.DATE, Modifier.weight(1f)) { onSelect(AppMode.DATE) }
            }

            Surface(
                onClick = { onDismiss(); onLaunchFloating() },
                shape = RoundedCornerShape(20.dp),
                color = pal.surfaceElevated,
                border = BorderStroke(1.dp, pal.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.surfaceChip),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PictureInPictureAlt, null, tint = pal.accentInk, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Floating Mini-Calc", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = pal.primaryText)
                        Text("Draggable overlay over other apps", fontFamily = JakartaUiFont, fontSize = 11.5.sp, color = pal.mutedText)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeGridCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pal = LocalCalcPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) pal.displayBg else pal.surfaceElevated,
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) pal.accent else pal.borderSubtle),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            Column {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) pal.accent else pal.surfaceChip),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) pal.accentText else pal.accentInk,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(title, fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontFamily = JakartaUiFont, fontSize = 11.sp, color = pal.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(pal.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, null, tint = pal.accentText, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

// =============================================================================
// 2. FULL-SCREEN HISTORY TAPE (Room DB + Live Search + Pin + Notes + Undo)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryFullSheet(
    items: List<HistoryEntity>,
    query: String,
    numFormat: Int,
    vm: CalcViewModel,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalCalcPalette.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    var confirmClear by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Scaffold(
            containerColor = pal.appBg,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                Surface(color = pal.displayBg) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = safeInsets.calculateTopPadding() + 4.dp, start = 18.dp, end = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, null, tint = pal.accentInk, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "History Tape",
                                fontFamily = JakartaUiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = pal.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            if (items.isNotEmpty() || query.isNotBlank()) {
                                IconButton(onClick = { confirmClear = true }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, "Clear all history", tint = pal.danger)
                                }
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Close, "Close history", tint = pal.primaryText)
                            }
                        }

                        // Live Room search bar
                        OutlinedTextField(
                            value = query,
                            onValueChange = { vm.setHistoryQuery(it) },
                            placeholder = {
                                Text("Search calculations or notes...", fontFamily = JakartaUiFont, fontSize = 13.sp, color = pal.mutedText)
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = pal.mutedText, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { vm.setHistoryQuery("") }) {
                                        Icon(Icons.Rounded.Close, "Clear search", tint = pal.mutedText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = pal.surfaceChip,
                                unfocusedContainerColor = pal.surfaceChip,
                                focusedBorderColor = pal.accent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = pal.primaryText,
                                unfocusedTextColor = pal.primaryText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 12.dp)
                        )
                        HorizontalDivider(color = pal.borderSubtle)
                    }
                }
            }
        ) { innerPad ->
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPad),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isBlank()) "No saved calculations yet." else "No matches for \"$query\"",
                        fontFamily = JakartaUiFont,
                        fontSize = 14.sp,
                        color = pal.mutedText
                    )
                }
            } else {
                val grouped = remember(items) {
                    val out = ArrayList<Pair<String, List<HistoryEntity>>>()
                    var currentGroup = ""
                    var bucket = ArrayList<HistoryEntity>()
                    for (entry in items) {
                        val g = if (entry.pinned) "PINNED" else dateGroupLabel(entry.timestamp)
                        if (g != currentGroup) {
                            if (bucket.isNotEmpty()) out.add(currentGroup to bucket)
                            currentGroup = g
                            bucket = ArrayList()
                        }
                        bucket.add(entry)
                    }
                    if (bucket.isNotEmpty()) out.add(currentGroup to bucket)
                    out
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPad),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 10.dp,
                        bottom = safeInsets.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    grouped.forEach { (header, groupItems) ->
                        item(key = "hdr_$header") {
                            Text(
                                text = header,
                                fontFamily = JakartaUiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.8.sp,
                                color = if (header == "PINNED") pal.accentInk else pal.mutedText,
                                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(groupItems, key = { it.id }) { entry ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { v ->
                                    if (v != SwipeToDismissBoxValue.Settled) {
                                        vm.deleteEntry(entry)
                                        scope.launch {
                                            val r = snackbar.showSnackbar(
                                                "Entry deleted",
                                                actionLabel = "UNDO",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (r == SnackbarResult.ActionPerformed) vm.undoHistoryAction()
                                        }
                                        true
                                    } else false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(pal.danger.copy(alpha = 0.18f))
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, null, tint = pal.danger)
                                    }
                                }
                            ) {
                                HistoryCard(
                                    entry = entry,
                                    numFormat = numFormat,
                                    timestampLabel = formatSmartTimestamp(ctx, entry.timestamp),
                                    onReuse = { vm.reuseFromHistory(entry.result.ifEmpty { entry.expression }) },
                                    onPin = { vm.togglePin(entry) },
                                    onCopy = {
                                        val copyVal = NumberFormatter.formatExpression(entry.result.ifEmpty { entry.expression }, numFormat)
                                        clipboard.setText(AnnotatedString(copyVal))
                                        onToast("Copied: $copyVal")
                                    },
                                    onDelete = {
                                        vm.deleteEntry(entry)
                                        scope.launch {
                                            val r = snackbar.showSnackbar("Entry deleted", actionLabel = "UNDO", duration = SnackbarDuration.Short)
                                            if (r == SnackbarResult.ActionPerformed) vm.undoHistoryAction()
                                        }
                                    },
                                    onNoteSave = { vm.updateNote(entry, it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = pal.displayBg,
            title = { Text("Clear all history?", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, color = pal.primaryText) },
            text = { Text("This removes all saved calculations. You can tap Undo right after.", fontFamily = JakartaUiFont, color = pal.mutedText) },
            confirmButton = {
                Surface(
                    onClick = {
                        confirmClear = false
                        vm.clearAllHistory()
                        scope.launch {
                            val r = snackbar.showSnackbar("History cleared", actionLabel = "UNDO", duration = SnackbarDuration.Long)
                            if (r == SnackbarResult.ActionPerformed) vm.undoHistoryAction()
                        }
                    },
                    shape = CircleShape,
                    color = pal.danger
                ) {
                    Text(
                        "Clear",
                        fontFamily = JakartaUiFont,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.appBg,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel", fontFamily = JakartaUiFont, color = pal.mutedText)
                }
            }
        )
    }
}

@Composable
private fun HistoryCard(
    entry: HistoryEntity,
    numFormat: Int,
    timestampLabel: String,
    onReuse: () -> Unit,
    onPin: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onNoteSave: (String) -> Unit
) {
    val pal = LocalCalcPalette.current
    var noteText by remember(entry.id, entry.note) { mutableStateOf(entry.note) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = pal.surfaceElevated,
        border = BorderStroke(1.dp, if (entry.pinned) pal.accent.copy(alpha = 0.45f) else pal.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    timestampLabel,
                    fontFamily = JakartaUiFont,
                    fontSize = 11.sp,
                    color = pal.mutedText,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPin, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (entry.pinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (entry.pinned) "Unpin" else "Pin",
                        tint = if (entry.pinned) pal.accentInk else pal.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = pal.mutedText, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, "Delete", tint = pal.danger, modifier = Modifier.size(17.dp))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onReuse)
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = NumberFormatter.formatExpression(entry.expression, numFormat),
                    style = TextStyle(fontFamily = OutfitDisplayFont, fontSize = 14.sp, fontFeatureSettings = "tnum", color = pal.mutedText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.result.isNotEmpty()) {
                    Text(
                        text = NumberFormatter.formatExpression(entry.result, numFormat),
                        style = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.Medium, fontSize = 23.sp, fontFeatureSettings = "tnum", color = pal.primaryText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BasicTextField(
                value = noteText,
                onValueChange = { noteText = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JakartaUiFont, fontSize = 12.sp, color = pal.accentInk),
                cursorBrush = SolidColor(pal.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onNoteSave(noteText) }),
                decorationBox = { inner ->
                    Box(modifier = Modifier.padding(top = 4.dp)) {
                        if (noteText.isEmpty()) {
                            Text("+ add note", fontFamily = JakartaUiFont, fontSize = 12.sp, color = pal.accentInk.copy(alpha = 0.65f))
                        }
                        inner()
                    }
                }
            )
            LaunchedEffect(noteText) {
                if (noteText != entry.note) {
                    kotlinx.coroutines.delay(500)
                    onNoteSave(noteText)
                }
            }
        }
    }
}

// =============================================================================
// 3. REDESIGNED THEME & SETTINGS SCREEN
// =============================================================================
@Composable
fun SettingsFullSheet(
    prefs: UserPrefs,
    vm: CalcViewModel,
    onDismiss: () -> Unit
) {
    val pal = LocalCalcPalette.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Scaffold(
            containerColor = pal.appBg,
            topBar = {
                Surface(color = pal.displayBg) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = safeInsets.calculateTopPadding() + 6.dp, start = 20.dp, end = 6.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = pal.accentInk, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Theme & Settings",
                                fontFamily = JakartaUiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = pal.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Close, "Close settings", tint = pal.primaryText)
                            }
                        }
                        HorizontalDivider(color = pal.borderSubtle)
                    }
                }
            }
        ) { innerPad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = 10.dp,
                        bottom = safeInsets.calculateBottomPadding() + 28.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // --- 1. APPEARANCE ---
                GroupTitle("Appearance")
                SectionCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemePreviewCard(ThemeMode.COCOA, prefs.accentPreset, prefs.themeMode == ThemeMode.COCOA, Modifier.weight(1f)) { vm.setThemeMode(ThemeMode.COCOA) }
                        ThemePreviewCard(ThemeMode.AMOLED, prefs.accentPreset, prefs.themeMode == ThemeMode.AMOLED, Modifier.weight(1f)) { vm.setThemeMode(ThemeMode.AMOLED) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemePreviewCard(ThemeMode.SLATE, prefs.accentPreset, prefs.themeMode == ThemeMode.SLATE, Modifier.weight(1f)) { vm.setThemeMode(ThemeMode.SLATE) }
                        ThemePreviewCard(ThemeMode.LIGHT, prefs.accentPreset, prefs.themeMode == ThemeMode.LIGHT, Modifier.weight(1f)) { vm.setThemeMode(ThemeMode.LIGHT) }
                    }
                    if (Build.VERSION.SDK_INT >= 31) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = { vm.setThemeMode(ThemeMode.DYNAMIC) },
                            shape = RoundedCornerShape(18.dp),
                            color = pal.displayBg,
                            border = BorderStroke(
                                if (prefs.themeMode == ThemeMode.DYNAMIC) 2.dp else 1.dp,
                                if (prefs.themeMode == ThemeMode.DYNAMIC) pal.accent else pal.borderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(pal.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (prefs.themeMode == ThemeMode.DYNAMIC) {
                                        Icon(Icons.Rounded.Check, null, tint = pal.accentText, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Material You Dynamic", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText)
                                    Text("Adapts automatically to your wallpaper", fontFamily = JakartaUiFont, fontSize = 11.sp, color = pal.mutedText)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 14.dp))

                    Text("Accent Color", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText)
                    Text("Applies to = key, cursor, and active controls", fontFamily = JakartaUiFont, fontSize = 11.5.sp, color = pal.mutedText)
                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = prefs.accentPreset == preset && prefs.themeMode != ThemeMode.DYNAMIC
                            val fill = AccentFills[preset] ?: pal.accent
                            val fg = AccentTexts[preset] ?: pal.accentText
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { vm.setAccent(preset) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(fill)
                                        .border(if (selected) 2.dp else 0.dp, if (selected) pal.borderSubtle else Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, null, tint = fg, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    preset.label,
                                    fontFamily = JakartaUiFont,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 11.5.sp,
                                    color = if (selected) pal.primaryText else pal.mutedText
                                )
                            }
                        }
                    }
                }

                // --- 2. NUMBER FORMAT ---
                GroupTitle("Number Format")
                SectionCard {
                    Text("Digit Grouping", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillChip("Indian  12,34,567", prefs.numberFormat == NumberFormatter.FORMAT_INDIAN, { vm.setNumberFormat(NumberFormatter.FORMAT_INDIAN) }, Modifier.weight(1f), 40.dp)
                        PillChip("Intl  1,234,567", prefs.numberFormat == NumberFormatter.FORMAT_INTERNATIONAL, { vm.setNumberFormat(NumberFormatter.FORMAT_INTERNATIONAL) }, Modifier.weight(1f), 40.dp)
                    }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 14.dp))
                    Text("Decimal Precision", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(NumberFormatter.PRECISION_AUTO to "Auto", 2 to "2", 4 to "4", 6 to "6", 8 to "8").forEach { (valP, lbl) ->
                            PillChip(lbl, prefs.precision == valP, { vm.setPrecision(valP) }, Modifier.weight(1f), 36.dp)
                        }
                    }
                }

                // --- 3. BEHAVIOR & FEEDBACK ---
                GroupTitle("Behavior & Feedback")
                SectionCard(contentPadding = 6.dp) {
                    SettingsToggleRow(Icons.Rounded.Memory, "Show Memory Bar", "MC, MR, M+, M− row", prefs.showMemoryRow) { vm.setMemoryRow(it) }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(horizontal = 10.dp))
                    SettingsToggleRow(Icons.Rounded.WbSunny, "Keep Screen Awake", "Prevent timeout while open", prefs.keepScreenAwake) { vm.setKeepAwake(it) }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(horizontal = 10.dp))
                    SettingsToggleRow(Icons.AutoMirrored.Rounded.VolumeUp, "Soft Sound Click", "Subtle synthesized tap tone", prefs.soundEnabled) { vm.setSound(it) }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(horizontal = 10.dp))
                    SettingsToggleRow(Icons.Rounded.Vibration, "Haptic Vibration", "Crisp feedback on each key", prefs.hapticsEnabled) { vm.setHaptics(it) }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(horizontal = 10.dp))
                    SettingsToggleRow(Icons.Rounded.TouchApp, "Expressive Key Press", "Morph circle to rounded square", prefs.expressivePress) { vm.setExpressivePress(it) }
                    HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(horizontal = 10.dp))
                    SettingsToggleRow(Icons.Rounded.MotionPhotosOff, "Reduce Motion", "Minimize animations & blinking", prefs.reduceMotion) { vm.setReduceMotion(it) }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    "Calculator v5.0.0 • Compose + Material 3 + Room",
                    fontFamily = JakartaUiFont,
                    fontSize = 11.sp,
                    color = pal.mutedText.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun GroupTitle(text: String) {
    val pal = LocalCalcPalette.current
    Text(
        text = text,
        fontFamily = JakartaUiFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = pal.accentInk,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    accentPreset: AccentPreset,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pal = LocalCalcPalette.current
    val preview = resolveStaticPalette(mode, accentPreset)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = preview.appBg,
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) pal.accent else pal.borderSubtle),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            Column {
                // Mini calculator preview strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(preview.displayBg)
                        .border(1.dp, Color(0x22888888), RoundedCornerShape(10.dp))
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(12.dp).height(4.dp).alpha(0.75f).clip(CircleShape).background(preview.primaryText))
                        Spacer(Modifier.width(2.dp))
                        Box(Modifier.width(2.dp).height(7.dp).clip(CircleShape).background(preview.accent))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(preview.digitBg).border(if (preview.isLight) 0.75.dp else 0.dp, Color(0x22000000), CircleShape))
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(preview.opBg))
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(preview.accent))
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    mode.label,
                    fontFamily = JakartaUiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = preview.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(pal.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, null, tint = pal.accentText, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val pal = LocalCalcPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = pal.mutedText, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = pal.primaryText)
            Text(subtitle, fontFamily = JakartaUiFont, fontSize = 11.5.sp, color = pal.mutedText)
        }
        Spacer(Modifier.width(8.dp))
        CalcSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun dateGroupLabel(millis: Long): String {
    if (millis <= 0) return "EARLIER"
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "TODAY"
    val yest = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yest.get(Calendar.YEAR) == then.get(Calendar.YEAR) && yest.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "YESTERDAY"
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis)).uppercase(Locale.getDefault())
}

private fun formatSmartTimestamp(ctx: android.content.Context, millis: Long): String {
    if (millis <= 0) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val timePattern = if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "hh:mm a"
    val timeStr = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(millis))
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    if (sameYear && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "Today, $timeStr"
    val yest = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yest.get(Calendar.YEAR) == then.get(Calendar.YEAR) && yest.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "Yesterday, $timeStr"
    return SimpleDateFormat(if (sameYear) "d MMM" else "d MMM yyyy", Locale.getDefault()).format(Date(millis)) + ", $timeStr"
}
