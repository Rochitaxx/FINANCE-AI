package com.financeai.app.core.model

/**
 * Monedas soportadas por FINANCE AI.
 * Cada moneda define su código ISO 4217, símbolo visible, etiqueta en español
 * y número de decimales para convertir entre unidades principales y menores enteras.
 */
enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val displayName: String,
    val fractionDigits: Int = 2,
) {
    EUR(code = "EUR", symbol = "€", displayName = "Euro (EUR)", fractionDigits = 2),
    USD(code = "USD", symbol = "$", displayName = "Dólar estadounidense (USD)", fractionDigits = 2),
    GBP(code = "GBP", symbol = "£", displayName = "Libra esterlina (GBP)", fractionDigits = 2),
    MXN(code = "MXN", symbol = "MX$", displayName = "Peso mexicano (MXN)", fractionDigits = 2),
    COP(code = "COP", symbol = "COP$", displayName = "Peso colombiano (COP)", fractionDigits = 2),
    ARS(code = "ARS", symbol = "ARS$", displayName = "Peso argentino (ARS)", fractionDigits = 2),
    CHF(code = "CHF", symbol = "CHF", displayName = "Franco suizo (CHF)", fractionDigits = 2);

    val minorUnitFactor: Long
        get() {
            var factor = 1L
            repeat(fractionDigits) { factor *= 10L }
            return factor
        }

    companion object {
        val DEFAULT: CurrencyCode = EUR

        fun fromCode(code: String?): CurrencyCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEFAULT
    }
}
