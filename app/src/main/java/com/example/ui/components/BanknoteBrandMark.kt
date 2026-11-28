package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TransactionCategory
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.PlusJakartaSansFamily

/**
 * Authentic "KAROबार" brand lockup matching Screens 1 and 2:
 * Bold geometric sans "KARO" paired with baseline-tucked Devanagari "बार".
 */
@Composable
fun KarobarBrandLockup(
    color: Color,
    modifier: Modifier = Modifier,
    karoSize: TextUnit = 54.sp,
    barSize: TextUnit = 22.sp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = stringResource(R.string.brand_karo),
            color = color,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = karoSize,
            letterSpacing = (-1.2).sp,
            lineHeight = karoSize,
        )
        Text(
            text = stringResource(R.string.brand_bar),
            color = color,
            fontFamily = DevanagariFamily,
            fontWeight = FontWeight.Bold,
            fontSize = barSize,
            modifier = Modifier.padding(start = 1.dp, bottom = 3.dp),
        )
    }
}

/**
 * Subtle banknote filigree hairline divider with diamond centerpiece.
 */
@Composable
fun BanknoteFiligreeDivider(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val diamondRadius = 3.dp.toPx()

        drawLine(
            color = color.copy(alpha = 0.7f),
            start = Offset(0f, midY),
            end = Offset(midX - diamondRadius * 2f, midY),
            strokeWidth = 1.2.dp.toPx(),
        )
        drawLine(
            color = color.copy(alpha = 0.7f),
            start = Offset(midX + diamondRadius * 2f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.2.dp.toPx(),
        )
        drawCircle(
            color = color,
            radius = diamondRadius,
            center = Offset(midX, midY),
        )
    }
}

fun categoryIcon(category: TransactionCategory): ImageVector {
    return when (category) {
        TransactionCategory.FOOD -> Icons.Rounded.LocalCafe
        TransactionCategory.GROCERIES -> Icons.Rounded.ShoppingCart
        TransactionCategory.TRANSPORT -> Icons.Rounded.DirectionsCar
        TransactionCategory.RENT -> Icons.Rounded.Home
        TransactionCategory.SHOPPING -> Icons.Rounded.ShoppingBag
        TransactionCategory.HEALTH -> Icons.Rounded.LocalHospital
        TransactionCategory.EDUCATION -> Icons.Rounded.School
        TransactionCategory.ENTERTAINMENT -> Icons.Rounded.Movie
        TransactionCategory.SAVINGS_TRANSFER -> Icons.Rounded.Savings
        TransactionCategory.OTHER_EXPENSE -> Icons.Rounded.ReceiptLong
        TransactionCategory.SALARY -> Icons.Rounded.Payments
        TransactionCategory.FREELANCE -> Icons.Rounded.LaptopMac
        TransactionCategory.BUSINESS -> Icons.Rounded.Storefront
        TransactionCategory.REMITTANCE -> Icons.Rounded.Public
        TransactionCategory.INVESTMENT -> Icons.Rounded.TrendingUp
        TransactionCategory.GIFT -> Icons.Rounded.CardGiftcard
        TransactionCategory.OPENING_BALANCE -> Icons.Rounded.AccountBalanceWallet
    }
}

fun categoryColor(category: TransactionCategory): Color {
    return when (category) {
        TransactionCategory.FOOD -> Color(0xFFB53B46)
        TransactionCategory.GROCERIES -> Color(0xFF2D7A56)
        TransactionCategory.TRANSPORT -> Color(0xFF3E6B89)
        TransactionCategory.RENT -> Color(0xFF8C2E39)
        TransactionCategory.SHOPPING -> Color(0xFFA66321)
        TransactionCategory.HEALTH -> Color(0xFF2B7A78)
        TransactionCategory.EDUCATION -> Color(0xFF56529A)
        TransactionCategory.ENTERTAINMENT -> Color(0xFF9C4A7E)
        TransactionCategory.SAVINGS_TRANSFER -> Color(0xFFB0842D)
        TransactionCategory.OTHER_EXPENSE -> Color(0xFF6B5B5E)
        TransactionCategory.SALARY -> Color(0xFF1F7A4D)
        TransactionCategory.FREELANCE -> Color(0xFF2C6E91)
        TransactionCategory.BUSINESS -> Color(0xFF8C5B21)
        TransactionCategory.REMITTANCE -> Color(0xFF2E6B5C)
        TransactionCategory.INVESTMENT -> Color(0xFF4B6B2E)
        TransactionCategory.GIFT -> Color(0xFFA3475E)
        TransactionCategory.OPENING_BALANCE -> Color(0xFF6A4C3E)
    }
}

