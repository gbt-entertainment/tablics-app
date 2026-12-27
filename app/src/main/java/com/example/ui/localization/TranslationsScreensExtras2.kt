package com.example.ui.localization

object AppL10nExtras2 {

    fun hideBtn(lang: AppLanguage) = loc(
        lang,
        en = "Hide", az = "Gizlət", ru = "Скрыть"
    )

    fun idCardDeletePhotoCd(lang: AppLanguage) = loc(
        lang,
        en = "Delete photo", az = "Şəkli sil", ru = "Удалить фото"
    )

    fun idCardEditTitle(lang: AppLanguage) = loc(
        lang,
        en = "Edit Student Pass", az = "Şagird vəsiqəsini redaktə et", ru = "Редактировать карту"
    )

    fun minutesShortUnit(mins: Int, lang: AppLanguage) = loc(
        lang,
        en = "${mins}m", az = "${mins} dəq", ru = "${mins} м"
    )
}
