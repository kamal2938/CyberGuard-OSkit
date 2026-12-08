package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FinanceBudgetEntity
import com.example.data.FinanceCustomCategoryEntity
import com.example.data.FinanceTransactionEntity
import com.example.ui.theme.AmberBadgeBg
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CleanUiFontFamily
import com.example.ui.theme.CyanBadgeBg
import com.example.ui.theme.CyanLight
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldBadgeBg
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.RedButtonBg
import com.example.ui.theme.RedButtonBorder
import com.example.ui.theme.SlateDim
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCardBg
import com.example.ui.theme.TerminalCardElevated
import com.example.ui.theme.TerminalHeaderBg
import com.example.ui.theme.TerminalInputBg
import com.example.ui.theme.TerminalVoid
import com.example.ui.theme.ThreatRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val DefaultExpenseCategories = listOf(
    "Personal",
    "Family",
    "Food",
    "House",
    "Loan",
    "Extra"
)

val DefaultIncomeCategories = listOf(
    "Salary",
    "Extra Income",
    "Others"
)

val PaymentMethods = listOf(
    "Cash",
    "Bank",
    "bKash/Nagad"
)

private enum class FinanceSectionTab {
    ALL,
    ENTRY,
    ANALYTICS,
    LEDGER,
    GOOGLE_SHEET
}

private val CategoryPalette = listOf(
    Color(0xFF00E676), // Emerald
    Color(0xFF00E5FF), // Cyan
    Color(0xFFFFB300), // Amber
    Color(0xFFFF5252), // Coral Red
    Color(0xFFB388FF), // Purple
    Color(0xFFFF80AB), // Pink
    Color(0xFF64FFDA), // Teal
    Color(0xFFFFD740)  // Gold
)

fun categoryColorFor(category: String): Color {
    val index = when {
        category.startsWith("Personal", ignoreCase = true) -> 0
        category.startsWith("Family", ignoreCase = true) -> 1
        category.startsWith("Food", ignoreCase = true) -> 2
        category.startsWith("House", ignoreCase = true) -> 3
        category.startsWith("Loan", ignoreCase = true) -> 4
        category.startsWith("Extra", ignoreCase = true) -> 5
        else -> (category.hashCode() and Int.MAX_VALUE) % CategoryPalette.size
    }
    return CategoryPalette[index % CategoryPalette.size]
}

private fun normalizeCategoryName(raw: String): String {
    return when {
        raw.startsWith("Personal", ignoreCase = true) -> "Personal"
        raw.startsWith("Family", ignoreCase = true) -> "Family"
        raw.startsWith("Food", ignoreCase = true) -> "Food"
        raw.startsWith("House", ignoreCase = true) -> "House"
        raw.startsWith("Loan", ignoreCase = true) -> "Loan"
        raw.startsWith("Extra Income", ignoreCase = true) -> "Extra Income"
        raw.startsWith("Extra", ignoreCase = true) -> "Extra"
        raw.startsWith("Salary", ignoreCase = true) -> "Salary"
        raw.startsWith("Others", ignoreCase = true) -> "Others"
        else -> raw.trim()
    }
}

private fun normalizePaymentMethod(raw: String): String {
    return when {
        raw.contains("Cash", ignoreCase = true) || raw.startsWith("ক্যাশ") -> "Cash"
        raw.contains("Bank", ignoreCase = true) || raw.startsWith("ব্যাংক") -> "Bank"
        raw.contains("bKash", ignoreCase = true) || raw.startsWith("বিকাশ") -> "bKash/Nagad"
        else -> raw.trim().ifBlank { "Cash" }
    }
}

private fun parseCleanAmount(raw: String): Double? {
    val cleaned = raw
        .replace(",", "")
        .replace("TK", "", ignoreCase = true)
        .replace("BDT", "", ignoreCase = true)
        .replace("৳", "")
        .replace("$", "")
        .trim()
    return cleaned.toDoubleOrNull()
}

/**
 * Single-row "Smart Finance" option card shown directly below "Setup Telegram Bot".
 * Clicking anywhere on the row or the "Open" button launches the full-display Smart Finance page.
 */
