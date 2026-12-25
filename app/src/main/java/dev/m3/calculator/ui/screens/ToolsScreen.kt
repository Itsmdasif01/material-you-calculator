package dev.m3.calculator.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.m3.calculator.data.UserPrefs
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.engine.ToolsMath
import dev.m3.calculator.engine.ToolsMath.clearTime
import dev.m3.calculator.ui.AppMode
import dev.m3.calculator.ui.CalcUiState
import dev.m3.calculator.ui.CalcViewModel
import dev.m3.calculator.ui.components.PillChip
import dev.m3.calculator.ui.components.SectionCard
import dev.m3.calculator.ui.theme.JakartaUiFont
import dev.m3.calculator.ui.theme.LocalCalcPalette
import dev.m3.calculator.ui.theme.OutfitDisplayFont
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    ui: CalcUiState,
    prefs: UserPrefs,
    vm: CalcViewModel,
    onToast: (String) -> Unit
) {
    val pal = LocalCalcPalette.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val title = when (ui.mode) {
        AppMode.CONVERTER -> "Unit Converter"
        AppMode.DISCOUNT -> "Discount / Markup"
        AppMode.GST -> "GST Calculator"
        AppMode.SPLIT -> "Bill Split & Tip"
        AppMode.EMI -> "EMI / Loan"
        AppMode.DATE -> "Date & Age"
        else -> "Tools"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.appBg)
    ) {
        Surface(color = pal.displayBg) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = safeInsets.calculateTopPadding() + 6.dp, start = 6.dp, end = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.setMode(AppMode.STANDARD) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = pal.primaryText)
                }
                Text(
                    text = title,
                    fontFamily = JakartaUiFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = pal.primaryText,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                Surface(
                    onClick = { vm.setModeSheetVisible(true) },
                    shape = CircleShape,
                    color = pal.surfaceChip
                ) {
                    Text(
                        "Switch",
                        fontFamily = JakartaUiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = pal.accentInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = safeInsets.calculateBottomPadding() + 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (ui.mode) {
                AppMode.CONVERTER -> ConverterTool(ui, prefs.numberFormat, vm, onToast)
                AppMode.DISCOUNT -> DiscountTool(prefs.numberFormat, onToast)
                AppMode.GST -> GstTool(prefs.numberFormat, onToast)
                AppMode.SPLIT -> BillSplitTool(prefs.numberFormat, onToast)
                AppMode.EMI -> EmiTool(prefs.numberFormat, onToast)
                AppMode.DATE -> DateDiffTool()
                else -> {}
            }
        }
    }
}

