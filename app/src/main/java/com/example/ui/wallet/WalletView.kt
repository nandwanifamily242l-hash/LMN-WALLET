package com.example.ui.wallet

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.WalletConfig
import com.example.data.model.WalletExpense
import com.example.ui.components.CategoryManageItem
import com.example.ui.components.ManageCategoriesDialog
import com.example.viewmodel.TaskViewModel
import com.example.viewmodel.UiState
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private enum class PieChartScope(val label: String) {
    SELECTED_DAY("Selected Day"),
    THIS_MONTH("This Month"),
    ALL_TIME("All Time")
}

private enum class ExpenseListScope(val label: String) {
    SELECTED_DAY("Day"),
    ALL_DAYS("All")
}

private data class CategorySlice(
    val category: String,
    val amount: Double,
    val percentage: Float,
    val color: Color
)

private val CATEGORY_PALETTE = listOf(
    Color(0xFFEF5350), // Coral Red
    Color(0xFF26A69A), // Teal
    Color(0xFF42A5F5), // Sky Blue
    Color(0xFFFFA726), // Warm Amber
    Color(0xFFAB47BC), // Violet
    Color(0xFF66BB6A), // Emerald
    Color(0xFFEC407A), // Rose
    Color(0xFF5C6BC0), // Indigo
    Color(0xFF8D6E63), // Warm Taupe
    Color(0xFF26C6DA)  // Cyan
)

private fun categoryColor(category: String): Color {
    val key = category.trim().lowercase()
    return when (key) {
        "food & dining" -> CATEGORY_PALETTE[0]
        "groceries" -> CATEGORY_PALETTE[5]
        "transport" -> CATEGORY_PALETTE[2]
        "bills & utilities" -> CATEGORY_PALETTE[4]
        "shopping" -> CATEGORY_PALETTE[6]
        "home & rent" -> CATEGORY_PALETTE[1]
        "health" -> CATEGORY_PALETTE[3]
        "entertainment" -> CATEGORY_PALETTE[7]
        "other" -> CATEGORY_PALETTE[8]
        else -> CATEGORY_PALETTE[abs(key.hashCode()) % CATEGORY_PALETTE.size]
    }
}

private fun formatCurrency(amount: Double, symbol: String): String {
    val formatter = DecimalFormat("#,##0.##")
    val absVal = abs(amount)
    val prefix = if (amount < 0) "-$symbol" else symbol
    return "$prefix${formatter.format(absVal)}"
}

