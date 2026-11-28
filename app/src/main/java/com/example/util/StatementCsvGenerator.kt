package com.example.util

import android.content.Context
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StatementCsvGenerator {

    fun generate(
        context: Context,
        transactions: List<TransactionEntity>,
        fromDateMillis: Long,
        toDateMillis: Long,
        isNepaliMode: Boolean,
        useBsCalendar: Boolean,
    ): GeneratedStatement {
        val sorted = transactions.sortedByDescending { it.timestamp }
        val totalIn = sorted.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val totalOut = sorted.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val net = totalIn - totalOut

        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel and Google Sheets decode Devanagari characters cleanly
        sb.append('\uFEFF')
        if (isNepaliMode) {
            sb.appendLine("मिति,विवरण,प्रकार,वर्ग,रकम (NPR),नोट")
        } else {
            sb.appendLine("Date,Title,Type,Category,Amount (NPR),Note")
        }

        sorted.forEach { tx ->
            val dateStr = StatementPdfGenerator.formatStatementDate(
                millis = tx.timestamp,
                isNepaliMode = isNepaliMode,
                useBsCalendar = useBsCalendar,
            )
            val titleStr = KarobarStrings.displayTitle(tx.title, isNepaliMode)
            val isIncome = tx.transactionType == TransactionType.INCOME
            val typeStr = if (isNepaliMode) {
                if (isIncome) "आम्दानी" else "खर्च"
            } else {
                if (isIncome) "Income" else "Expense"
            }
            val catStr = KarobarStrings.categoryLabel(tx.transactionCategory, isNepaliMode)
            val signedAmount = if (isIncome) tx.amount else -tx.amount
            val amountStr = String.format(Locale.US, "%.2f", signedAmount)
            val noteStr = tx.note

            sb.append(csvEscape(dateStr, protectFormula = true)).append(',')
            sb.append(csvEscape(titleStr, protectFormula = true)).append(',')
            sb.append(csvEscape(typeStr, protectFormula = true)).append(',')
            sb.append(csvEscape(catStr, protectFormula = true)).append(',')
            sb.append(csvEscape(amountStr, protectFormula = false)).append(',')
            sb.appendLine(csvEscape(noteStr, protectFormula = true))
        }

        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val stampFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val fileName = "Karobar_Ledger_${stampFmt.format(Date(fromDateMillis))}_${stampFmt.format(Date(toDateMillis))}.csv"
        val outputFile = File(dir, fileName)
        outputFile.writeText(sb.toString(), Charsets.UTF_8)

        return GeneratedStatement(
            file = outputFile,
            fileName = fileName,
            transactionCount = sorted.size,
            totalIn = totalIn,
            totalOut = totalOut,
            net = net,
        )
    }

    private fun csvEscape(raw: String, protectFormula: Boolean): String {
        var sanitized = raw.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        if (protectFormula && sanitized.isNotEmpty()) {
            val firstChar = sanitized.trimStart().firstOrNull()
            if (firstChar == '=' || firstChar == '+' || firstChar == '-' || firstChar == '@' || firstChar == '\t') {
                sanitized = "'$sanitized"
            }
        }
        return if (sanitized.contains(',') || sanitized.contains('"')) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}
