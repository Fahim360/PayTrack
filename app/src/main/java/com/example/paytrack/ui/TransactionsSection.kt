package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.paytrack.data.CategorySuggestion
import com.example.paytrack.data.PayCycleDateHelper
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.TRANSACTION_CATEGORIES
import com.example.paytrack.data.TransactionEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

@Composable
fun TransactionsTab(
    config: PayrollConfigEntity,
    transactions: List<TransactionEntity>,
    reclassifyingTxId: Int?,
    onRequestAddTransaction: () -> Unit,
    onAutoCategorizeExisting: (TransactionEntity) -> Unit,
    onChangeCategory: (TransactionEntity, String) -> Unit,
    onDeleteTransaction: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var editingCategoryTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var txToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val symbol = config.currencySymbol
    val filtered = remember(transactions, selectedFilter) {
        if (selectedFilter == "All") transactions else transactions.filter { it.category == selectedFilter }
    }
    val totalSpent = remember(transactions) { transactions.sumOf { it.amount } }
    val aiCategorizedCount = remember(transactions) { transactions.count { it.suggestedByAi } }
    val categoryTotals = remember(transactions) {
        transactions.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(4)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("transactions_lazy_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Smart Expense Tracker",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto-labels merchants like Groceries, Utilities & Rent",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Auto-Categorization",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$aiCategorizedCount AI",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "Total Logged Spending",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = PayrollCalculator.formatCurrency(totalSpent, symbol),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${transactions.size} transaction${if (transactions.size == 1) "" else "s"}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (categoryTotals.isNotEmpty() && totalSpent > 0.0) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            categoryTotals.forEach { (cat, sum) ->
                                val ratio = (sum / totalSpent).toFloat().coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${PayrollCalculator.formatCurrency(sum, symbol)} (${(ratio * 100).toInt()}%)",
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            val activeCategories = remember(transactions) {
                listOf("All") + TRANSACTION_CATEGORIES.filter { cat ->
                    transactions.any { it.category == cat }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedFilter == cat,
                        onClick = { selectedFilter = cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("tx_filter_$cat")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Add first transaction",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (selectedFilter == "All") "No Expenses Logged Yet" else "No $selectedFilter Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Enter a merchant like 'Shwapno Supermarket', 'DESCO Electric Bill', or 'Monthly Flat Rent' and PayTrack will automatically suggest the right category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRequestAddTransaction,
                            modifier = Modifier.testTag("empty_add_tx_button")
                        ) {
                            Text("Add Expense")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    currencySymbol = symbol,
                    isReclassifying = reclassifyingTxId == tx.id,
                    onClickCategory = { editingCategoryTx = tx },
                    onReclassifyWithAi = { onAutoCategorizeExisting(tx) },
                    onDelete = { txToDelete = tx }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }

    editingCategoryTx?.let { target ->
        ChangeCategoryDialog(
            tx = target,
            onDismiss = { editingCategoryTx = null },
            onSelectCategory = { newCat ->
                onChangeCategory(target, newCat)
                editingCategoryTx = null
            }
        )
    }

    txToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("Delete Expense?") },
            text = { Text("Remove '${target.merchant}' (${PayrollCalculator.formatCurrency(target.amount, symbol)})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(target.id)
                        txToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { txToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    currencySymbol: String,
    isReclassifying: Boolean,
    onClickCategory: () -> Unit,
    onReclassifyWithAi: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_card_${tx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = categoryIcon(tx.category),
                    contentDescription = tx.category,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = tx.merchant,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onClickCategory,
                        color = if (tx.suggestedByAi) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (tx.suggestedByAi) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Suggested",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = tx.category,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tx.suggestedByAi) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }
                    Text(
                        text = tx.dateKey,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (tx.note.isNotBlank()) {
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-${PayrollCalculator.formatCurrency(tx.amount, currencySymbol)}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReclassifyWithAi,
                        enabled = !isReclassifying,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("tx_reclassify_${tx.id}")
                    ) {
                        if (isReclassifying) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Re-categorize with AI",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("tx_delete_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Transaction",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(
    currencySymbol: String,
    suggestionState: UiState<CategorySuggestion>?,
    onSuggestCategory: (merchant: String, amount: Double?) -> Unit,
    onClearSuggestion: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        merchant: String,
        amount: Double,
        category: String,
        dateKey: String,
        suggestedByAi: Boolean,
        aiConfidence: Double,
        note: String
    ) -> Unit
) {
    var merchantText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(PayCycleDateHelper.todayKey()) }
    var noteText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Groceries") }
    var userManuallyPicked by remember { mutableStateOf(false) }

    // Automatically trigger AI category suggestion after user pauses typing merchant description
    LaunchedEffect(merchantText) {
        val cleaned = merchantText.trim()
        if (cleaned.length < 3) {
            onClearSuggestion()
            return@LaunchedEffect
        }
        delay(750L)
        userManuallyPicked = false
        onSuggestCategory(cleaned, amountText.toDoubleOrNull())
    }

    // Auto-select the AI's primary recommendation unless user already manually overrode it
    LaunchedEffect(suggestionState) {
        if (suggestionState is UiState.Success && !userManuallyPicked) {
            selectedCategory = suggestionState.data.primaryCategory
        }
    }

    val currentSuggestion = (suggestionState as? UiState.Success)?.data
    val isAiSelected = currentSuggestion != null && selectedCategory == currentSuggestion.primaryCategory
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = merchantText.trim().isNotEmpty() && parsedAmount > 0.0

    AlertDialog(
        onDismissRequest = {
            onClearSuggestion()
            onDismiss()
        },
        title = {
            Column {
                Text("Add Expense", fontWeight = FontWeight.Bold)
                Text(
                    text = "Type a merchant to automatically suggest a category",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text("Merchant / Description") },
                    placeholder = { Text("e.g. Shwapno, DESCO Bill, Flat Rent") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_merchant_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                amountText = input
                            }
                        },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_amount_input")
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it.take(10) },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_date_input")
                    )
                }

                // Live AI Suggestion Box
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Category Suggestion",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Smart Category Suggestion",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = {
                                    userManuallyPicked = false
                                    onSuggestCategory(merchantText, amountText.toDoubleOrNull())
                                },
                                enabled = merchantText.trim().length >= 2 && suggestionState !is UiState.Loading,
                                modifier = Modifier.testTag("tx_suggest_button")
                            ) {
                                Text("Suggest")
                            }
                        }

                        when (suggestionState) {
                            null -> {
                                Text(
                                    text = "Start typing a merchant description above for automatic label suggestions.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is UiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Analyzing merchant description...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            is UiState.Success -> {
                                val data = suggestionState.data
                                val pct = (data.confidence * 100).toInt()
                                Text(
                                    text = "Recommended: ${data.primaryCategory} ($pct% match)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = data.reason,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (data.alternativeCategories.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        (listOf(data.primaryCategory) + data.alternativeCategories).forEach { opt ->
                                            FilterChip(
                                                selected = selectedCategory == opt,
                                                onClick = {
                                                    selectedCategory = opt
                                                    userManuallyPicked = opt != data.primaryCategory
                                                },
                                                label = { Text(opt) }
                                            )
                                        }
                                    }
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = suggestionState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Category Label",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TRANSACTION_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                userManuallyPicked = true
                            },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("tx_cat_chip_$cat")
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        merchantText.trim(),
                        parsedAmount,
                        selectedCategory,
                        dateText.trim().ifEmpty { PayCycleDateHelper.todayKey() },
                        isAiSelected,
                        if (isAiSelected) (currentSuggestion?.confidence ?: 0.85) else 0.0,
                        noteText.trim()
                    )
                    onClearSuggestion()
                },
                enabled = canSave,
                modifier = Modifier.testTag("dialog_save_tx_button")
            ) {
                Text("Save Expense")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClearSuggestion()
                    onDismiss()
                }
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeCategoryDialog(
    tx: TransactionEntity,
    onDismiss: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Label for '${tx.merchant}'", fontWeight = FontWeight.Bold) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TRANSACTION_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = tx.category == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "Groceries" -> Icons.Default.ShoppingCart
    "Utilities" -> Icons.Default.Bolt
    "Rent" -> Icons.Default.Home
    "Dining" -> Icons.Default.Restaurant
    "Transport" -> Icons.Default.DirectionsCar
    "Healthcare" -> Icons.Default.LocalHospital
    "Shopping" -> Icons.Default.ShoppingBag
    "Bills & Subscriptions" -> Icons.Default.Receipt
    "Education" -> Icons.Default.School
    "Entertainment" -> Icons.Default.Movie
    "Savings & Transfer" -> Icons.Default.Savings
    else -> Icons.Default.Category
}
