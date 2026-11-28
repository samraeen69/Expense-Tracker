package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class GeneratedStatement(
    val file: File,
    val fileName: String,
    val transactionCount: Int,
    val totalIn: Double,
    val totalOut: Double,
    val net: Double,
)

object StatementPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val FOOTER_Y = PAGE_HEIGHT - 30f
    private const val MAX_TABLE_Y = PAGE_HEIGHT - 64f

    private val COLOR_MAROON = Color.parseColor("#7E1A22")
    private val COLOR_CREAM = Color.parseColor("#F6F1EB")
    private val COLOR_ROW_ALT = Color.parseColor("#FAF7F4")
    private val COLOR_BORDER = Color.parseColor("#DFCFC9")
    private val COLOR_INK = Color.parseColor("#1A1515")
    private val COLOR_MUTED = Color.parseColor("#5D4C4A")
    private val COLOR_INCOME = Color.parseColor("#1F6E43")
    private val COLOR_INCOME_BG = Color.parseColor("#E6F4EC")
    private val COLOR_EXPENSE = Color.parseColor("#A6232B")
    private val COLOR_EXPENSE_BG = Color.parseColor("#FCE7E9")

    fun formatStatementDate(
        millis: Long,
        isNepaliMode: Boolean,
        useBsCalendar: Boolean = false,
    ): String {
        if (useBsCalendar) {
            val bs = BikramSambatCalendar.fromMillis(millis)
            if (bs != null) {
                val base = BikramSambatCalendar.formatBsShort(bs, isNepaliMode, includeYear = true)
                return if (isNepaliMode) "$base वि.सं." else "$base BS"
            }
        }
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        if (!isNepaliMode) {
            return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
        }
        val nepaliMonths = arrayOf(
            "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
            "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर",
        )
        val month = nepaliMonths[cal.get(Calendar.MONTH)]
        val day = NepaliCurrencyFormatter.toDevanagariDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), true)
        val year = NepaliCurrencyFormatter.toDevanagariDigits(cal.get(Calendar.YEAR).toString(), true)
        return "$month $day, $year"
    }

    fun formatShortTableDate(
        millis: Long,
        isNepaliMode: Boolean,
        useBsCalendar: Boolean = false,
    ): String {
        if (useBsCalendar) {
            val bs = BikramSambatCalendar.fromMillis(millis)
            if (bs != null) {
                val mName = if (isNepaliMode) {
                    // Use full Nepali BS month names (all concise 2-3 akshara words) to avoid mid-ligature slicing
                    BikramSambatCalendar.monthName(bs.month, isNepali = true)
                } else {
                    val shortEnBsMonths = arrayOf(
                        "Bai", "Jet", "Asa", "Shr", "Bha", "Aso",
                        "Kar", "Man", "Pou", "Mag", "Fal", "Cha",
                    )
                    shortEnBsMonths[(bs.month - 1).coerceIn(0, 11)]
                }
                val day = NepaliCurrencyFormatter.toDevanagariDigits(bs.day.toString().padStart(2, '0'), isNepaliMode)
                val yr = NepaliCurrencyFormatter.toDevanagariDigits((bs.year % 100).toString().padStart(2, '0'), isNepaliMode)
                return "$day $mName $yr"
            }
        }
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        if (!isNepaliMode) {
            return SimpleDateFormat("dd MMM yy", Locale.US).format(Date(millis))
        }
        val shortMonths = arrayOf(
            "जन", "फेब", "मार्च", "अप्रि", "मे", "जुन",
            "जुला", "अग", "सेप्ट", "अक्टो", "नोभे", "डिसे",
        )
        val day = NepaliCurrencyFormatter.toDevanagariDigits(
            cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0'),
            true,
        )
        val month = shortMonths[cal.get(Calendar.MONTH)]
        val year = NepaliCurrencyFormatter.toDevanagariDigits(
            (cal.get(Calendar.YEAR) % 100).toString().padStart(2, '0'),
            true,
        )
        return "$day $month $year"
    }

    fun generate(
        context: Context,
        accountHolderName: String,
        transactions: List<TransactionEntity>,
        fromDateMillis: Long,
        toDateMillis: Long,
        filterLabel: String,
        useNepaliNumbering: Boolean,
        isNepaliMode: Boolean,
        useBsCalendar: Boolean = false,
    ): GeneratedStatement {
        val sorted = transactions.sortedByDescending { it.timestamp }
        val totalIn = sorted.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val totalOut = sorted.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val net = totalIn - totalOut

        val interBase = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        val devanagariBase = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.SANS_SERIF
        val serifBase = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF

        val bodyTypeface = if (isNepaliMode) devanagariBase else interBase
        val bodyBoldTypeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        val brandBoldTypeface = Typeface.create(interBase, Typeface.BOLD)
        val devanagariBoldTypeface = Typeface.create(devanagariBase, Typeface.BOLD)
        val serifTypeface = if (isNepaliMode) devanagariBoldTypeface else serifBase

        val dateRangeText = "${formatStatementDate(fromDateMillis, isNepaliMode, useBsCalendar)} – ${formatStatementDate(toDateMillis, isNepaliMode, useBsCalendar)}"
        val generatedDateText = formatStatementDate(System.currentTimeMillis(), isNepaliMode, useBsCalendar)

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // Paints
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = COLOR_BORDER
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            typeface = bodyTypeface
            textSize = 10f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            typeface = bodyBoldTypeface
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            typeface = bodyTypeface
            textSize = 9f
        }

        fun drawFooter(pageNum: Int) {
            strokePaint.color = COLOR_BORDER
            canvas.drawLine(MARGIN_X, FOOTER_Y - 14f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 14f, strokePaint)
            val footerNotice = if (isNepaliMode) {
                "व्यक्तिगत खर्च विवरण, आधिकारिक बैंक कागजात होइन।"
            } else {
                "Personal spending statement, not an official bank document."
            }
            val pageLabel = if (isNepaliMode) {
                "पृष्ठ ${NepaliCurrencyFormatter.toDevanagariDigits(pageNum.toString(), true)}"
            } else {
                "Page $pageNum"
            }
            mutedPaint.textSize = 8.5f
            mutedPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(footerNotice, MARGIN_X, FOOTER_Y, mutedPaint)
            mutedPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_X, FOOTER_Y, mutedPaint)
            mutedPaint.textAlign = Paint.Align.LEFT
        }

        // Column X boundaries within MARGIN_X .. PAGE_WIDTH - MARGIN_X (width = 523pt)
        val colDateX = MARGIN_X + 8f
        val colDescX = MARGIN_X + 90f
        val colCatX = MARGIN_X + 298f
        val colAmountRightX = PAGE_WIDTH - MARGIN_X - 8f

        fun drawTableHeader(topY: Float): Float {
            val headerHeight = 24f
            fillPaint.color = COLOR_CREAM
            canvas.drawRoundRect(
                RectF(MARGIN_X, topY, PAGE_WIDTH - MARGIN_X, topY + headerHeight),
                6f,
                6f,
                fillPaint,
            )
            boldPaint.color = COLOR_INK
            boldPaint.textSize = 9.5f
            boldPaint.textAlign = Paint.Align.LEFT
            val baseline = topY + 15.5f
            canvas.drawText(if (isNepaliMode) "मिति" else "Date", colDateX, baseline, boldPaint)
            canvas.drawText(if (isNepaliMode) "विवरण" else "Description", colDescX, baseline, boldPaint)
            canvas.drawText(if (isNepaliMode) "वर्ग" else "Category", colCatX, baseline, boldPaint)
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(if (isNepaliMode) "रकम" else "Amount", colAmountRightX, baseline, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT
            return topY + headerHeight + 4f
        }

        // --- PAGE 1: KARO Header Banner ---
        val headerTop = 28f
        val headerHeight = 76f
        fillPaint.color = COLOR_MAROON
        canvas.drawRoundRect(
            RectF(MARGIN_X, headerTop, PAGE_WIDTH - MARGIN_X, headerTop + headerHeight),
            12f,
            12f,
            fillPaint,
        )

        val karoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = brandBoldTypeface
            textSize = 24f
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = devanagariBoldTypeface
            textSize = 13f
        }
        val karoWidth = karoPaint.measureText("KARO")
        canvas.drawText("KARO", MARGIN_X + 18f, headerTop + 36f, karoPaint)
        canvas.drawText("बार", MARGIN_X + 18f + karoWidth + 2f, headerTop + 38f, barPaint)

        val headerSubtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1D9D4")
            typeface = bodyTypeface
            textSize = 10f
        }
        canvas.drawText(
            if (isNepaliMode) "व्यक्तिगत कारोबार विवरण" else "Account Spending Statement",
            MARGIN_X + 18f,
            headerTop + 56f,
            headerSubtitlePaint,
        )

        val holderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = serifTypeface
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }
        val fittedHolder = ellipsizeText(accountHolderName, holderPaint, CONTENT_WIDTH * 0.46f)
        canvas.drawText(fittedHolder, PAGE_WIDTH - MARGIN_X - 18f, headerTop + 34f, holderPaint)
        headerSubtitlePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(
            if (isNepaliMode) "नेपाली रुपैयाँ (रु)" else "Nepali Rupees (NPR)",
            PAGE_WIDTH - MARGIN_X - 18f,
            headerTop + 52f,
            headerSubtitlePaint,
        )
        headerSubtitlePaint.textAlign = Paint.Align.LEFT

        // --- Metadata Row (Date Range, Filter, Generated Date) ---
        var cursorY = headerTop + headerHeight + 18f
        mutedPaint.textSize = 8.5f
        boldPaint.textSize = 9.5f
        boldPaint.color = COLOR_INK

        val fittedDateRange = ellipsizeText(dateRangeText, boldPaint, CONTENT_WIDTH * 0.48f)
        canvas.drawText(if (isNepaliMode) "अवधि" else "DATE RANGE", MARGIN_X, cursorY, mutedPaint)
        canvas.drawText(fittedDateRange, MARGIN_X, cursorY + 13f, boldPaint)

        val midX = MARGIN_X + CONTENT_WIDTH * 0.52f
        val fittedFilter = ellipsizeText(filterLabel, boldPaint, CONTENT_WIDTH * 0.22f)
        canvas.drawText(if (isNepaliMode) "फिल्टर" else "FILTER", midX, cursorY, mutedPaint)
        canvas.drawText(fittedFilter, midX, cursorY + 13f, boldPaint)

        mutedPaint.textAlign = Paint.Align.RIGHT
        boldPaint.textAlign = Paint.Align.RIGHT
        val fittedGenerated = ellipsizeText(generatedDateText, boldPaint, CONTENT_WIDTH * 0.24f)
        canvas.drawText(if (isNepaliMode) "तयार मिति" else "GENERATED ON", PAGE_WIDTH - MARGIN_X, cursorY, mutedPaint)
        canvas.drawText(fittedGenerated, PAGE_WIDTH - MARGIN_X, cursorY + 13f, boldPaint)
        mutedPaint.textAlign = Paint.Align.LEFT
        boldPaint.textAlign = Paint.Align.LEFT

        // --- Summary Cards (Total In, Total Out, Net) ---
        cursorY += 28f
        val gap = 10f
        val boxWidth = (CONTENT_WIDTH - gap * 2f) / 3f
        val boxHeight = 54f

        fun drawSummaryBox(
            index: Int,
            label: String,
            value: String,
            bgColor: Int,
            accentColor: Int,
        ) {
            val left = MARGIN_X + index * (boxWidth + gap)
            fillPaint.color = bgColor
            canvas.drawRoundRect(
                RectF(left, cursorY, left + boxWidth, cursorY + boxHeight),
                10f,
                10f,
                fillPaint,
            )
            mutedPaint.color = COLOR_MUTED
            mutedPaint.textSize = 8.5f
            canvas.drawText(label, left + 12f, cursorY + 18f, mutedPaint)

            boldPaint.color = accentColor
            boldPaint.textSize = 13f
            val fittedValue = ellipsizeText(value, boldPaint, boxWidth - 24f)
            canvas.drawText(fittedValue, left + 12f, cursorY + 38f, boldPaint)
        }

        val totalInFormatted = NepaliCurrencyFormatter.formatRs(
            amount = totalIn,
            useNepaliGrouping = useNepaliNumbering,
            isNepaliMode = isNepaliMode,
        )
        val totalOutFormatted = NepaliCurrencyFormatter.formatRs(
            amount = totalOut,
            useNepaliGrouping = useNepaliNumbering,
            isNepaliMode = isNepaliMode,
        )
        val netPrefix = when {
            net > 0.0 -> "+"
            net < 0.0 -> "\u2212"
            else -> ""
        }
        val netFormatted = "$netPrefix${
            NepaliCurrencyFormatter.formatRs(
                amount = kotlin.math.abs(net),
                useNepaliGrouping = useNepaliNumbering,
                isNepaliMode = isNepaliMode,
            )
        }"

        drawSummaryBox(
            index = 0,
            label = if (isNepaliMode) "कुल आम्दानी" else "Total In",
            value = "+$totalInFormatted",
            bgColor = COLOR_INCOME_BG,
            accentColor = COLOR_INCOME,
        )
        drawSummaryBox(
            index = 1,
            label = if (isNepaliMode) "कुल खर्च" else "Total Out",
            value = "\u2212$totalOutFormatted",
            bgColor = COLOR_EXPENSE_BG,
            accentColor = COLOR_EXPENSE,
        )
        drawSummaryBox(
            index = 2,
            label = if (isNepaliMode) "खुद बचत (नेट)" else "Net",
            value = netFormatted,
            bgColor = COLOR_CREAM,
            accentColor = if (net >= 0.0) COLOR_INCOME else COLOR_EXPENSE,
        )

        // --- Table Header ---
        cursorY += boxHeight + 18f
        cursorY = drawTableHeader(cursorY)

        // --- Table Rows (with clean multi-page pagination) ---
        val rowHeight = 25f
        sorted.forEachIndexed { idx, tx ->
            if (cursorY + rowHeight > MAX_TABLE_Y) {
                drawFooter(pageNumber)
                pdf.finishPage(page)

                pageNumber += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas

                // Continuation header bar
                boldPaint.color = COLOR_MAROON
                boldPaint.textSize = 11f
                canvas.drawText(
                    if (isNepaliMode) "KAROबार — कारोबार विवरण (क्रमशः)" else "KAROबार — Statement (Continued)",
                    MARGIN_X,
                    38f,
                    boldPaint,
                )
                mutedPaint.textAlign = Paint.Align.RIGHT
                mutedPaint.textSize = 9f
                canvas.drawText(dateRangeText, PAGE_WIDTH - MARGIN_X, 38f, mutedPaint)
                mutedPaint.textAlign = Paint.Align.LEFT

                cursorY = drawTableHeader(52f)
            }

            if (idx % 2 == 1) {
                fillPaint.color = COLOR_ROW_ALT
                canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, fillPaint)
            }

            val baseline = cursorY + 16f
            val dateStr = formatShortTableDate(tx.timestamp, isNepaliMode, useBsCalendar)
            val descStr = KarobarStrings.displayTitle(tx.title, isNepaliMode)
            val catStr = KarobarStrings.categoryLabel(tx.transactionCategory, isNepaliMode)
            val isIncome = tx.transactionType == TransactionType.INCOME
            val sign = if (isIncome) "+" else "\u2212"
            val amountStr = "$sign${
                NepaliCurrencyFormatter.formatRs(
                    amount = tx.amount,
                    useNepaliGrouping = useNepaliNumbering,
                    isNepaliMode = isNepaliMode,
                )
            }"

            textPaint.color = COLOR_MUTED
            textPaint.textSize = 9f
            canvas.drawText(ellipsizeText(dateStr, textPaint, 72f), colDateX, baseline, textPaint)

            textPaint.color = COLOR_INK
            textPaint.textSize = 9.5f
            canvas.drawText(ellipsizeText(descStr, textPaint, 204f), colDescX, baseline, textPaint)

            textPaint.color = COLOR_MUTED
            textPaint.textSize = 9f
            canvas.drawText(ellipsizeText(catStr, textPaint, 118f), colCatX, baseline, textPaint)

            boldPaint.color = if (isIncome) COLOR_INCOME else COLOR_EXPENSE
            boldPaint.textSize = 9.5f
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(amountStr, colAmountRightX, baseline, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT

            strokePaint.color = Color.parseColor("#ECE3DE")
            canvas.drawLine(MARGIN_X, cursorY + rowHeight, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, strokePaint)
            cursorY += rowHeight
        }

        drawFooter(pageNumber)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val stampFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val fileName = "Karobar_Statement_${stampFmt.format(Date(fromDateMillis))}_${stampFmt.format(Date(toDateMillis))}.pdf"
        val outputFile = File(dir, fileName)
        FileOutputStream(outputFile).use { stream ->
            pdf.writeTo(stream)
        }
        pdf.close()

        return GeneratedStatement(
            file = outputFile,
            fileName = fileName,
            transactionCount = sorted.size,
            totalIn = totalIn,
            totalOut = totalOut,
            net = net,
        )
    }

    fun shareStatementPdf(context: Context, file: File, isNepaliMode: Boolean) {
        shareStatementFile(context, file, "application/pdf", isNepaliMode)
    }

    fun shareStatementFile(
        context: Context,
        file: File,
        mimeType: String,
        isNepaliMode: Boolean,
    ) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val isCsv = mimeType.contains("csv", ignoreCase = true)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                if (isNepaliMode) {
                    if (isCsv) "KAROबार कारोबार CSV विवरण" else "KAROबार कारोबार विवरण"
                } else {
                    if (isCsv) "KAROबार Ledger CSV Export" else "KAROबार Spending Statement"
                },
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserTitle = if (isNepaliMode) {
            if (isCsv) "CSV फाइल सेयर गर्नुहोस्" else "PDF विवरण सेयर गर्नुहोस्"
        } else {
            if (isCsv) "Share Statement CSV" else "Share Statement PDF"
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    /**
     * Saves the generated statement file directly to the public Downloads directory on Android 10+ (API 29+)
     * with zero storage permissions required via MediaStore.Downloads.
     */
    fun saveToPublicDownloadsApi29Plus(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String = "application/pdf",
    ): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(UnsupportedOperationException("Use SAF CreateDocument on API < 29"))
        }
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create download entry")
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Could not open download output stream")

            val doneValues = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            fileName
        }
    }

    fun copyPdfToUri(context: Context, sourceFile: File, targetUri: Uri): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Could not open selected destination")
        }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + ellipsis
    }
}
