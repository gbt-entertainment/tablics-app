package com.example.data.country

data class CountryInfo(
    val code: String,
    val name: String,
    val flag: String,
    val hasSaturdaySchool: Boolean,
    val description: String
)

object CountryHelper {
    val allCountries = listOf(
        CountryInfo("RU", "Россия", "🇷🇺", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("KZ", "Казахстан", "🇰🇿", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("BY", "Беларусь", "🇧🇾", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("UZ", "Узбекистан", "🇺🇿", true, "6-дневка (сб — учебный день, вс — выходной)"),
        CountryInfo("AZ", "Азербайджан", "🇦🇿", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("AM", "Армения", "🇦🇲", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("GE", "Грузия", "🇬🇪", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("KG", "Кыргызстан", "🇰🇬", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("TJ", "Таджикистан", "🇹🇯", true, "6-дневка (сб — учебный день, вс — выходной)"),
        CountryInfo("DE", "Германия", "🇩🇪", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("US", "США", "🇺🇸", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("FR", "Франция", "🇫🇷", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("TR", "Турция", "🇹🇷", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("IL", "Израиль", "🇮🇱", false, "Вс-Чт (пт и сб — выходные)"),
        CountryInfo("AE", "ОАЭ", "🇦🇪", false, "5-дневка (сб и вс — выходные)"),
        CountryInfo("OTHER_5", "Другая страна (5-дневка)", "🌐", false, "5-дневная учебная неделя"),
        CountryInfo("OTHER_6", "Другая страна (6-дневка)", "🌐", true, "6-дневная учебная неделя")
    )

    fun getCountryByCode(code: String): CountryInfo {
        return allCountries.find { it.code.equals(code, ignoreCase = true) } ?: allCountries[0]
    }
}
