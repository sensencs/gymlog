package com.example.gymlog.data

/**
 * 数据集中的分类是英文；界面上尽量用中文展示，同时保留原始值回退，
 * 这样搜索时输入中文或英文都能命中。
 */
object ExerciseLabels {
    private val bodyParts = mapOf(
        "upper arms" to "上臂",
        "upper legs" to "大腿",
        "back" to "背部",
        "waist" to "腰部",
        "chest" to "胸部",
        "shoulders" to "肩部",
        "lower legs" to "小腿",
        "lower arms" to "前臂",
        "cardio" to "有氧",
        "neck" to "颈部",
    )

    private val targets = mapOf(
        "abs" to "腹肌",
        "pectorals" to "胸肌",
        "biceps" to "肱二头肌",
        "glutes" to "臀肌",
        "delts" to "三角肌",
        "triceps" to "肱三头肌",
        "upper back" to "上背",
        "lats" to "背阔肌",
        "calves" to "小腿肌",
        "quads" to "股四头肌",
        "forearms" to "前臂肌",
        "cardiovascular system" to "心血管系统",
        "hamstrings" to "腘绳肌",
        "spine" to "脊柱",
        "traps" to "斜方肌",
        "adductors" to "内收肌",
        "serratus anterior" to "前锯肌",
        "abductors" to "外展肌",
        "levator scapulae" to "肩胛提肌",
    )

    private val equipment = mapOf(
        "body weight" to "自重",
        "dumbbell" to "哑铃",
        "cable" to "绳索",
        "barbell" to "杠铃",
        "leverage machine" to "杠杆器械",
        "band" to "弹力带",
        "smith machine" to "史密斯机",
        "kettlebell" to "壶铃",
        "weighted" to "负重",
        "stability ball" to "健身球",
        "ez barbell" to "EZ 杠铃",
        "assisted" to "辅助",
        "sled machine" to "雪橇器械",
        "medicine ball" to "药球",
        "rope" to "绳索",
        "roller" to "滚轮",
        "resistance band" to "阻力带",
        "bosu ball" to "波速球",
        "olympic barbell" to "奥林匹克杠铃",
        "wheel roller" to "健腹轮",
        "upper body ergometer" to "上肢功率车",
        "skierg machine" to "滑雪机",
        "hammer" to "锤",
        "stationary bike" to "动感单车",
        "tire" to "轮胎",
        "trap bar" to "六角杠",
        "elliptical machine" to "椭圆机",
        "stepmill machine" to "爬楼机",
    )

    fun bodyPart(raw: String?): String = label(raw, bodyParts)

    fun target(raw: String?): String = label(raw, targets)

    fun equipment(raw: String?): String = label(raw, equipment)

    private fun label(raw: String?, labels: Map<String, String>): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return ""
        return labels[value.lowercase()] ?: value
    }
}
