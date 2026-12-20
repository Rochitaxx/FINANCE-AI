package com.financeai.app.core.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Representación monetaria exacta sin errores de coma flotante.
 *
 * [minorUnits] almacena el importe en unidades menores enteras (por ejemplo, céntimos:
 * 1250L representa 12,50 EUR).
 */
data class Money(
    val minorUnits: Long,
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
) {
    val isPositive: Boolean get() = minorUnits > 0L
    val isNegative: Boolean get() = minorUnits < 0L
    val isZero: Boolean get() = minorUnits == 0L

    operator fun plus(other: Money): Money {
        require(currency == other.currency) {
            "No se pueden sumar monedas distintas: ${currency.code} y ${other.currency.code}"
        }
        return Money(Math.addExact(minorUnits, other.minorUnits), currency)
    }

    operator fun minus(other: Money): Money {
        require(currency == other.currency) {
            "No se pueden restar monedas distintas: ${currency.code} y ${other.currency.code}"
        }
        return Money(Math.subtractExact(minorUnits, other.minorUnits), currency)
    }

    operator fun unaryMinus(): Money = Money(Math.negateExact(minorUnits), currency)

    fun absValue(): Money = Money(abs(minorUnits), currency)

    companion object {
        fun zero(currency: CurrencyCode = CurrencyCode.DEFAULT): Money = Money(0L, currency)
    }
}

/**
 * Formatea y parsea importes monetarios de forma determinista y sin pérdida de precisión.
 */
object MoneyFormatter {

    private val spanishLocale = Locale.forLanguageTag("es-ES")

    fun format(
        money: Money,
        showPlusSign: Boolean = false,
    ): String {
        val factor = money.currency.minorUnitFactor
        val absoluteMinor = abs(money.minorUnits)
        val integerPart = absoluteMinor / factor
        val fractionalPart = absoluteMinor % factor

        val symbols = DecimalFormatSymbols(spanishLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val integerFormatter = DecimalFormat("#,##0", symbols)
        val formattedInteger = integerFormatter.format(integerPart)

        val numberText = if (money.currency.fractionDigits > 0) {
            val fractionText = fractionalPart.toString().padStart(money.currency.fractionDigits, '0')
            "$formattedInteger,$fractionText"
        } else {
            formattedInteger
        }

        val sign = when {
            money.minorUnits < 0L -> "-"
            showPlusSign && money.minorUnits > 0L -> "+"
            else -> ""
        }

        return when (money.currency) {
            CurrencyCode.EUR -> "$sign$numberText ${money.currency.symbol}"
            else -> "$sign${money.currency.symbol}$numberText"
        }
    }

    /**
     * Convierte una entrada de texto de usuario (admite ',' o '.' decimal) a [Money] exacto.
     * Devuelve null si el formato no es válido o excede el máximo permitido.
     */
    fun parseInput(
        rawInput: String,
        currency: CurrencyCode = CurrencyCode.DEFAULT,
        allowZero: Boolean = false,
        allowNegative: Boolean = false,
    ): Money? {
        val cleaned = rawInput.trim().replace(" ", "")
        if (cleaned.isEmpty()) return null

        val negative = cleaned.startsWith("-")
        if (negative && !allowNegative) return null

        val unsigned = if (negative || cleaned.startsWith("+")) cleaned.substring(1) else cleaned
        if (unsigned.isEmpty()) return null

        // Normalizar separador decimal único evitando confusión de miles con punto o coma
        val normalized = unsigned.replace(',', '.')
        val parts = normalized.split('.')
        if (parts.size > 2) return null

        val wholeStr = parts[0].ifEmpty { "0" }
        val fractionStr = if (parts.size == 2) parts[1] else ""

        if (!wholeStr.all { it.isDigit() } || !fractionStr.all { it.isDigit() }) return null
        if (fractionStr.length > currency.fractionDigits) return null

        val wholeValue = wholeStr.toLongOrNull() ?: return null
        val paddedFraction = fractionStr.padEnd(currency.fractionDigits, '0')
        val fractionValue = if (paddedFraction.isEmpty()) 0L else paddedFraction.toLongOrNull() ?: return null

        val totalMinor = runCatching {
            val base = Math.multiplyExact(wholeValue, currency.minorUnitFactor)
            val combined = Math.addExact(base, fractionValue)
            if (negative) Math.negateExact(combined) else combined
        }.getOrNull() ?: return null

        if (!allowZero && totalMinor == 0L) return null
        return Money(totalMinor, currency)
    }
}
