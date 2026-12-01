package eti.lucasgomes.makalu.components.format

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

private val appCurrency: Currency = Currency.getInstance("USD")

internal class MoneyFormatter(locale: Locale) {
    private val numberFormat = NumberFormat.getCurrencyInstance(locale).apply {
        currency = appCurrency
        minimumFractionDigits = appCurrency.defaultFractionDigits
        maximumFractionDigits = appCurrency.defaultFractionDigits
    }

    fun format(amount: BigDecimal): String = numberFormat.format(amount)
}
