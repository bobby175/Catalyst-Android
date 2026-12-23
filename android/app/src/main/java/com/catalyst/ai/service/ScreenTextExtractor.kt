package com.catalyst.ai.service

import com.catalyst.ai.data.TransactionType

data class ScreenCaptureResult(
    val rawText: String,
    val amount: Double?,
    val type: TransactionType?,
    val category: String,
    val merchant: String
)

object ScreenTextExtractor {

    fun parseFinancialText(text: String): ScreenCaptureResult {
        val amount = NotificationParser.parseAmount(text)
        val type = NotificationParser.detectTransactionType(text) ?: TransactionType.PENGELUARAN
        val category = NotificationParser.detectCategory(text, type)
        val merchant = NotificationParser.extractMerchant("", text)

        return ScreenCaptureResult(
            rawText = text,
            amount = amount,
            type = type,
            category = category,
            merchant = merchant
        )
    }
}
