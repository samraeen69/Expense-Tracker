package com.example.util

import com.example.data.TransactionCategory

/**
 * Centralized bilingual (English / Nepali Devanagari) strings for KAROबार.
 */
object KarobarStrings {

    fun categoryLabel(category: TransactionCategory, isNepali: Boolean): String {
        if (!isNepali) return category.displayName
        return when (category) {
            TransactionCategory.FOOD -> "खाजा र चिया"
            TransactionCategory.GROCERIES -> "किराना सामान"
            TransactionCategory.TRANSPORT -> "यातायात"
            TransactionCategory.RENT -> "भाडा र बिल"
            TransactionCategory.SHOPPING -> "किनमेल"
            TransactionCategory.HEALTH -> "स्वास्थ्य"
            TransactionCategory.EDUCATION -> "शिक्षा"
            TransactionCategory.ENTERTAINMENT -> "मनोरञ्जन"
            TransactionCategory.SAVINGS_TRANSFER -> "बचत जम्मा"
            TransactionCategory.OTHER_EXPENSE -> "अन्य"
            TransactionCategory.SALARY -> "तलब"
            TransactionCategory.FREELANCE -> "फ्रिलान्स"
            TransactionCategory.BUSINESS -> "व्यापार"
            TransactionCategory.REMITTANCE -> "रेमिट्यान्स"
            TransactionCategory.INVESTMENT -> "प्रतिफल"
            TransactionCategory.GIFT -> "दक्षिणा / बोनस"
            TransactionCategory.OPENING_BALANCE -> "प्रारम्भिक मौज्दात"
        }
    }

    /**
     * Translates well-known starter demo transaction & goal titles into natural Nepali when Nepali mode is ON,
     * while preserving any custom user-entered text untouched.
     */
    fun displayTitle(raw: String, isNepali: Boolean): String {
        if (!isNepali) return raw
        return when (raw) {
            "Himalayan Java & Chiya" -> "हिमालयन जाभा र चिया"
            "Pathao & InDrive Rides" -> "पठाओ र इनड्राइभ यात्रा"
            "UI Design Freelance" -> "डिजाइन फ्रिलान्स आम्दानी"
            "Bhatbhateni Groceries" -> "भाटभटेनी किराना सामान"
            "NEA & WorldLink Fiber" -> "बिजुली र इन्टरनेट बिल"
            "Emergency Fund Deposit" -> "आकस्मिक कोष जम्मा"
            "Room Rent (Lalitpur)" -> "कोठा भाडा (ललितपुर)"
            "Monthly Salary" -> "मासिक तलब"
            "Opening Balance" -> "प्रारम्भिक मौज्दात"
            "Emergency Fund" -> "आकस्मिक कोष"
            "Annapurna Base Camp Trek" -> "अन्नपूर्ण बेस क्याम्प यात्रा"
            "Dashain & Tihar Fund" -> "दशैं र तिहार कोष"
            else -> raw
        }
    }

    fun displayDeadline(raw: String, isNepali: Boolean): String {
        if (!isNepali) return raw
        return when (raw) {
            "6 months reserve" -> "६ महिनाको जगेडा"
            "Autumn Season" -> "शरद ऋतु"
            "Festival Season" -> "चाडपर्वको समय"
            "This Year" -> "यो वर्ष"
            "Flexible" -> "लचिलो समय"
            else -> NepaliCurrencyFormatter.toDevanagariDigits(raw, true)
        }
    }

    fun text(en: String, ne: String, isNepali: Boolean): String = if (isNepali) ne else en
}