private fun todayDateStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun offsetDateStr(daysOffset: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, daysOffset)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun prettyDateLabel(dateStr: String): String {
    val today = todayDateStr()
    val yesterday = offsetDateStr(-1)
    return when (dateStr) {
        today -> "Today"
        yesterday -> "Yesterday"
        else -> try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)
            if (parsed != null) SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(parsed) else dateStr
        } catch (_: Exception) {
            dateStr
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletView(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {
    val expensesState by viewModel.walletExpensesState.collectAsState()
    val walletConfig by viewModel.walletConfigState.collectAsState()
    val selectedDate by viewModel.selectedWalletDate.collectAsState()
    val selectedCategory by viewModel.selectedWalletCategory.collectAsState()

    val allExpenses = (expensesState as? UiState.Success)?.data ?: emptyList()
    val currency = walletConfig.currencySymbol.ifBlank { "₹" }

    var pieScope by remember { mutableStateOf(PieChartScope.SELECTED_DAY) }
    var listScope by remember { mutableStateOf(ExpenseListScope.SELECTED_DAY) }
    var selectedPieCategory by remember { mutableStateOf<String?>(null) }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var expenseToEdit by remember { mutableStateOf<WalletExpense?>(null) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availableCategories = remember(walletConfig, allExpenses) {
        val visibleDefaults = WalletExpense.DEFAULT_CATEGORIES.filterNot { def ->
            walletConfig.hiddenDefaultCategories.any { it.equals(def, ignoreCase = true) }
        }
        val fromExpenses = allExpenses.map { it.category }.filter { it.isNotBlank() }
        (visibleDefaults + walletConfig.customCategories + fromExpenses)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .ifEmpty { listOf("Other") }
    }

    val totalBalance = walletConfig.totalBalance
    val totalAllExpenses = remember(allExpenses) { allExpenses.sumOf { it.amount } }
    val selectedDayExpenses = remember(allExpenses, selectedDate) {
        allExpenses.filter { it.expenseDate == selectedDate }
    }
    val dailyExpenseSum = remember(selectedDayExpenses) { selectedDayExpenses.sumOf { it.amount } }
    val balanceLeft = totalBalance - totalAllExpenses

    val pieSourceExpenses = remember(allExpenses, selectedDate, pieScope) {
        when (pieScope) {
            PieChartScope.SELECTED_DAY -> allExpenses.filter { it.expenseDate == selectedDate }
            PieChartScope.THIS_MONTH -> {
                val monthPrefix = selectedDate.take(7)
                allExpenses.filter { it.expenseDate.startsWith(monthPrefix) }
            }
            PieChartScope.ALL_TIME -> allExpenses
        }
    }

    val pieSlices = remember(pieSourceExpenses) {
        val total = pieSourceExpenses.sumOf { it.amount }
        if (total <= 0.0) {
            emptyList()
        } else {
            pieSourceExpenses
                .groupBy { it.category.ifBlank { "Other" } }
                .entries
                .map { (cat, items) ->
                    val sum = items.sumOf { it.amount }
                    CategorySlice(
                        category = cat,
                        amount = sum,
                        percentage = ((sum / total) * 100.0).toFloat(),
                        color = categoryColor(cat)
                    )
                }
                .sortedByDescending { it.amount }
        }
    }

    val displayedExpenses = remember(allExpenses, selectedDate, selectedCategory, listScope) {
        val dateFiltered = if (listScope == ExpenseListScope.SELECTED_DAY) {
            allExpenses.filter { it.expenseDate == selectedDate }
        } else {
            allExpenses
        }
        if (selectedCategory.equals("All", ignoreCase = true)) {
            dateFiltered
        } else {
            dateFiltered.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(selectedDate)?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            viewModel.setSelectedWalletDate(sdf.format(Date(millis)))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showBalanceDialog) {
        SetWalletBalanceDialog(
            currentBalance = totalBalance,
            currentSpent = totalAllExpenses,
            currentCurrency = currency,
            onDismiss = { showBalanceDialog = false },
            onSave = { newBalance, newCurrency ->
                showBalanceDialog = false
                viewModel.saveWalletBalance(newBalance, newCurrency)
            }
        )
    }

    if (showAddEditDialog) {
        AddEditExpenseDialog(
            expenseToEdit = expenseToEdit,
            defaultDate = selectedDate,
            availableCategories = availableCategories,
            currencySymbol = currency,
            onDismiss = {
                showAddEditDialog = false
                expenseToEdit = null
            },
            onSave = { expense ->
                showAddEditDialog = false
                expenseToEdit = null
                viewModel.saveWalletExpense(expense)
            },
            onAddCategory = { newCat ->
                viewModel.addWalletExpenseCategory(newCat)
            }
        )
    }

    if (showManageCategoriesDialog) {
        val manageItems = remember(availableCategories, allExpenses) {
            availableCategories.map { cat ->
                val count = allExpenses.count { it.category.ifBlank { "Other" }.equals(cat, ignoreCase = true) }
                CategoryManageItem(name = cat, itemCount = count, canDeleteWithItems = true)
            }
        }
        ManageCategoriesDialog(
            title = "Expense Categories",
            categories = manageItems,
            destructiveDeleteLabel = "Delete Category & Expenses",
            onDismiss = { showManageCategoriesDialog = false },
            onAddCategory = { newCat -> viewModel.addWalletExpenseCategory(newCat) },
            onRenameCategory = { oldName, newName -> viewModel.renameWalletExpenseCategory(oldName, newName) },
            onDeleteCategory = { catName, deleteItems -> viewModel.deleteWalletExpenseCategory(catName, deleteItems) }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    expenseToEdit = null
                    showAddEditDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_expense")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Daily Expense")
            }
        }
    ) { innerPadding ->
        if (expensesState is UiState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Wallet Hero Summary Card: Balance Left, Daily Expense, Set Balance
                item(key = "wallet_summary_card") {
                    WalletSummaryCard(
                        totalBalance = totalBalance,
                        dailyExpenseSum = dailyExpenseSum,
                        totalAllExpenses = totalAllExpenses,
                        balanceLeft = balanceLeft,
                        selectedDateLabel = prettyDateLabel(selectedDate),
                        currency = currency,
                        onSetBalanceClick = { showBalanceDialog = true },
                        onQuickAddExpenseClick = {
                            expenseToEdit = null
                            showAddEditDialog = true
                        }
                    )
                }

                // 2. Date Selector Strip
                item(key = "wallet_date_strip") {
                    WalletDateSelectorRow(
                        selectedDate = selectedDate,
                        onSelectDate = { viewModel.setSelectedWalletDate(it) },
                        onOpenDatePicker = { showDatePicker = true }
                    )
                }

                // 3. Expense Pie Chart Card
                item(key = "wallet_pie_chart") {
                    ExpensePieChartCard(
                        slices = pieSlices,
                        scope = pieScope,
                        selectedDateLabel = prettyDateLabel(selectedDate),
                        currency = currency,
                        selectedCategory = selectedPieCategory,
                        onScopeChange = {
                            pieScope = it
                            selectedPieCategory = null
                        },
                        onSelectSliceCategory = { cat ->
                            selectedPieCategory = if (selectedPieCategory == cat) null else cat
                        }
                    )
                }

                // 4. Category Filter & Manage Categories Row
                item(key = "wallet_category_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (listScope == ExpenseListScope.SELECTED_DAY) {
                                    "${prettyDateLabel(selectedDate)} Expenses (${displayedExpenses.size})"
                                } else {
                                    "All Expenses (${displayedExpenses.size})"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = listScope == ExpenseListScope.SELECTED_DAY,
                                    onClick = {
                                        listScope = if (listScope == ExpenseListScope.SELECTED_DAY) {
                                            ExpenseListScope.ALL_DAYS
                                        } else {
                                            ExpenseListScope.SELECTED_DAY
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (listScope == ExpenseListScope.SELECTED_DAY) "Show All Days" else "Selected Day Only",
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_expense_list_scope")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showManageCategoriesDialog = true },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("btn_manage_expense_categories")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = "Manage expense categories", modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Categories", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                            }

                            FilterChip(
                                selected = selectedCategory.equals("All", ignoreCase = true),
                                onClick = { viewModel.selectWalletCategory("All") },
                                label = { Text("All") },
                                modifier = Modifier.testTag("wallet_cat_chip_all")
                            )

                            availableCategories.forEach { cat ->
                                val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                                val dotColor = categoryColor(cat)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.selectWalletCategory(if (isSelected) "All" else cat) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("wallet_cat_chip_${cat.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }

                // 5. Expenses List or Empty State
                if (displayedExpenses.isEmpty()) {
                    item(key = "wallet_empty_expenses") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No expenses logged for ${prettyDateLabel(selectedDate)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap + Add Expense to record spending and watch your pie chart and balance update live.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        expenseToEdit = null
                                        showAddEditDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("empty_add_expense_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Daily Expense")
                                }
                            }
                        }
                    }
                } else {
                    items(displayedExpenses, key = { it.id }) { expense ->
                        ExpenseRowCard(
                            expense = expense,
                            currency = currency,
                            onEdit = {
                                expenseToEdit = expense
                                showAddEditDialog = true
                            },
                            onDelete = {
                                viewModel.deleteWalletExpense(expense.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletSummaryCard(
    totalBalance: Double,
    dailyExpenseSum: Double,
    totalAllExpenses: Double,
    balanceLeft: Double,
    selectedDateLabel: String,
    currency: String,
    onSetBalanceClick: () -> Unit,
    onQuickAddExpenseClick: () -> Unit
) {
    val isNegative = balanceLeft < 0.0
    val usedRatio = if (totalBalance > 0.0) {
        (totalAllExpenses / totalBalance).toFloat().coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("wallet_summary_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Balance Left",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = formatCurrency(balanceLeft, currency),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isNegative) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSetBalanceClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_set_wallet_balance")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (totalBalance <= 0.0) "Set Balance" else "Edit Balance",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (totalBalance > 0.0) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { usedRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (isNegative) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${(usedRatio * 100).toInt()}% of wallet balance used",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMetricTile(
                        label = "$selectedDateLabel Spent",
                        value = formatCurrency(dailyExpenseSum, currency),
                        valueColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricTile(
                        label = "Total Balance",
                        value = formatCurrency(totalBalance, currency),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricTile(
                        label = "All Spent",
                        value = formatCurrency(totalAllExpenses, currency),
                        valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onQuickAddExpenseClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_quick_add_expense")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Daily Expense", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletDateSelectorRow(
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val quickDates = remember {
        listOf(
            offsetDateStr(0) to "Today",
            offsetDateStr(-1) to "Yesterday",
            offsetDateStr(-2) to prettyDateLabel(offsetDateStr(-2)),
            offsetDateStr(-3) to prettyDateLabel(offsetDateStr(-3))
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onOpenDatePicker,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag("btn_wallet_date_picker")
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick date", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (quickDates.any { it.first == selectedDate }) "Pick Date" else prettyDateLabel(selectedDate),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        quickDates.forEach { (dateStr, label) ->
            FilterChip(
                selected = selectedDate == dateStr,
                onClick = { onSelectDate(dateStr) },
                label = { Text(label) },
                modifier = Modifier.testTag("wallet_date_chip_$dateStr")
            )
        }
    }
}

@Composable
private fun ExpensePieChartCard(
    slices: List<CategorySlice>,
    scope: PieChartScope,
    selectedDateLabel: String,
    currency: String,
    selectedCategory: String?,
    onScopeChange: (PieChartScope) -> Unit,
    onSelectSliceCategory: (String) -> Unit
) {
    val totalAmount = remember(slices) { slices.sumOf { it.amount } }
    val highlightedSlice = slices.firstOrNull { it.category == selectedCategory }

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_pie_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PieChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Expense Pie Chart",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PieChartScope.entries.forEach { option ->
                    val chipText = if (option == PieChartScope.SELECTED_DAY) selectedDateLabel else option.label
                    FilterChip(
                        selected = scope == option,
                        onClick = { onScopeChange(option) },
                        label = { Text(chipText, fontSize = 12.sp) },
                        modifier = Modifier.testTag("pie_scope_${option.name.lowercase()}")
                    )
                }
            }

            if (slices.isEmpty() || totalAmount <= 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No expenses in this period yet",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Donut / Pie Canvas
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val surfaceColor = MaterialTheme.colorScheme.surface
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 30.dp.toPx()
                            val diameter = size.minDimension - strokePx
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f
                            )
                            val arcSize = Size(diameter, diameter)

                            // Background ring
                            drawArc(
                                color = surfaceColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx)
                            )

                            var startAngle = -90f
                            val gapDegrees = if (slices.size > 1) 2.5f else 0f
                            slices.forEach { slice ->
                                val rawSweep = (slice.amount / totalAmount).toFloat() * 360f
                                val drawSweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                                val isSelected = selectedCategory == null || selectedCategory == slice.category
                                val activeStroke = if (selectedCategory == slice.category) strokePx + 6.dp.toPx() else strokePx
                                drawArc(
                                    color = if (isSelected) slice.color else slice.color.copy(alpha = 0.28f),
                                    startAngle = startAngle,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                                )
                                startAngle += rawSweep
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = highlightedSlice?.category ?: "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatCurrency(highlightedSlice?.amount ?: totalAmount, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (highlightedSlice != null) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", highlightedSlice.percentage)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = highlightedSlice.color
                                )
                            }
                        }
                    }

                    // Interactive Category Legend
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        slices.forEach { slice ->
                            val isSelected = selectedCategory == slice.category
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) slice.color.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    )
                                    .clickable { onSelectSliceCategory(slice.category) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slice.category,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.0f", slice.percentage)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatCurrency(slice.amount, currency),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun ExpenseRowCard(
    expense: WalletExpense,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dotColor = categoryColor(expense.category)
    val timeLabel = remember(expense.expenseTimeMillis, expense.expenseDate) {
        if (expense.expenseTimeMillis > 0L) {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(expense.expenseTimeMillis))
        } else ""
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("expense_card_${expense.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = dotColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = expense.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = dotColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(prettyDateLabel(expense.expenseDate))
                            if (timeLabel.isNotBlank()) append(" • $timeLabel")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expense.note.isNotBlank()) {
                    Text(
                        text = expense.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-${formatCurrency(expense.amount, currency)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error
                )
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit expense",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("delete_expense_${expense.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete expense",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetWalletBalanceDialog(
    currentBalance: Double,
    currentSpent: Double,
    currentCurrency: String,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var balanceText by remember(currentBalance) {
        mutableStateOf(if (currentBalance > 0.0) DecimalFormat("#.##").format(currentBalance) else "")
    }
    var addFundsText by remember { mutableStateOf("") }
    var selectedCurrency by remember(currentCurrency) { mutableStateOf(currentCurrency) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedBalance = balanceText.trim().toDoubleOrNull()
    val parsedAddFunds = addFundsText.trim().toDoubleOrNull() ?: 0.0
    val resultingTotal = ((parsedBalance ?: currentBalance) + parsedAddFunds).coerceAtLeast(0.0)
    val projectedLeft = resultingTotal - currentSpent

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Wallet Balance & Currency", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Currency Symbol",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WalletConfig.CURRENCY_OPTIONS.forEach { sym ->
                        FilterChip(
                            selected = selectedCurrency == sym,
                            onClick = { selectedCurrency = sym },
                            label = { Text(sym, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("currency_chip_$sym")
                        )
                    }
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        errorMsg = null
                    },
                    label = { Text("Total Wallet Balance ($selectedCurrency)") },
                    placeholder = { Text("e.g. 10000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { { Text(it) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wallet_total_balance")
                )

                OutlinedTextField(
                    value = addFundsText,
                    onValueChange = { addFundsText = it },
                    label = { Text("Add Extra Funds (+ Top Up, optional)") },
                    placeholder = { Text("e.g. 500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wallet_add_funds")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "New Total Balance: ${formatCurrency(resultingTotal, selectedCurrency)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Balance Left After ${formatCurrency(currentSpent, selectedCurrency)} spent: ${formatCurrency(projectedLeft, selectedCurrency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (projectedLeft < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = if (balanceText.isBlank()) currentBalance else balanceText.trim().toDoubleOrNull()
                    if (base == null || base < 0.0) {
                        errorMsg = "Enter a valid non-negative balance"
                        return@Button
                    }
                    val extra = addFundsText.trim().toDoubleOrNull() ?: 0.0
                    if (extra < 0.0) {
                        errorMsg = "Added funds cannot be negative"
                        return@Button
                    }
                    onSave(base + extra, selectedCurrency)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_confirm_wallet_balance")
            ) {
                Text("Save Balance")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddEditExpenseDialog(
    expenseToEdit: WalletExpense?,
    defaultDate: String,
    availableCategories: List<String>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (WalletExpense) -> Unit,
    onAddCategory: (String) -> Unit
) {
    var amountText by remember(expenseToEdit) {
        mutableStateOf(
            expenseToEdit?.let { DecimalFormat("#.##").format(it.amount) } ?: ""
        )
    }
    var titleText by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.title ?: "") }
    var noteText by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.note ?: "") }
    var selectedCategory by remember(expenseToEdit, availableCategories) {
        mutableStateOf(
            expenseToEdit?.category?.takeIf { it.isNotBlank() }
                ?: availableCategories.firstOrNull()
                ?: "Other"
        )
    }
    var expenseDate by remember(expenseToEdit, defaultDate) {
        mutableStateOf(expenseToEdit?.expenseDate?.takeIf { it.isNotBlank() } ?: defaultDate)
    }
    var showNewCatRow by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val allDialogCategories = remember(availableCategories, selectedCategory) {
        (availableCategories + selectedCategory).filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(expenseDate)?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            expenseDate = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("add_edit_expense_dialog"),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (expenseToEdit == null) "Add Daily Expense" else "Edit Expense",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = { Text("Amount ($currencySymbol) *") },
                    placeholder = { Text("e.g. 250") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { { Text(it) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_amount")
                )

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("What did you spend on?") },
                    placeholder = { Text("e.g. Lunch, Vegetables, Metro") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_title")
                )

                // Category Selector + Inline "+ Add Category"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Assign Category",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    TextButton(onClick = { showNewCatRow = !showNewCatRow }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Category", fontSize = 12.sp)
                    }
                }

                if (showNewCatRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCategoryInput,
                            onValueChange = { newCategoryInput = it },
                            label = { Text("Category name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_inline_expense_category")
                        )
                        Button(
                            onClick = {
                                val clean = newCategoryInput.trim()
                                if (clean.isNotBlank()) {
                                    onAddCategory(clean)
                                    selectedCategory = clean
                                    newCategoryInput = ""
                                    showNewCatRow = false
                                }
                            },
                            enabled = newCategoryInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_save_inline_expense_category")
                        ) {
                            Text("Add")
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allDialogCategories.forEach { cat ->
                        val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                        val dotColor = categoryColor(cat)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                }

                // Date Picker Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = expenseDate == todayDateStr(),
                        onClick = { expenseDate = todayDateStr() },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = expenseDate == offsetDateStr(-1),
                        onClick = { expenseDate = offsetDateStr(-1) },
                        label = { Text("Yesterday") }
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pick expense date", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(prettyDateLabel(expenseDate), fontSize = 12.sp)
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsed = amountText.trim().toDoubleOrNull()
                            if (parsed == null || parsed <= 0.0 || parsed > 1_000_000_000.0) {
                                amountError = "Enter an amount greater than 0"
                                return@Button
                            }
                            val finalTitle = titleText.trim().ifBlank { selectedCategory }
                            val result = (expenseToEdit ?: WalletExpense()).copy(
                                title = finalTitle,
                                amount = parsed,
                                category = selectedCategory,
                                note = noteText.trim(),
                                expenseDate = expenseDate,
                                expenseTimeMillis = expenseToEdit?.expenseTimeMillis?.takeIf { it > 0L }
                                    ?: System.currentTimeMillis()
                            )
                            onSave(result)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("btn_save_expense")
                    ) {
                        Text(if (expenseToEdit == null) "Save Expense" else "Update Expense")
                    }
                }
            }
        }
    }
}