// --- 1. UNIT & CURRENCY CONVERTER ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConverterTool(
    ui: CalcUiState,
    numFormat: Int,
    vm: CalcViewModel,
    onToast: (String) -> Unit
) {
    val pal = LocalCalcPalette.current
    val clipboard = LocalClipboardManager.current
    var catIdx by rememberSaveable { mutableIntStateOf(0) }
    var fromIdx by rememberSaveable { mutableIntStateOf(0) }
    var toIdx by rememberSaveable { mutableIntStateOf(1) }
    var inputText by rememberSaveable { mutableStateOf("1") }

    val units = ToolsMath.UNIT_NAMES[catIdx]
    val safeFrom = fromIdx.coerceIn(0, units.lastIndex)
    val safeTo = toIdx.coerceIn(0, units.lastIndex)
    val inVal = ToolsMath.parseDecimal(inputText).toDouble()
    val outVal = ToolsMath.convert(catIdx, safeFrom, safeTo, inVal, ui.fxRates.toDoubleArray())
    val formattedOut = NumberFormatter.formatDouble(outVal, numFormat, NumberFormatter.PRECISION_AUTO)
    val fxSym = if (catIdx == 7) ToolsMath.CURRENCY_SYMBOLS[units[safeTo]]?.plus(" ").orEmpty() else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ToolsMath.CONV_CATS.forEachIndexed { idx, name ->
            PillChip(name, idx == catIdx, {
                catIdx = idx
                fromIdx = if (idx == 7) 1 else 0
                toIdx = if (idx == 7) 0 else minOf(1, ToolsMath.UNIT_NAMES[idx].lastIndex)
            }, height = 34.dp)
        }
    }

    if (catIdx == 7) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(8.dp), color = pal.surfaceChip) {
                Text(ui.fxStatus, fontFamily = JakartaUiFont, fontSize = 11.5.sp, color = pal.accentInk, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Surface(
                onClick = { vm.refreshFxRates(onToast) },
                shape = CircleShape,
                color = pal.surfaceChip
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, null, tint = pal.primaryText, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", fontFamily = JakartaUiFont, fontSize = 11.5.sp, color = pal.primaryText)
                }
            }
        }
    }

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolInput(inputText, { inputText = it }, "Value", Modifier.weight(1f))
            UnitDropdown(units, safeFrom, { fromIdx = it }, Modifier.width(114.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Surface(
                onClick = {
                    val t = safeFrom
                    fromIdx = safeTo
                    toIdx = t
                },
                shape = CircleShape,
                color = pal.surfaceChip
            ) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SwapVert, "Swap units", tint = pal.accentInk, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Swap", fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = pal.accentInk)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = {
                    clipboard.setText(AnnotatedString(formattedOut))
                    onToast("Copied: $formattedOut")
                },
                shape = RoundedCornerShape(14.dp),
                color = pal.surfaceChip,
                border = BorderStroke(1.dp, pal.borderSubtle),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$fxSym$formattedOut",
                    style = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.Medium, fontSize = 20.sp, fontFeatureSettings = "tnum", color = pal.primaryText),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
            UnitDropdown(units, safeTo, { toIdx = it }, Modifier.width(114.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    units: List<String>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalCalcPalette.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = units[selectedIdx],
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = pal.primaryText),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = pal.surfaceChip,
                unfocusedContainerColor = pal.surfaceChip,
                focusedBorderColor = pal.accent,
                unfocusedBorderColor = pal.borderSubtle,
                focusedTrailingIconColor = pal.mutedText,
                unfocusedTrailingIconColor = pal.mutedText
            ),
            modifier = Modifier.menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable, enabled = true)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = pal.displayBg
        ) {
            units.forEachIndexed { idx, label ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            fontFamily = JakartaUiFont,
                            fontWeight = if (idx == selectedIdx) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (idx == selectedIdx) pal.accentInk else pal.primaryText
                        )
                    },
                    onClick = {
                        onSelect(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}

// --- 2. DISCOUNT / MARKUP ---
@Composable
private fun DiscountTool(numFormat: Int, onToast: (String) -> Unit) {
    val pal = LocalCalcPalette.current
    var isDiscount by rememberSaveable { mutableStateOf(true) }
    var price by rememberSaveable { mutableStateOf("2500") }
    var pct by rememberSaveable { mutableStateOf("20") }
    var tax by rememberSaveable { mutableStateOf("0") }

    val res = ToolsMath.computeDiscount(
        ToolsMath.parseDecimal(price),
        ToolsMath.parseDecimal(pct),
        ToolsMath.parseDecimal(tax),
        isDiscount
    )

    SectionCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PillChip("Discount (−)", isDiscount, { isDiscount = true }, Modifier.weight(1f), 38.dp)
            PillChip("Markup (+)", !isDiscount, { isDiscount = false }, Modifier.weight(1f), 38.dp)
        }
        Spacer(Modifier.height(12.dp))
        ToolInput(price, { price = it }, "Base Price", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ToolInput(pct, { pct = it }, if (isDiscount) "Discount %" else "Markup %", Modifier.weight(1f))
            ToolInput(tax, { tax = it }, "Tax % (opt)", Modifier.weight(1f))
        }
    }

    ResultCard {
        KvRow(if (isDiscount) "You Save" else "Markup Added", NumberFormatter.formatBigDecimal(res.delta, numFormat, 2), if (isDiscount) pal.success else pal.primaryText, onToast = onToast)
        if (res.tax.compareTo(BigDecimal.ZERO) > 0) {
            KvRow("Tax ($tax%)", NumberFormatter.formatBigDecimal(res.tax, numFormat, 2), pal.primaryText, onToast = onToast)
        }
        HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
        KvRow("Final Price", NumberFormatter.formatBigDecimal(res.finalPrice, numFormat, 2), pal.accentInk, big = true, onToast = onToast)
    }
}

