package com.joker.kit.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class TransactionType(val label: String) {
    EXPENSE("花費"),
    INCOME("收入")
}

data class LedgerCategory(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TransactionType,
    val colorHex: Long
)

data class LedgerEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryId: String,
    val date: LocalDate,
    val note: String = ""
)

data class CategoryStat(
    val category: LedgerCategory,
    val totalAmount: Double,
    val count: Int,
    val ratio: Float // 0f..1f
)

fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

fun localDateToMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

class LedgerController {
    val categories = mutableStateListOf(
        LedgerCategory(name = "餐飲", type = TransactionType.EXPENSE, colorHex = 0xFFE57373),
        LedgerCategory(name = "交通", type = TransactionType.EXPENSE, colorHex = 0xFF64B5F6),
        LedgerCategory(name = "生活用品", type = TransactionType.EXPENSE, colorHex = 0xFFFFB74D),
        LedgerCategory(name = "薪資", type = TransactionType.INCOME, colorHex = 0xFF81C784),
        LedgerCategory(name = "獎金/副業", type = TransactionType.INCOME, colorHex = 0xFF4DB6AC)
    )

    val entries = mutableStateListOf<LedgerEntry>()

    var startDate by mutableStateOf(LocalDate.now().withDayOfMonth(1))
    var endDate by mutableStateOf(LocalDate.now())
    var chartType by mutableStateOf(TransactionType.EXPENSE)

    fun addCategory(name: String, type: TransactionType) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val palette = listOf(
            0xFFBA68C8, 0xFF4FC3F7, 0xFFAED581, 0xFFFF8A65, 0xFF90A4AE, 0xFFF06292
        )
        val color = palette[categories.size % palette.size]
        categories.add(LedgerCategory(name = trimmed, type = type, colorHex = color))
    }

    fun deleteCategory(categoryId: String) {
        if (categories.count { it.id != categoryId } == 0) return
        categories.removeAll { it.id == categoryId }
    }

    fun addEntry(
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        date: LocalDate,
        note: String
    ) {
        if (amount <= 0.0) return
        val finalTitle = title.trim().ifEmpty {
            categories.find { it.id == categoryId }?.name ?: type.label
        }
        entries.add(
            0,
            LedgerEntry(
                title = finalTitle,
                amount = amount,
                type = type,
                categoryId = categoryId,
                date = date,
                note = note.trim()
            )
        )
    }

    fun deleteEntry(entryId: String) {
        entries.removeAll { it.id == entryId }
    }

    fun filteredEntries(): List<LedgerEntry> {
        val rangeStart = if (startDate <= endDate) startDate else endDate
        val rangeEnd = if (startDate <= endDate) endDate else startDate
        return entries.filter { !it.date.isBefore(rangeStart) && !it.date.isAfter(rangeEnd) }
    }

    fun statsForType(type: TransactionType): List<CategoryStat> {
        val list = filteredEntries().filter { it.type == type }
        val sum = list.sumOf { it.amount }
        if (sum <= 0.0) return emptyList()

        return list.groupBy { it.categoryId }
            .mapNotNull { (catId, items) ->
                val cat = categories.find { it.id == catId } ?: LedgerCategory(
                    id = catId,
                    name = "已刪除類型",
                    type = type,
                    colorHex = 0xFFB0BEC5
                )
                val catSum = items.sumOf { it.amount }
                CategoryStat(
                    category = cat,
                    totalAmount = catSum,
                    count = items.size,
                    ratio = (catSum / sum).toFloat()
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun exportCsv(): String {
        val rangeStart = if (startDate <= endDate) startDate else endDate
        val rangeEnd = if (startDate <= endDate) endDate else startDate
        val sb = StringBuilder()
        sb.appendLine("日期,類型,分類,項目,金額,備註")
        filteredEntries().forEach { item ->
            val catName = categories.find { it.id == item.categoryId }?.name ?: "未分類"
            sb.appendLine(
                "${item.date},${item.type.label},$catName,${item.title.replace(",", " ")},${item.amount},${item.note.replace(",", " ")}"
            )
        }
        sb.appendLine()
        sb.appendLine("統計區間,$rangeStart ~ $rangeEnd")
        val income = filteredEntries().filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = filteredEntries().filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        sb.appendLine("總收入,$income")
        sb.appendLine("總花費,$expense")
        sb.appendLine("淨結餘,${income - expense}")
        return sb.toString()
    }
}

@Composable
fun rememberLedgerController(): LedgerController {
    return remember { LedgerController() }
}
