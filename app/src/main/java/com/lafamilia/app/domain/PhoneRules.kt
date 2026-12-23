package com.lafamilia.app.domain

/** A country in the picker: its flag, name key and calling code. */
data class Country(val iso: String, val flag: String, val dialCode: String)

/** Phone number and SMS code rules, kept free of Android so they can be tested. */
object PhoneRules {

    const val CODE_LENGTH = 6

    /** Seconds before "Resend code" can be tapped. */
    const val RESEND_SECONDS = 60

    /** Egypt first (the default), then nearby countries and the big ones abroad. */
    val COUNTRIES = listOf(
        Country("EG", "🇪🇬", "+20"),
        Country("SA", "🇸🇦", "+966"),
        Country("AE", "🇦🇪", "+971"),
        Country("KW", "🇰🇼", "+965"),
        Country("QA", "🇶🇦", "+974"),
        Country("JO", "🇯🇴", "+962"),
        Country("GB", "🇬🇧", "+44"),
        Country("DE", "🇩🇪", "+49"),
        Country("US", "🇺🇸", "+1")
    )

    /**
     * The full number Firebase wants ("+201000000001"), or null if it cannot be one.
     * Spaces, dashes and the leading 0 people type at home ("0100 …") are dropped.
     */
    fun fullNumber(country: Country, typed: String): String? {
        var digits = typed.filter { it.isDigit() }
        // Someone may type the country code again ("20100…" or "0020100…").
        val code = country.dialCode.drop(1)
        if (digits.startsWith("00$code")) digits = digits.drop(2 + code.length)
        else if (digits.startsWith(code) && digits.length > 10) digits = digits.drop(code.length)
        digits = digits.trimStart('0')
        val ok = if (country.iso == "EG") digits.length == 10 && digits.startsWith("1") else digits.length in 6..12
        return if (ok) country.dialCode + digits else null
    }

    /** "+20 100 000 0001": easier to read back than one long run of digits. */
    fun pretty(full: String): String {
        val country = COUNTRIES.firstOrNull { full.startsWith(it.dialCode) } ?: return full
        val rest = full.removePrefix(country.dialCode)
        val groups = if (rest.length == 10) listOf(rest.take(3), rest.substring(3, 6), rest.drop(6)) else rest.chunked(3)
        return country.dialCode + " " + groups.joinToString(" ")
    }

    /** Only digits, at most six. */
    fun cleanCode(typed: String): String = typed.filter { it.isDigit() }.take(CODE_LENGTH)

    fun isCompleteCode(code: String) = code.length == CODE_LENGTH && code.all { it.isDigit() }

    /** "0:45" for the resend timer. */
    fun countdown(seconds: Int) = "%d:%02d".format(seconds.coerceAtLeast(0) / 60, seconds.coerceAtLeast(0) % 60)
}
