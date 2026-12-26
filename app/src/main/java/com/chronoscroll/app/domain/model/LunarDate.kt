package com.chronoscroll.app.domain.model

data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean = false
) {
    fun displayMonthDay(): String {
        val leapPrefix = if (isLeapMonth) "闰" else ""
        val monthName = MONTH_NAMES.getOrElse(month - 1) { "${month}月" }
        val dayName = DAY_NAMES.getOrElse(day - 1) { "${day}日" }
        return "$leapPrefix$monthName$dayName"
    }

    fun ganZhiYear(): String {
        val stemIndex = Math.floorMod(year - 4, 10)
        val branchIndex = Math.floorMod(year - 4, 12)
        return "${HEAVENLY_STEMS[stemIndex]}${EARTHLY_BRANCHES[branchIndex]}年"
    }

    fun zodiac(): String = ZODIAC_ANIMALS[Math.floorMod(year - 4, 12)]

    fun displayFull(): String = "${ganZhiYear()} ${displayMonthDay()}"

    companion object {
        private val MONTH_NAMES = arrayOf(
            "正月", "二月", "三月", "四月", "五月", "六月",
            "七月", "八月", "九月", "十月", "冬月", "腊月"
        )
        private val DAY_NAMES = arrayOf(
            "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
        )
        private val HEAVENLY_STEMS = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
        private val EARTHLY_BRANCHES = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
        private val ZODIAC_ANIMALS = arrayOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")
    }
}
