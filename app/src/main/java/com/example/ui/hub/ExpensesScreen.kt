package com.example.ui.hub

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.HubCalculators
import com.example.ui.HubDataState
import com.example.ui.theme.ShikorrForest
import com.example.ui.theme.ShikorrForestDark
import com.example.ui.theme.ShikorrOrange
import com.example.webview.ShikorrPlatformActions
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ExpensesScreen(
    totalRevenue: Double,
    expensesState: HubDataState<List<ExpenseRecord>>,
    onAddExpense: (ExpenseRecord) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val expenses = (expensesState as? HubDataState.Success)?.data.orEmpty()
    val totalExpense = remember(expenses) { expenses.sumOf { it.amount } }
    val netProfit = totalRevenue - totalExpense

    val filtered = remember(expenses, selectedCategory) {
        if (selectedCategory == "ALL") expenses else expenses.filter { it.category == selectedCategory }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ShikorrOrange,
                contentColor = ShikorrForestDark,
                modifier = Modifier.testTag("add_expense_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "খরচ যোগ করুন")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("আয় বনাম খরচ ও লাভ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        IconButton(
                            onClick = {
                                if (expenses.isEmpty()) {
                                    onShowMessage("এক্সপোর্ট করার মতো কোনো খরচ নেই।")
                                } else {
                                    ShikorrPlatformActions.shareText(
                                        context,
                                        "Shikorr Expenses CSV",
                                        HubCalculators.expensesToCsv(expenses),
                                        null,
                                    )
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = "Export Expenses CSV")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("মোট বিক্রি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("৳${totalRevenue.roundToInt()}", fontWeight = FontWeight.Bold, color = ShikorrForest)
                        }
                        Column {
                            Text("মোট খরচ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("৳${totalExpense.roundToInt()}", fontWeight = FontWeight.Bold, color = ShikorrOrange)
                        }
                        Column {
                            Text("নেট লাভ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("৳${netProfit.roundToInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    val chartMax = max(1.0, max(totalRevenue, max(totalExpense, kotlin.math.abs(netProfit))))
                    val barColorError = MaterialTheme.colorScheme.error
                    Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                        val barWidth = size.width / 5f
                        val vals = listOf(
                            totalRevenue.coerceAtLeast(0.0) to ShikorrForest,
                            totalExpense.coerceAtLeast(0.0) to ShikorrOrange,
                            netProfit.coerceAtLeast(0.0) to if (netProfit >= 0) ShikorrForest else barColorError,
                        )
                        vals.forEachIndexed { idx, (value, color) ->
                            val frac = (value / chartMax).toFloat().coerceIn(0.04f, 1f)
                            val barHeight = size.height * frac
                            val x = barWidth * (idx * 1.6f + 0.5f)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth * 0.9f, barHeight),
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { selectedCategory = "ALL" },
                    label = { Text("সব") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.labelBn) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
            ) {
                items(filtered, key = { it.id }) { exp ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    "${exp.categoryEnum.labelBn} • ${exp.expenseDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "৳${exp.amount.roundToInt()}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ShikorrOrange,
                            )
                            IconButton(onClick = { onDeleteExpense(exp) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExpenseSheet(
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddExpense(it)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseSheet(
    onDismiss: () -> Unit,
    onSave: (ExpenseRecord) -> Unit,
) {
    var category by remember { mutableStateOf(ExpenseCategory.PRODUCT_PURCHASE) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("দৈনিক খরচ যোগ করুন", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelBn) })
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("খরচের বিবরণ *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amountText, { amountText = it }, label = { Text("টাকার পরিমাণ (৳) *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("নোট (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        ExpenseRecord(
                            category = category.name,
                            title = title,
                            amount = amountText.toDoubleOrNull() ?: 0.0,
                            expenseDate = HubCalculators.todayIsoDate(),
                            note = note.takeIf { it.isNotBlank() },
                        ),
                    )
                },
                enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_expense_button"),
            ) {
                Text("খরচ সেভ করুন")
            }
        }
    }
}