@Composable
fun SmartFinanceOptionRowCard(
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TerminalCardBg)
            .border(1.dp, PhosphorEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("smart_finance_option_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(EmeraldBadgeBg)
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = PhosphorEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = "Smart Finance",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Income, Expense, Budget & Ledger",
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = onOpenClick,
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("open_smart_finance_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhosphorEmerald,
                contentColor = Color.Black
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Open",
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Full-display Smart Personal Finance page (100% English version) with an Exit button
 * that returns the user directly to the CyberGuard page.
 */
@Composable
fun SmartPersonalFinanceFullScreen(
    transactions: List<FinanceTransactionEntity>,
    budgets: List<FinanceBudgetEntity>,
    customCategories: List<FinanceCustomCategoryEntity>,
    googleSheetUrl: String = "",
    isGoogleSheetConnected: Boolean = false,
    isGoogleSheetSyncing: Boolean = false,
    googleSheetSyncMessage: String? = null,
    isGoogleSheetSyncSuccess: Boolean = true,
    lastGoogleSheetSyncTime: String = "",
    isAppsScriptCopied: Boolean = false,
    onSaveGoogleSheetUrl: (String) -> Unit = {},
    onPushAllToGoogleSheet: () -> Unit = {},
    onPullFromGoogleSheet: () -> Unit = {},
    onCopyAppsScript: () -> Unit = {},
    onSaveTransaction: (
        id: Long,
        type: String,
        amount: Double,
        category: String,
        paymentMethod: String,
        dateStr: String,
        note: String
    ) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onSaveBudget: (String, Double) -> Unit,
    onAddCustomCategory: (String, String) -> Unit,
    onDownloadReport: (List<FinanceTransactionEntity>, String, String) -> Unit,
    onShareReport: (List<FinanceTransactionEntity>, String, String) -> Unit,
    onExitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val yesterdayStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    val currentMonthStr = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }

    val customExpenseCats = remember(customCategories) {
        customCategories.filter { it.type == "EXPENSE" }.map { normalizeCategoryName(it.name) }
    }
    val customIncomeCats = remember(customCategories) {
        customCategories.filter { it.type == "INCOME" }.map { normalizeCategoryName(it.name) }
    }
    val expenseCategories = remember(customExpenseCats) {
        (DefaultExpenseCategories + customExpenseCats).distinct()
    }
    val incomeCategories = remember(customIncomeCats) {
        (DefaultIncomeCategories + customIncomeCats).distinct()
    }
    val allCategories = remember(expenseCategories, incomeCategories) {
        (expenseCategories + incomeCategories).distinct()
    }

    var activeSectionTab by remember { mutableStateOf(FinanceSectionTab.ALL) }

    // Form state (supports both new entry and editing an existing transaction)
    var editingId by remember { mutableLongStateOf(0L) }
    var entryType by remember { mutableStateOf("EXPENSE") }
    var amountInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DefaultExpenseCategories.first()) }
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethods.first()) }
    var dateInput by remember { mutableStateOf(todayStr) }
    var noteInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var formSuccessMsg by remember { mutableStateOf<String?>(null) }

    // Custom Category creator state
    var showAddCategoryRow by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    // Budget editor & Google Sheet DB panel state
    var showBudgetManager by remember { mutableStateOf(false) }
    var budgetCategorySelected by remember { mutableStateOf(DefaultExpenseCategories.first()) }
    var budgetLimitInput by remember { mutableStateOf("") }
    var budgetSavedFeedback by remember { mutableStateOf<String?>(null) }
    var showGoogleSheetPanel by remember { mutableStateOf(false) }
    var sheetUrlInput by remember(googleSheetUrl) { mutableStateOf(googleSheetUrl) }
    var showSetupSteps by remember { mutableStateOf(false) }

    // Filter & Search state
    var filterMonth by remember { mutableStateOf("ALL") }
    var filterCategory by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    // Dashboard Calculations (uses current month if filterMonth == "ALL", or selected month)
    val activeMonthForDashboard = if (filterMonth == "ALL") currentMonthStr else filterMonth
    val monthTransactions = remember(transactions, activeMonthForDashboard) {
        transactions.filter { it.monthStr == activeMonthForDashboard }
    }
    val monthlyIncome = remember(monthTransactions) {
        monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    val monthlyExpense = remember(monthTransactions) {
        monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }
    val monthlyIncomeCount = remember(monthTransactions) {
        monthTransactions.count { it.type == "INCOME" }
    }
    val monthlyExpenseCount = remember(monthTransactions) {
        monthTransactions.count { it.type == "EXPENSE" }
    }

    // Total All-Time Balance (Cash / Bank / bKash-Nagad)
    val totalIncomeAll = remember(transactions) {
        transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    val totalExpenseAll = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }
    val netBalanceAll = totalIncomeAll - totalExpenseAll

    val cashBalance = remember(transactions) {
        transactions.filter { normalizePaymentMethod(it.paymentMethod) == "Cash" }
            .sumOf { if (it.type == "INCOME") it.amount else -it.amount }
    }
    val bankBalance = remember(transactions) {
        transactions.filter { normalizePaymentMethod(it.paymentMethod) == "Bank" }
            .sumOf { if (it.type == "INCOME") it.amount else -it.amount }
    }
    val mobileWalletBalance = remember(transactions) {
        transactions.filter { normalizePaymentMethod(it.paymentMethod) == "bKash/Nagad" }
            .sumOf { if (it.type == "INCOME") it.amount else -it.amount }
    }

    // Expense breakdown by category for the active month
    val categoryExpenseMap = remember(monthTransactions, expenseCategories) {
        val map = linkedMapOf<String, Double>()
        expenseCategories.forEach { cat ->
            val sum = monthTransactions
                .filter { it.type == "EXPENSE" && normalizeCategoryName(it.category) == cat }
                .sumOf { it.amount }
            if (sum > 0.0) {
                map[cat] = sum
            }
        }
        monthTransactions.filter { it.type == "EXPENSE" }.forEach { tx ->
            val normCat = normalizeCategoryName(tx.category)
            if (!map.containsKey(normCat)) {
                map[normCat] = (map[normCat] ?: 0.0) + tx.amount
            }
        }
        map
    }

    val budgetMap = remember(budgets) {
        budgets.associate { normalizeCategoryName(it.category) to it.monthlyLimit }
    }

    // Budget alerts (>= 80% warning or >= 100% exceeded)
    val budgetAlerts = remember(monthTransactions, budgetMap, expenseCategories) {
        val alerts = mutableListOf<Pair<String, Boolean>>()
        val allCatsToCheck = (expenseCategories + budgetMap.keys).distinct()
        for (cat in allCatsToCheck) {
            val limit = budgetMap[cat] ?: 0.0
            if (limit > 0.0) {
                val spent = monthTransactions
                    .filter { it.type == "EXPENSE" && normalizeCategoryName(it.category) == cat }
                    .sumOf { it.amount }
                val ratio = (spent / limit) * 100.0
                if (ratio >= 100.0) {
                    alerts.add(
                        "Budget Exceeded ($cat): TK ${formatAmount(spent)} / Limit TK ${formatAmount(limit)} (${ratio.toInt()}%)" to true
                    )
                } else if (ratio >= 80.0) {
                    alerts.add(
                        "Budget Warning ($cat): ${ratio.toInt()}% of monthly limit used (TK ${formatAmount(spent)} / TK ${formatAmount(limit)})" to false
                    )
                }
            }
        }
        alerts
    }

    // Available months for filtering
    val availableMonths = remember(transactions, currentMonthStr) {
        (listOf("ALL", currentMonthStr) + transactions.map { it.monthStr }).distinct()
    }

    // Filtered transactions list
    val filteredTransactions = remember(transactions, filterMonth, filterCategory, searchQuery) {
        transactions.filter { tx ->
            val normCat = normalizeCategoryName(tx.category)
            val normMethod = normalizePaymentMethod(tx.paymentMethod)
            val monthMatch = filterMonth == "ALL" || tx.monthStr == filterMonth
            val catMatch = filterCategory == "ALL" || normCat == filterCategory
            val queryMatch = searchQuery.isBlank() ||
                tx.note.contains(searchQuery, ignoreCase = true) ||
                normCat.contains(searchQuery, ignoreCase = true) ||
                normMethod.contains(searchQuery, ignoreCase = true) ||
                tx.dateStr.contains(searchQuery, ignoreCase = true)
            monthMatch && catMatch && queryMatch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalVoid)
            .testTag("personal_finance_section")
    ) {
        // =========================================================================
        // DEDICATED TOP HEADER BAR WITH BUDGET & EXIT BUTTONS
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalHeaderBg)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(EmeraldBadgeBg)
                            .border(1.dp, PhosphorEmerald.copy(alpha = 0.6f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = PhosphorEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "SMART PERSONAL FINANCE",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGoogleSheetConnected) {
                                "Google Sheet DB: Connected • ${transactions.size} Records"
                            } else {
                                "Active Month: $activeMonthForDashboard • ${transactions.size} Records"
                            },
                            color = if (isGoogleSheetConnected) PhosphorEmerald else SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { showGoogleSheetPanel = !showGoogleSheetPanel },
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("toggle_google_sheet_panel_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            showGoogleSheetPanel -> PhosphorEmerald
                            isGoogleSheetConnected -> EmeraldBadgeBg
                            else -> CyanBadgeBg
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                showGoogleSheetPanel || isGoogleSheetConnected -> PhosphorEmerald
                                else -> CyberCyan.copy(alpha = 0.6f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isGoogleSheetConnected) Icons.Outlined.CloudDone else Icons.Outlined.TableChart,
                                contentDescription = "Google Sheet Database",
                                tint = when {
                                    showGoogleSheetPanel -> Color.Black
                                    isGoogleSheetConnected -> PhosphorEmerald
                                    else -> CyberCyan
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isGoogleSheetConnected) "Sheet ON" else "G-Sheet",
                                color = if (showGoogleSheetPanel) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = { showBudgetManager = !showBudgetManager },
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("toggle_budget_manager_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (showBudgetManager) PhosphorEmerald else CyanBadgeBg,
                        border = BorderStroke(
                            1.dp,
                            if (showBudgetManager) PhosphorEmerald else CyberCyan.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PieChart,
                                contentDescription = "Set Budget",
                                tint = if (showBudgetManager) Color.Black else CyberCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Budget",
                                color = if (showBudgetManager) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onExitClick,
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("exit_smart_finance_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = RedButtonBg,
                        border = BorderStroke(1.dp, RedButtonBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Exit Smart Finance",
                                tint = ThreatRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Exit",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Smart Section Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0F1D))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickChoiceChip(
                    label = "All Sections",
                    selected = activeSectionTab == FinanceSectionTab.ALL && !showGoogleSheetPanel,
                    accentColor = PhosphorEmerald,
                    onClick = {
                        activeSectionTab = FinanceSectionTab.ALL
                        showGoogleSheetPanel = false
                    }
                )
                QuickChoiceChip(
                    label = if (editingId > 0L) "Edit Entry (#$editingId)" else "+ Add Entry",
                    selected = activeSectionTab == FinanceSectionTab.ENTRY,
                    accentColor = CyberCyan,
                    onClick = {
                        activeSectionTab = FinanceSectionTab.ENTRY
                        showGoogleSheetPanel = false
                    }
                )
                QuickChoiceChip(
                    label = "Chart & Budgets",
                    selected = activeSectionTab == FinanceSectionTab.ANALYTICS,
                    accentColor = AmberWarning,
                    onClick = {
                        activeSectionTab = FinanceSectionTab.ANALYTICS
                        showGoogleSheetPanel = false
                    }
                )
                QuickChoiceChip(
                    label = "Ledger (${filteredTransactions.size})",
                    selected = activeSectionTab == FinanceSectionTab.LEDGER,
                    accentColor = CyberCyan,
                    onClick = {
                        activeSectionTab = FinanceSectionTab.LEDGER
                        showGoogleSheetPanel = false
                    }
                )
                QuickChoiceChip(
                    label = if (isGoogleSheetConnected) "Google Sheet DB (ON)" else "Google Sheet DB",
                    selected = activeSectionTab == FinanceSectionTab.GOOGLE_SHEET || showGoogleSheetPanel,
                    accentColor = PhosphorEmerald,
                    onClick = {
                        if (activeSectionTab == FinanceSectionTab.GOOGLE_SHEET || showGoogleSheetPanel) {
                            activeSectionTab = FinanceSectionTab.ALL
                            showGoogleSheetPanel = false
                        } else {
                            activeSectionTab = FinanceSectionTab.GOOGLE_SHEET
                            showGoogleSheetPanel = true
                        }
                    }
                )
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TerminalBorder)
            )
        }

        // =========================================================================
        // FULL-SCREEN SCROLLABLE FINANCE CONTENT
        // =========================================================================
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // =========================================================================
            // 0. GOOGLE SHEET CLOUD DATABASE SETUP & TWO-WAY LIVE SYNC PANEL
            // =========================================================================
            AnimatedVisibility(
                visible = showGoogleSheetPanel || activeSectionTab == FinanceSectionTab.GOOGLE_SHEET
            ) {
                GoogleSheetDatabaseSyncCard(
                    sheetUrlInput = sheetUrlInput,
                    onSheetUrlChange = { sheetUrlInput = it },
                    isConnected = isGoogleSheetConnected,
                    isSyncing = isGoogleSheetSyncing,
                    syncMessage = googleSheetSyncMessage,
                    isSyncSuccess = isGoogleSheetSyncSuccess,
                    lastSyncTime = lastGoogleSheetSyncTime,
                    isAppsScriptCopied = isAppsScriptCopied,
                    showSetupSteps = showSetupSteps,
                    onToggleSetupSteps = { showSetupSteps = !showSetupSteps },
                    onCopyAppsScript = onCopyAppsScript,
                    onSaveAndConnect = { onSaveGoogleSheetUrl(sheetUrlInput) },
                    onPushAllToSheet = onPushAllToGoogleSheet,
                    onPullFromSheet = onPullFromGoogleSheet,
                    onDisconnect = {
                        sheetUrlInput = ""
                        onSaveGoogleSheetUrl("")
                    }
                )
            }

            // 1. EXECUTIVE SMART DASHBOARD & CHART
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerminalCardBg)
                    .border(1.dp, PhosphorEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Balance Banner (No truncation!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(TerminalCardElevated)
                        .border(
                            1.dp,
                            if (netBalanceAll >= 0.0) CyberCyan.copy(alpha = 0.5f) else ThreatRed.copy(alpha = 0.6f),
                            RoundedCornerShape(11.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("finance_current_balance_card"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "CURRENT AVAILABLE BALANCE",
                            color = SlateMuted,
                            fontSize = 10.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${if (netBalanceAll < 0.0) "-" else ""}TK ${formatAmount(kotlin.math.abs(netBalanceAll))}",
                            color = if (netBalanceAll >= 0.0) Color.White else ThreatRed,
                            fontSize = 22.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    val badgeLabel = when {
                        netBalanceAll > 0.0 -> "SURPLUS"
                        netBalanceAll < 0.0 -> "DEFICIT"
                        else -> "BALANCED"
                    }
                    val badgeColor = when {
                        netBalanceAll > 0.0 -> PhosphorEmerald
                        netBalanceAll < 0.0 -> ThreatRed
                        else -> CyberCyan
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // 2 Spacious Monthly Stat Cards: Monthly Income | Monthly Expense
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinanceStatTile(
                        label = "MONTHLY INCOME ($activeMonthForDashboard)",
                        value = "+TK ${formatAmount(monthlyIncome)}",
                        subtitle = "$monthlyIncomeCount income record(s)",
                        accentColor = PhosphorEmerald,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finance_monthly_income_card")
                    )
                    val expRatioText = if (monthlyIncome > 0.0) {
                        "${((monthlyExpense / monthlyIncome) * 100.0).toInt()}% of income"
                    } else {
                        "$monthlyExpenseCount expense record(s)"
                    }
                    FinanceStatTile(
                        label = "MONTHLY EXPENSE ($activeMonthForDashboard)",
                        value = "-TK ${formatAmount(monthlyExpense)}",
                        subtitle = expRatioText,
                        accentColor = ThreatRed,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finance_monthly_expense_card")
                    )
                }

                // Wallet Breakdown Row: Cash | Bank | bKash/Nagad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletMethodMiniPill(
                        label = "Cash",
                        amount = cashBalance,
                        color = PhosphorEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    WalletMethodMiniPill(
                        label = "Bank",
                        amount = bankBalance,
                        color = CyberCyan,
                        modifier = Modifier.weight(1f)
                    )
                    WalletMethodMiniPill(
                        label = "bKash/Nagad",
                        amount = mobileWalletBalance,
                        color = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Budget Alerts Banner (>= 80% warning or >= 100% exceeded)
                if (budgetAlerts.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (budgetAlerts.any { it.second }) RedButtonBg else AmberBadgeBg)
                            .border(
                                1.dp,
                                if (budgetAlerts.any { it.second }) ThreatRed else AmberWarning,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp)
                            .testTag("finance_budget_alert_banner"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        budgetAlerts.forEach { (msg, isExceeded) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isExceeded) ThreatRed else AmberWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = msg,
                                    color = if (isExceeded) ThreatRed else AmberWarning,
                                    fontSize = 12.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Monthly Budget Limit Setter Panel (Expandable or visible in ANALYTICS tab)
                AnimatedVisibility(visible = showBudgetManager || activeSectionTab == FinanceSectionTab.ANALYTICS) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalCardElevated)
                            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                            .testTag("budget_manager_panel"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Set Monthly Budget Limit per Category (Alerts at 80% & 100%)",
                            color = CyanLight,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            expenseCategories.forEach { cat ->
                                val isSel = budgetCategorySelected == cat
                                val existingLimit = budgetMap[cat]
                                Surface(
                                    onClick = {
                                        budgetCategorySelected = cat
                                        budgetLimitInput = existingLimit?.toInt()?.toString().orEmpty()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) CyberCyan.copy(alpha = 0.22f) else TerminalCardBg,
                                    border = BorderStroke(1.dp, if (isSel) CyberCyan else TerminalBorder)
                                ) {
                                    Text(
                                        text = if (existingLimit != null && existingLimit > 0) {
                                            "$cat (TK ${formatAmount(existingLimit)})"
                                        } else {
                                            cat
                                        },
                                        color = if (isSel) Color.White else SlateText,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = budgetLimitInput,
                                onValueChange = { budgetLimitInput = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_budget_limit"),
                                placeholder = {
                                    Text(
                                        text = "Monthly limit for $budgetCategorySelected (TK)",
                                        color = SlateDim,
                                        fontSize = 12.sp,
                                        fontFamily = CleanUiFontFamily
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontFamily = CleanUiFontFamily
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = TerminalInputBg,
                                    unfocusedContainerColor = TerminalInputBg,
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = TerminalBorder
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )

                            Button(
                                onClick = {
                                    val limitVal = parseCleanAmount(budgetLimitInput) ?: 0.0
                                    onSaveBudget(budgetCategorySelected, limitVal)
                                    budgetSavedFeedback = if (limitVal > 0.0) {
                                        "Saved $budgetCategorySelected limit: TK ${formatAmount(limitVal)}"
                                    } else {
                                        "Cleared monthly limit for $budgetCategorySelected"
                                    }
                                    budgetLimitInput = ""
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("save_budget_limit_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberCyan,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(
                                    text = "Save Limit",
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (!budgetSavedFeedback.isNullOrBlank()) {
                            Text(
                                text = budgetSavedFeedback!!,
                                color = PhosphorEmerald,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Colorful Chart & Category Percentage Breakdown
                if (activeSectionTab == FinanceSectionTab.ALL || activeSectionTab == FinanceSectionTab.ANALYTICS) {
                    CategoryBreakdownChartCard(
                        categoryExpenseMap = categoryExpenseMap,
                        monthlyIncome = monthlyIncome,
                        monthlyExpense = monthlyExpense,
                        budgetMap = budgetMap
                    )
                }
            }

            // =========================================================================
            // 2. EASY INCOME & EXPENSE ENTRY FORM (100% Aligned Headers & Inputs)
            // =========================================================================
            if (activeSectionTab == FinanceSectionTab.ALL || activeSectionTab == FinanceSectionTab.ENTRY) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TerminalCardBg)
                        .border(
                            1.dp,
                            if (editingId > 0L) CyberCyan else TerminalBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(16.dp)
                        .testTag("finance_entry_form_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (editingId > 0L) "Edit Transaction #$editingId" else "Add New Transaction",
                                color = if (editingId > 0L) CyberCyan else Color.White,
                                fontSize = 15.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Select Expense or Income, enter amount, payment method & category",
                                color = SlateMuted,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        }

                        if (editingId > 0L) {
                            Surface(
                                onClick = {
                                    editingId = 0L
                                    amountInput = ""
                                    noteInput = ""
                                    formError = null
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = RedButtonBg,
                                border = BorderStroke(1.dp, RedButtonBorder)
                            ) {
                                Text(
                                    text = "Cancel Edit",
                                    color = ThreatRed,
                                    fontSize = 11.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Toggle: Expense (-) vs Income (+)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isExpense = entryType == "EXPENSE"
                        Surface(
                            onClick = {
                                entryType = "EXPENSE"
                                if (selectedCategory !in expenseCategories) {
                                    selectedCategory = expenseCategories.first()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("type_expense_tab"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (isExpense) ThreatRed.copy(alpha = 0.2f) else TerminalCardElevated,
                            border = BorderStroke(1.dp, if (isExpense) ThreatRed else TerminalBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = "Expense (-)",
                                    color = if (isExpense) ThreatRed else SlateText,
                                    fontSize = 13.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                entryType = "INCOME"
                                if (selectedCategory !in incomeCategories) {
                                    selectedCategory = incomeCategories.first()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("type_income_tab"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (!isExpense) EmeraldBadgeBg else TerminalCardElevated,
                            border = BorderStroke(1.dp, if (!isExpense) PhosphorEmerald else TerminalBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = "Income (+)",
                                    color = if (!isExpense) PhosphorEmerald else SlateText,
                                    fontSize = 13.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Amount & Date Row (Explicit top labels so both input boxes align 100% evenly!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Amount (TK):",
                                color = SlateText,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = {
                                    amountInput = it
                                    formError = null
                                    formSuccessMsg = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finance_amount_input"),
                                placeholder = {
                                    Text(
                                        text = "e.g. 1200",
                                        color = SlateDim,
                                        fontSize = 13.sp,
                                        fontFamily = CleanUiFontFamily
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = TerminalInputBg,
                                    unfocusedContainerColor = TerminalInputBg,
                                    focusedBorderColor = PhosphorEmerald,
                                    unfocusedBorderColor = TerminalBorder
                                ),
                                shape = RoundedCornerShape(9.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Date (YYYY-MM-DD):",
                                color = SlateText,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = dateInput,
                                onValueChange = { dateInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finance_date_input"),
                                placeholder = {
                                    Text(
                                        text = todayStr,
                                        color = SlateDim,
                                        fontSize = 13.sp,
                                        fontFamily = CleanUiFontFamily
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = TerminalInputBg,
                                    unfocusedContainerColor = TerminalInputBg,
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = TerminalBorder
                                ),
                                shape = RoundedCornerShape(9.dp)
                            )
                        }
                    }

                    // Quick Amount & Date Presets Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickChoiceChip(
                            label = "Today",
                            selected = dateInput == todayStr,
                            accentColor = CyberCyan,
                            onClick = { dateInput = todayStr }
                        )
                        QuickChoiceChip(
                            label = "Yesterday",
                            selected = dateInput == yesterdayStr,
                            accentColor = CyberCyan,
                            onClick = { dateInput = yesterdayStr }
                        )
                        listOf(100, 500, 1000, 5000).forEach { preset ->
                            QuickChoiceChip(
                                label = "+TK $preset",
                                selected = false,
                                accentColor = PhosphorEmerald,
                                onClick = {
                                    val current = parseCleanAmount(amountInput) ?: 0.0
                                    val nextVal = current + preset
                                    amountInput = nextVal.toLong().toString()
                                    formError = null
                                }
                            )
                        }
                        if (amountInput.isNotBlank()) {
                            QuickChoiceChip(
                                label = "Clear",
                                selected = false,
                                accentColor = ThreatRed,
                                onClick = {
                                    amountInput = ""
                                    formError = null
                                }
                            )
                        }
                    }

                    // Payment Method Selection (Cash, Bank, bKash/Nagad)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Payment Method:",
                            color = SlateText,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PaymentMethods.forEach { method ->
                                val isSelected = selectedPaymentMethod == method
                                Surface(
                                    onClick = { selectedPaymentMethod = method },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) CyanBadgeBg else TerminalCardElevated,
                                    border = BorderStroke(1.dp, if (isSelected) CyberCyan else TerminalBorder)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = method,
                                            color = if (isSelected) Color.White else SlateText,
                                            fontSize = 11.sp,
                                            fontFamily = CleanUiFontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Category Selection + Custom Category Addition
                    val activeCategories = if (entryType == "EXPENSE") expenseCategories else incomeCategories
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (entryType == "EXPENSE") "Expense Category:" else "Income Category:",
                                color = SlateText,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )

                            Surface(
                                onClick = { showAddCategoryRow = !showAddCategoryRow },
                                modifier = Modifier.testTag("add_custom_category_toggle"),
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldBadgeBg,
                                border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = PhosphorEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Add Category",
                                        color = PhosphorEmerald,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeCategories.forEach { cat ->
                                val isSelected = selectedCategory == cat
                                val catColor = if (entryType == "EXPENSE") categoryColorFor(cat) else PhosphorEmerald
                                QuickChoiceChip(
                                    label = cat,
                                    selected = isSelected,
                                    accentColor = catColor,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }

                        AnimatedVisibility(visible = showAddCategoryRow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newCategoryInput,
                                    onValueChange = { newCategoryInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_category_input"),
                                    placeholder = {
                                        Text(
                                            text = "Enter custom category (e.g. Medical, Education)",
                                            color = SlateDim,
                                            fontSize = 12.sp
                                        )
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontFamily = CleanUiFontFamily
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = TerminalInputBg,
                                        unfocusedContainerColor = TerminalInputBg,
                                        focusedBorderColor = PhosphorEmerald,
                                        unfocusedBorderColor = TerminalBorder
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                Button(
                                    onClick = {
                                        val clean = newCategoryInput.trim()
                                        if (clean.isNotBlank()) {
                                            onAddCustomCategory(clean, entryType)
                                            selectedCategory = clean
                                            newCategoryInput = ""
                                            showAddCategoryRow = false
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("save_custom_category_button"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PhosphorEmerald,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text(
                                        text = "Add",
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Short Note Input
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Short Note (Optional):",
                            color = SlateText,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("finance_note_input"),
                            placeholder = {
                                Text(
                                    text = "Write a short note (e.g. groceries, electricity bill, salary)...",
                                    color = SlateDim,
                                    fontSize = 12.sp,
                                    fontFamily = CleanUiFontFamily
                                )
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontFamily = CleanUiFontFamily
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = TerminalInputBg,
                                unfocusedContainerColor = TerminalInputBg,
                                focusedBorderColor = PhosphorEmerald,
                                unfocusedBorderColor = TerminalBorder
                            ),
                            shape = RoundedCornerShape(9.dp)
                        )
                    }

                    if (!formError.isNullOrBlank()) {
                        Text(
                            text = formError!!,
                            color = ThreatRed,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("finance_form_error")
                        )
                    }

                    if (!formSuccessMsg.isNullOrBlank()) {
                        Text(
                            text = formSuccessMsg!!,
                            color = PhosphorEmerald,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            val parsedAmount = parseCleanAmount(amountInput)
                            if (parsedAmount == null || parsedAmount <= 0.0) {
                                formError = "Please enter a valid amount greater than 0 (e.g. 500)."
                                return@Button
                            }
                            onSaveTransaction(
                                editingId,
                                entryType,
                                parsedAmount,
                                selectedCategory,
                                selectedPaymentMethod,
                                dateInput,
                                noteInput
                            )
                            formSuccessMsg = if (editingId > 0L) {
                                "Transaction updated successfully!"
                            } else {
                                "Saved TK ${formatAmount(parsedAmount)} ($selectedCategory) to database!"
                            }
                            editingId = 0L
                            amountInput = ""
                            noteInput = ""
                            formError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("finance_save_entry_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            text = if (editingId > 0L) "Update Transaction" else "Save Transaction",
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // =========================================================================
            // 3. TRANSACTIONS LIST, FILTERS, SEARCH & REPORT EXPORT
            // =========================================================================
            if (activeSectionTab == FinanceSectionTab.ALL || activeSectionTab == FinanceSectionTab.LEDGER) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TerminalCardBg)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Transactions & Reports (${filteredTransactions.size})",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Filter by month or category, edit/delete, or export statement",
                                color = SlateMuted,
                                fontSize = 11.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    onDownloadReport(filteredTransactions, filterMonth, filterCategory)
                                },
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("finance_download_report_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldBadgeBg,
                                border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = "Download Finance Report",
                                        tint = PhosphorEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Download",
                                        color = PhosphorEmerald,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    onShareReport(filteredTransactions, filterMonth, filterCategory)
                                },
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("finance_share_report_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = CyanBadgeBg,
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Share Finance Report",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Share",
                                        color = CyberCyan,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Month Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Month:",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        availableMonths.forEach { m ->
                            QuickChoiceChip(
                                label = if (m == "ALL") "All Months" else m,
                                selected = filterMonth == m,
                                accentColor = CyberCyan,
                                onClick = { filterMonth = m }
                            )
                        }
                    }

                    // Category Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Category:",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        QuickChoiceChip(
                            label = "All Categories",
                            selected = filterCategory == "ALL",
                            accentColor = PhosphorEmerald,
                            onClick = { filterCategory = "ALL" }
                        )
                        allCategories.forEach { cat ->
                            QuickChoiceChip(
                                label = cat,
                                selected = filterCategory == cat,
                                accentColor = categoryColorFor(cat),
                                onClick = { filterCategory = cat }
                            )
                        }
                    }

                    // Search box
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("finance_search_input"),
                        placeholder = {
                            Text(
                                text = "Search by note, category, date, or payment method...",
                                color = SlateDim,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = CleanUiFontFamily
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TerminalInputBg,
                            unfocusedContainerColor = TerminalInputBg,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = TerminalBorder
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Filtered Summary Strip
                    val filteredIncome = filteredTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val filteredExpense = filteredTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(TerminalCardElevated)
                            .border(1.dp, TerminalBorder, RoundedCornerShape(9.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filterCategory == "ALL") {
                                "Filtered Summary:"
                            } else {
                                "$filterCategory Total:"
                            },
                            color = SlateText,
                            fontSize = 12.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (filteredIncome > 0.0 || filterCategory == "ALL") {
                                Text(
                                    text = "In: +TK ${formatAmount(filteredIncome)}",
                                    color = PhosphorEmerald,
                                    fontSize = 12.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "Out: -TK ${formatAmount(filteredExpense)}",
                                color = ThreatRed,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Transaction Items List
                    if (filteredTransactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(TerminalCardElevated)
                                .padding(vertical = 22.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No transactions recorded yet. Enter an amount above and tap 'Save Transaction'.",
                                color = SlateMuted,
                                fontSize = 12.sp,
                                fontFamily = CleanUiFontFamily
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredTransactions.forEach { tx ->
                                val isIncome = tx.type == "INCOME"
                                val displayCat = normalizeCategoryName(tx.category)
                                val displayMethod = normalizePaymentMethod(tx.paymentMethod)
                                val accent = if (isIncome) PhosphorEmerald else categoryColorFor(displayCat)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(TerminalCardElevated)
                                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("finance_tx_item_${tx.id}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = displayCat,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontFamily = CleanUiFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "• $displayMethod",
                                                color = CyanLight,
                                                fontSize = 11.sp,
                                                fontFamily = CleanUiFontFamily
                                            )
                                        }

                                        if (tx.note.isNotBlank()) {
                                            Text(
                                                text = tx.note,
                                                color = SlateText,
                                                fontSize = 12.sp,
                                                fontFamily = CleanUiFontFamily
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Date: ${tx.dateStr}",
                                                color = SlateMuted,
                                                fontSize = 10.sp,
                                                fontFamily = CleanUiFontFamily
                                            )
                                            val isRowSynced = tx.syncStatus == "SYNCED"
                                            val syncBadgeColor = when (tx.syncStatus) {
                                                "SYNCED" -> PhosphorEmerald
                                                "PENDING" -> AmberWarning
                                                else -> SlateMuted
                                            }
                                            val syncBadgeText = when (tx.syncStatus) {
                                                "SYNCED" -> "SHEET SYNCED"
                                                "PENDING" -> "SYNC PENDING"
                                                else -> "LOCAL DB"
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(syncBadgeColor.copy(alpha = if (isRowSynced) 0.16f else 0.1f))
                                                    .border(
                                                        0.5.dp,
                                                        syncBadgeColor.copy(alpha = 0.5f),
                                                        RoundedCornerShape(4.dp)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = syncBadgeText,
                                                    color = syncBadgeColor,
                                                    fontSize = 8.sp,
                                                    fontFamily = CleanUiFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${if (isIncome) "+" else "-"}TK ${formatAmount(tx.amount)}",
                                            color = if (isIncome) PhosphorEmerald else ThreatRed,
                                            fontSize = 13.sp,
                                            fontFamily = CleanUiFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        )

                                        IconButton(
                                            onClick = {
                                                editingId = tx.id
                                                entryType = tx.type
                                                amountInput = if (tx.amount % 1.0 == 0.0) {
                                                    tx.amount.toLong().toString()
                                                } else {
                                                    tx.amount.toString()
                                                }
                                                selectedCategory = displayCat
                                                selectedPaymentMethod = displayMethod
                                                dateInput = tx.dateStr
                                                noteInput = tx.note
                                                formError = null
                                                formSuccessMsg = null
                                                if (activeSectionTab == FinanceSectionTab.LEDGER) {
                                                    activeSectionTab = FinanceSectionTab.ENTRY
                                                }
                                                coroutineScope.launch {
                                                    scrollState.animateScrollTo(0)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("edit_tx_button_${tx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Edit Transaction",
                                                tint = CyberCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteTransaction(tx.id) },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("delete_tx_button_${tx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete Transaction",
                                                tint = ThreatRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Exit Button to return to CyberGuard page
            OutlinedButton(
                onClick = onExitClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("bottom_exit_smart_finance_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RedButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = null,
                    tint = ThreatRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Exit to CyberGuard",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun GoogleSheetDatabaseSyncCard(
    sheetUrlInput: String,
    onSheetUrlChange: (String) -> Unit,
    isConnected: Boolean,
    isSyncing: Boolean,
    syncMessage: String?,
    isSyncSuccess: Boolean,
    lastSyncTime: String,
    isAppsScriptCopied: Boolean,
    showSetupSteps: Boolean,
    onToggleSetupSteps: () -> Unit,
    onCopyAppsScript: () -> Unit,
    onSaveAndConnect: () -> Unit,
    onPushAllToSheet: () -> Unit,
    onPullFromSheet: () -> Unit,
    onDisconnect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TerminalCardBg)
            .border(
                1.dp,
                if (isConnected) PhosphorEmerald.copy(alpha = 0.65f) else CyberCyan.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp)
            )
            .padding(16.dp)
            .testTag("google_sheet_db_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isConnected) EmeraldBadgeBg else CyanBadgeBg)
                        .border(
                            1.dp,
                            if (isConnected) PhosphorEmerald else CyberCyan,
                            RoundedCornerShape(9.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Outlined.CloudDone else Icons.Outlined.TableChart,
                        contentDescription = null,
                        tint = if (isConnected) PhosphorEmerald else CyberCyan,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "GOOGLE SHEET CLOUD DATABASE",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isConnected) {
                            if (lastSyncTime.isNotBlank()) "Auto-Sync Active • Last Sync: $lastSyncTime"
                            else "Auto-Sync Active • Every new entry saves to Google Sheet"
                        } else {
                            "Connect your Google Sheet to auto-save & sync all records"
                        },
                        color = if (isConnected) PhosphorEmerald else SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = CleanUiFontFamily
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isConnected) EmeraldBadgeBg else CyanBadgeBg)
                    .border(
                        1.dp,
                        if (isConnected) PhosphorEmerald.copy(alpha = 0.6f) else CyberCyan.copy(alpha = 0.5f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        isSyncing -> "SYNCING..."
                        isConnected -> "CONNECTED"
                        else -> "SETUP"
                    },
                    color = if (isConnected) PhosphorEmerald else CyberCyan,
                    fontSize = 10.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // 1-Click Copy Apps Script & Setup Guide Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCopyAppsScript,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("copy_apps_script_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAppsScriptCopied) PhosphorEmerald else CyberCyan,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isAppsScriptCopied) "Script Code Copied!" else "1. Copy Apps Script Code",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onToggleSetupSteps,
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("toggle_sheet_setup_guide_button"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanLight),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (showSetupSteps) "Hide Guide" else "How to Connect",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        AnimatedVisibility(visible = showSetupSteps) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalCardElevated)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "30-Second Google Sheet Database Setup:",
                    color = CyanLight,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "1. Tap '1. Copy Apps Script Code' above.",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
                Text(
                    text = "2. Open any Google Sheet -> Extensions -> Apps Script, replace any code with the copied script, and click Save.",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
                Text(
                    text = "3. Click Deploy -> New deployment -> Select type: Web app -> Set 'Who has access' to 'Anyone' -> Click Deploy.",
                    color = SlateText,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily
                )
                Text(
                    text = "4. Copy the Web App URL (https://script.google.com/macros/s/.../exec), paste it below, and tap 'Save & Connect'.",
                    color = PhosphorEmerald,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Google Sheet Web App URL Input
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "GOOGLE SHEET WEB APP URL (APPS SCRIPT ENDPOINT)",
                color = SlateMuted,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = sheetUrlInput,
                onValueChange = onSheetUrlChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_google_sheet_url"),
                placeholder = {
                    Text(
                        text = "https://script.google.com/macros/s/.../exec",
                        color = SlateDim,
                        fontSize = 12.sp,
                        fontFamily = CleanUiFontFamily
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = CleanUiFontFamily
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TerminalInputBg,
                    unfocusedContainerColor = TerminalInputBg,
                    focusedBorderColor = PhosphorEmerald,
                    unfocusedBorderColor = TerminalBorder
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        // Save & Connect + Two-Way Sync Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSaveAndConnect,
                enabled = !isSyncing,
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 46.dp)
                    .testTag("save_google_sheet_url_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhosphorEmerald,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = if (isConnected) "Update & Sync" else "Save & Connect",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onPushAllToSheet,
                enabled = !isSyncing,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .testTag("push_all_to_sheet_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Push All",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onPullFromSheet,
                enabled = !isSyncing,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .testTag("pull_from_sheet_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = AmberWarning,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pull Sheet",
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        if (isConnected) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    onClick = onDisconnect,
                    shape = RoundedCornerShape(6.dp),
                    color = RedButtonBg,
                    border = BorderStroke(1.dp, RedButtonBorder)
                ) {
                    Text(
                        text = "Disconnect Google Sheet",
                        color = ThreatRed,
                        fontSize = 10.sp,
                        fontFamily = CleanUiFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (!syncMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSyncSuccess) EmeraldBadgeBg else RedButtonBg)
                    .border(
                        1.dp,
                        if (isSyncSuccess) PhosphorEmerald.copy(alpha = 0.6f) else ThreatRed.copy(alpha = 0.6f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("google_sheet_sync_status_message")
            ) {
                Text(
                    text = syncMessage,
                    color = if (isSyncSuccess) PhosphorEmerald else ThreatRed,
                    fontSize = 11.sp,
                    fontFamily = CleanUiFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownChartCard(
    categoryExpenseMap: Map<String, Double>,
    monthlyIncome: Double,
    monthlyExpense: Double,
    budgetMap: Map<String, Double>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalCardElevated)
            .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
            .padding(12.dp)
            .testTag("finance_chart_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val hasIncome = monthlyIncome > 0.0
        val spentOfIncomePct = if (hasIncome) {
            ((monthlyExpense / monthlyIncome) * 100.0).coerceIn(0.0, 999.0).toInt()
        } else {
            0
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Category Expense Breakdown & Chart",
                color = Color.White,
                fontSize = 13.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    hasIncome -> "$spentOfIncomePct% of Income Spent"
                    monthlyExpense > 0.0 -> "Total: TK ${formatAmount(monthlyExpense)}"
                    else -> "0% Spent"
                },
                color = if (hasIncome && spentOfIncomePct >= 90) ThreatRed else PhosphorEmerald,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (categoryExpenseMap.isEmpty()) {
            Text(
                text = "Add expenses below to view the colorful donut chart and category spending shares.",
                color = SlateMuted,
                fontSize = 11.sp,
                fontFamily = CleanUiFontFamily
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Multi-segment Normalized 360-degree Donut Chart
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(88.dp)) {
                        val strokeWidth = 14.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = Color(0xFF1A2438),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )

                        val totalExp = categoryExpenseMap.values.sum().coerceAtLeast(1.0)
                        var currentStartAngle = -90f
                        categoryExpenseMap.entries.forEach { (cat, amt) ->
                            val exactSweep = ((amt / totalExp) * 360.0).toFloat()
                            if (exactSweep > 0.5f) {
                                drawArc(
                                    color = categoryColorFor(cat),
                                    startAngle = currentStartAngle,
                                    sweepAngle = exactSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                currentStartAngle += exactSweep
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hasIncome) "$spentOfIncomePct%" else "100%",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = CleanUiFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (hasIncome) "OF INC" else "SHARE",
                            color = SlateMuted,
                            fontSize = 9.sp,
                            fontFamily = CleanUiFontFamily
                        )
                    }
                }

                // Category Bars with % of Expense & % of Income + Budget Limit Status
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val totalExp = categoryExpenseMap.values.sum().coerceAtLeast(1.0)
                    categoryExpenseMap.entries.forEach { (cat, amt) ->
                        val pctOfExpense = ((amt / totalExp) * 100.0).toInt()
                        val pctLabel = if (hasIncome) {
                            val pctOfIncome = ((amt / monthlyIncome) * 100.0).toInt()
                            "$pctOfIncome% Inc • $pctOfExpense% Exp"
                        } else {
                            "$pctOfExpense% of Expense"
                        }
                        val barFraction = (amt / totalExp).toFloat().coerceIn(0.06f, 1f)
                        val catColor = categoryColorFor(cat)
                        val catLimit = budgetMap[cat] ?: 0.0

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Text(
                                        text = cat,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontFamily = CleanUiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (catLimit > 0.0) {
                                        "TK ${formatAmount(amt)} / ${formatAmount(catLimit)} ($pctLabel)"
                                    } else {
                                        "TK ${formatAmount(amt)} ($pctLabel)"
                                    },
                                    color = catColor,
                                    fontSize = 10.sp,
                                    fontFamily = CleanUiFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            LinearProgressIndicator(
                                progress = { barFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = catColor,
                                trackColor = Color(0xFF0A0F1D)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceStatTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalCardElevated)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = SlateMuted,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accentColor,
            fontSize = 16.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = SlateText,
            fontSize = 10.sp,
            fontFamily = CleanUiFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WalletMethodMiniPill(
    label: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TerminalCardElevated)
            .border(1.dp, TerminalBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                color = SlateMuted,
                fontSize = 10.sp,
                fontFamily = CleanUiFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${if (amount < 0.0) "-" else ""}TK ${formatAmount(kotlin.math.abs(amount))}",
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickChoiceChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else TerminalCardElevated,
        border = BorderStroke(1.dp, if (selected) accentColor else TerminalBorder)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else SlateText,
            fontSize = 11.sp,
            fontFamily = CleanUiFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun formatAmount(value: Double): String {
    return if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%,d", value.toLong())
    } else {
        String.format(Locale.US, "%,.2f", value)
    }
}