// --- 3. GST CALCULATOR (EXACT CGST + SGST == TOTAL GST) ---
@Composable
private fun GstTool(numFormat: Int, onToast: (String) -> Unit) {
    val pal = LocalCalcPalette.current
    var amount by rememberSaveable { mutableStateOf("1000") }
    var rate by rememberSaveable { mutableIntStateOf(18) }
    var addGst by rememberSaveable { mutableStateOf(true) }

    val res = ToolsMath.computeGst(ToolsMath.parseDecimal(amount), BigDecimal.valueOf(rate.toLong()), addGst)

    SectionCard {
        ToolInput(amount, { amount = it }, "Amount", Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Text("GST Rate", fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = pal.mutedText)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(5, 12, 18, 28).forEach { r ->
                PillChip("$r%", rate == r, { rate = r }, Modifier.weight(1f), 36.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PillChip("Add GST (+)", addGst, { addGst = true }, Modifier.weight(1f), 38.dp)
            PillChip("Remove GST (−)", !addGst, { addGst = false }, Modifier.weight(1f), 38.dp)
        }
    }

    ResultCard {
        val half = if (rate % 2 == 0) "${rate / 2}%" else "${rate / 2.0}%"
        KvRow("Base Amount", NumberFormatter.formatBigDecimal(res.base, numFormat, 2), pal.primaryText, onToast = onToast)
        KvRow("CGST ($half)", NumberFormatter.formatBigDecimal(res.cgst, numFormat, 2), pal.primaryText, onToast = onToast)
        KvRow("SGST ($half)", NumberFormatter.formatBigDecimal(res.sgst, numFormat, 2), pal.primaryText, onToast = onToast)
        KvRow("Total GST", NumberFormatter.formatBigDecimal(res.totalGst, numFormat, 2), pal.primaryText, bold = true, onToast = onToast)
        HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
        KvRow("Final Total", NumberFormatter.formatBigDecimal(res.finalTotal, numFormat, 2), pal.accentInk, big = true, onToast = onToast)
    }
}

// --- 4. BILL SPLIT & TIP (EXACT REMAINDER DISTRIBUTION) ---
@Composable
private fun BillSplitTool(numFormat: Int, onToast: (String) -> Unit) {
    val pal = LocalCalcPalette.current
    var bill by rememberSaveable { mutableStateOf("2400") }
    var tip by rememberSaveable { mutableIntStateOf(10) }
    var people by rememberSaveable { mutableIntStateOf(4) }

    val res = ToolsMath.computeSplit(ToolsMath.parseDecimal(bill), tip, people)

    SectionCard {
        ToolInput(bill, { bill = it }, "Bill Amount", Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Text("Tip %", fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = pal.mutedText)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(0, 5, 10, 15).forEach { t ->
                PillChip("$t%", tip == t, { tip = t }, Modifier.weight(1f), 36.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("People", fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = pal.mutedText, modifier = Modifier.weight(1f))
            IconButton(
                onClick = { if (people > 1) people-- },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(pal.surfaceChip)
            ) { Icon(Icons.Rounded.Remove, "Fewer people", tint = pal.primaryText, modifier = Modifier.size(18.dp)) }
            Text(
                "$people",
                style = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, fontFeatureSettings = "tnum", color = pal.primaryText),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            IconButton(
                onClick = { people++ },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(pal.surfaceChip)
            ) { Icon(Icons.Rounded.Add, "More people", tint = pal.primaryText, modifier = Modifier.size(18.dp)) }
        }
    }

    ResultCard {
        KvRow("Tip Total", NumberFormatter.formatBigDecimal(res.tipTotal, numFormat, 2), pal.primaryText, onToast = onToast)
        KvRow("Bill + Tip", NumberFormatter.formatBigDecimal(res.grandTotal, numFormat, 2), pal.primaryText, bold = true, onToast = onToast)
        HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
        KvRow("Per Person", NumberFormatter.formatBigDecimal(res.perPersonBase, numFormat, 2), pal.accentInk, big = true, onToast = onToast)
        if (res.remainderCount > 0) {
            val highStr = NumberFormatter.formatBigDecimal(res.perPersonHigh, numFormat, 2)
            val lowStr = NumberFormatter.formatBigDecimal(res.perPersonBase, numFormat, 2)
            Text(
                text = "Exact split: $highStr × ${res.remainderCount} + $lowStr × ${people - res.remainderCount}",
                fontFamily = JakartaUiFont,
                fontSize = 11.5.sp,
                color = pal.mutedText,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// --- 5. EMI / LOAN ---
@Composable
private fun EmiTool(numFormat: Int, onToast: (String) -> Unit) {
    val pal = LocalCalcPalette.current
    var principal by rememberSaveable { mutableStateOf("500000") }
    var rate by rememberSaveable { mutableStateOf("9.5") }
    var tenure by rememberSaveable { mutableStateOf("5") }
    var inYears by rememberSaveable { mutableStateOf(true) }

    val months = (ToolsMath.parseDecimal(tenure).toDouble() * if (inYears) 12.0 else 1.0).toInt().coerceAtLeast(1)
    val res = ToolsMath.computeEmi(ToolsMath.parseDecimal(principal), ToolsMath.parseDecimal(rate), months)

    SectionCard {
        ToolInput(principal, { principal = it }, "Loan Principal", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ToolInput(rate, { rate = it }, "Interest % / yr", Modifier.weight(1f))
            ToolInput(tenure, { tenure = it }, "Tenure", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PillChip("Years", inYears, { inYears = true }, Modifier.weight(1f), 38.dp)
            PillChip("Months", !inYears, { inYears = false }, Modifier.weight(1f), 38.dp)
        }
    }

    ResultCard {
        KvRow("Monthly EMI", NumberFormatter.formatBigDecimal(res.monthlyEmi, numFormat, 2), pal.accentInk, big = true, onToast = onToast)
        HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
        KvRow("Total Interest", NumberFormatter.formatBigDecimal(res.totalInterest, numFormat, 2), pal.primaryText, onToast = onToast)
        KvRow("Total Payable", NumberFormatter.formatBigDecimal(res.totalPayable, numFormat, 2), pal.primaryText, bold = true, onToast = onToast)
    }
}

// --- 6. DATE & AGE DIFFERENCE ---
@Composable
private fun DateDiffTool() {
    val pal = LocalCalcPalette.current
    val ctx = LocalContext.current
    val fmt = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    var startMs by rememberSaveable {
        mutableLongStateOf(Calendar.getInstance().apply { clearTime() }.timeInMillis)
    }
    var endMs by rememberSaveable {
        mutableLongStateOf(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 30); clearTime() }.timeInMillis)
    }

    val res = ToolsMath.computeDateDiff(startMs, endMs)

    fun openPicker(initial: Long, onPicked: (Long) -> Unit) {
        val c = Calendar.getInstance().apply { timeInMillis = initial }
        val theme = if (pal.isLight) android.R.style.Theme_Material_Light_Dialog_Alert else android.R.style.Theme_Material_Dialog_Alert
        DatePickerDialog(ctx, theme, { _, y, m, d ->
            val chosen = Calendar.getInstance().apply { set(y, m, d); clearTime() }
            onPicked(chosen.timeInMillis)
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    SectionCard {
        Text("Start Date", fontFamily = JakartaUiFont, fontSize = 12.sp, color = pal.mutedText)
        Spacer(Modifier.height(6.dp))
        Surface(
            onClick = { openPicker(startMs) { startMs = it } },
            shape = RoundedCornerShape(14.dp),
            color = pal.surfaceChip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(fmt.format(Date(startMs)), fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = pal.primaryText, modifier = Modifier.padding(14.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("End Date", fontFamily = JakartaUiFont, fontSize = 12.sp, color = pal.mutedText)
        Spacer(Modifier.height(6.dp))
        Surface(
            onClick = { openPicker(endMs) { endMs = it } },
            shape = RoundedCornerShape(14.dp),
            color = pal.surfaceChip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(fmt.format(Date(endMs)), fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = pal.primaryText, modifier = Modifier.padding(14.dp))
        }
    }

    ResultCard {
        KvRow("Exact Days", "${res.totalDays}", pal.accentInk, big = true)
        HorizontalDivider(color = pal.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
        KvRow("Age / Breakdown", "${res.years}y  ${res.months}m  ${res.days}d", pal.primaryText, bold = true)
        KvRow("Weeks", "${res.weeks}w  ${res.remDays}d", pal.primaryText)
        res.weekdays?.let { wd ->
            KvRow("Weekdays (Mon–Fri)", "$wd", pal.primaryText)
        }
    }
}

@Composable
private fun ToolInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val pal = LocalCalcPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontFamily = JakartaUiFont, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.Medium, fontSize = 17.sp, fontFeatureSettings = "tnum", color = pal.primaryText),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = pal.surfaceChip,
            unfocusedContainerColor = pal.surfaceChip,
            focusedBorderColor = pal.accent,
            unfocusedBorderColor = pal.borderSubtle,
            focusedLabelColor = pal.accentInk,
            unfocusedLabelColor = pal.mutedText,
            cursorColor = pal.accent
        ),
        modifier = modifier
    )
}

@Composable
private fun ResultCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val pal = LocalCalcPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = pal.displayBg,
        border = BorderStroke(1.dp, pal.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun KvRow(
    key: String,
    value: String,
    valColor: Color,
    bold: Boolean = false,
    big: Boolean = false,
    onToast: ((String) -> Unit)? = null
) {
    val pal = LocalCalcPalette.current
    val clipboard = LocalClipboardManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = onToast != null) {
                clipboard.setText(AnnotatedString(value))
                onToast?.invoke("Copied: $value")
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key,
            fontFamily = JakartaUiFont,
            fontWeight = if (big) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = if (big) 15.sp else 13.5.sp,
            color = if (big) valColor else pal.mutedText,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = OutfitDisplayFont,
                fontWeight = if (big || bold) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (big) 20.sp else 15.sp,
                fontFeatureSettings = "tnum",
                color = valColor
            )
        )
    }
}
