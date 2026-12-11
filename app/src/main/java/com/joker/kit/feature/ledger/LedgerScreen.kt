package com.joker.kit.feature.ledger

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LedgerRoute(modifier: Modifier = Modifier) {
    val controller = rememberLedgerController()
    val context = LocalContext.current

    var entryType by remember { mutableStateOf(TransactionType.EXPENSE) }
    val typeCategories = controller.categories.filter { it.type == entryType }
    var selectedCategoryId by remember(entryType, controller.categories.size) {
        mutableStateOf(typeCategories.firstOrNull()?.id ?: "")
    }
    var amountText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(LocalDate.now()) }

    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryType by remember { mutableStateOf(TransactionType.EXPENSE) }

    var datePickerTarget by remember { mutableStateOf<String?>(null) } // "start", "end", "entry"

    val filtered = controller.filteredEntries()
    val totalIncome = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val balance = totalIncome - totalExpense
    val chartStats = controller.statsForType(controller.chartType)

    if (datePickerTarget != null) {
        val initialMillis = when (datePickerTarget) {
            "start" -> localDateToMillis(controller.startDate)
            "end" -> localDateToMillis(controller.endDate)
            else -> localDateToMillis(entryDate)
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = millisToLocalDate(millis)
                        when (datePickerTarget) {
                            "start" -> controller.startDate = picked
                            "end" -> controller.endDate = picked
                            "entry" -> entryDate = picked
                        }
                    }
                    datePickerTarget = null
                }) { Text("確定") }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) { Text("取消") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("新增收支類型") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(
                                selected = newCategoryType == t,
                                onClick = { newCategoryType = t },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("類型名稱（例如：寵物、股息）") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        controller.addCategory(newCategoryName, newCategoryType)
                        entryType = newCategoryType
                        controller.categories.lastOrNull()?.let { selectedCategoryId = it.id }
                        newCategoryName = ""
                        showNewCategoryDialog = false
                    }
                }) { Text("新增") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("取消") }
            }
        )
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // 1. 新增記帳區塊
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "新增記帳",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = {
                                newCategoryType = entryType
                                showNewCategoryDialog = true
                            }) {
                                Text("+ 新增類型")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransactionType.entries.forEach { t ->
                                FilterChip(
                                    selected = entryType == t,
                                    onClick = { entryType = t },
                                    label = { Text(t.label) }
                                )
                            }
                            OutlinedButton(onClick = { datePickerTarget = "entry" }) {
                                Text("日期：$entryDate")
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            typeCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = { Text(cat.name) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("金額") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            label = { Text("項目名稱（選填，預設帶入類型）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("備註（選填）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                val targetCatId = selectedCategoryId.ifEmpty {
                                    typeCategories.firstOrNull()?.id ?: ""
                                }
                                if (amt > 0.0 && targetCatId.isNotEmpty()) {
                                    controller.addEntry(
                                        title = titleText,
                                        amount = amt,
                                        type = entryType,
                                        categoryId = targetCatId,
                                        date = entryDate,
                                        note = noteText
                                    )
                                    amountText = ""
                                    titleText = ""
                                    noteText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("儲存這筆${entryType.label}")
                        }
                    }
                }
            }

            // 2. 自訂時間區間與統計表
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "自訂時間區間統計表",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { datePickerTarget = "start" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("起：${controller.startDate}")
                            }
                            OutlinedButton(
                                onClick = { datePickerTarget = "end" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("迄：${controller.endDate}")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                controller.startDate = LocalDate.now().withDayOfMonth(1)
                                controller.endDate = LocalDate.now()
                            }) { Text("本月") }
                            TextButton(onClick = {
                                controller.startDate = LocalDate.now().minusDays(6)
                                controller.endDate = LocalDate.now()
                            }) { Text("近 7 天") }
                            TextButton(onClick = {
                                val csv = controller.exportCsv()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "匯出 CSV 統計表"))
                            }) { Text("匯出 CSV") }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("總收入：$${String.format(Locale.getDefault(), "%.0f", totalIncome)}")
                            Text("總花費：$${String.format(Locale.getDefault(), "%.0f", totalExpense)}")
                            Text(
                                text = "結餘：$${String.format(Locale.getDefault(), "%.0f", balance)}",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 分類統計表（花費 + 收入）
                        listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                            val rows = controller.statsForType(t)
                            if (rows.isNotEmpty()) {
                                Text(
                                    text = "${t.label}明細統計",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                rows.forEach { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${row.category.name} (${row.count}筆)", modifier = Modifier.weight(1f))
                                        Text(
                                            String.format(Locale.getDefault(), "%.1f%%", row.ratio * 100f),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        Text(
                                            "$${String.format(Locale.getDefault(), "%.0f", row.totalAmount)}",
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 圓餅圖
            item {
                PieChartCard(
                    selectedType = controller.chartType,
                    onSelectType = { controller.chartType = it },
                    stats = chartStats
                )
            }

            // 4. 區間內單筆紀錄列表
            item {
                Text(
                    text = "區間內紀錄（${filtered.size} 筆）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filtered, key = { it.id }) { item ->
                val catName = controller.categories.find { it.id == item.categoryId }?.name ?: "已刪除類型"
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.title}・$catName",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${item.date}${if (item.note.isNotBlank()) "｜${item.note}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${if (item.type == TransactionType.EXPENSE) "-" else "+"}$${String.format(Locale.getDefault(), "%.0f", item.amount)}",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        TextButton(onClick = { controller.deleteEntry(item.id) }) {
                            Text("刪除")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
