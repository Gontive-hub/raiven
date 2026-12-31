package com.example.game

enum class CraftSkillId(
    val id: String,
    val nameAr: String,
    val shortAr: String,
    val descAr: String,
    val accentHex: Long,
    val milestones: List<Pair<Int, String>>
) {
    ALCHEMY(
        id = "alchemy",
        nameAr = "الكيميائي",
        shortAr = "كيمياء",
        descAr = "تصعد عند إنتاج البوشنات؛ كل بوشن تحتاج مستوى معيناً لصناعتها",
        accentHex = 0xFF4ADE80,
        milestones = listOf(
            1 to "بوشن المستوى المنخفض (قوة، رشاقة، مهارة، سموم)",
            3 to "بوشن المستوى المتوسط",
            5 to "بوشن المستوى العالي"
        )
    ),
    CARPENTRY(
        id = "carpentry",
        nameAr = "النجارة",
        shortAr = "نجار",
        descAr = "مستوى النجار — ستُضاف تفاصيله ووصفاته لاحقاً",
        accentHex = 0xFFD99B52,
        milestones = listOf(
            1 to "الأساسيات الخشبية (قريباً)",
            3 to "أعمال النجارة المتوسطة (قريباً)",
            5 to "أعمال النجارة المتقدمة (قريباً)"
        )
    ),
    MINING(
        id = "mining",
        nameAr = "التعدين",
        shortAr = "تعدين",
        descAr = "لجمع المعادن والبلورات؛ كل بلورة تحتاج مستوى معيناً لجمعها",
        accentHex = 0xFF38BDF8,
        milestones = listOf(
            1 to "بلورات المستوى المنخفض",
            3 to "بلورات المعادن النادرة",
            5 to "بلورات الأسطورة العليا"
        )
    ),
    SMITHING(
        id = "smithing",
        nameAr = "الصياغة",
        shortAr = "صياغة",
        descAr = "لإنتاج الأدوات والمعدات؛ كل أداة تحتاج مستوى معيناً لصناعتها",
        accentHex = 0xFFF59E0B,
        milestones = listOf(
            1 to "أدوات ابتدائية",
            3 to "أدوات متوسطة ومتينة",
            5 to "أدوات احترافية متقدمة"
        )
    ),
    STONE_CRAFT(
        id = "stone_craft",
        nameAr = "صنعة الأحجار",
        shortAr = "أحجار",
        descAr = "خاصة بتطوير الأسلحة؛ كل حجر تطوير يحتاج مستوى معيناً لتطويره",
        accentHex = 0xFFC084FC,
        milestones = listOf(
            1 to "أحجار تطوير منخفضة (+1 إلى +3)",
            3 to "أحجار تطوير متوسطة (+4 إلى +7)",
            5 to "أحجار تطوير عالية (+8 إلى +10)"
        )
    ),
    FISHING(
        id = "fishing",
        nameAr = "صيد السمك",
        shortAr = "صيد",
        descAr = "كلما صعد مستواك تستطيع صيد أنواع أفضل من الأسماك",
        accentHex = 0xFF2DD4BF,
        milestones = listOf(
            1 to "أسماك الساحل العادية",
            3 to "أسماك النهر النادرة",
            5 to "أسماك الأعماق الأسطورية"
        )
    ),
    COOKING(
        id = "cooking",
        nameAr = "الطبخ",
        shortAr = "طبخ",
        descAr = "كلما صعد مستواك تستطيع طبخ أطباق أفضل ومفيدة أكثر",
        accentHex = 0xFFFB7185,
        milestones = listOf(
            1 to "أطباق يومية بسيطة",
            3 to "أطباق قتالية متوسطة",
            5 to "ولائم ملكية فاخرة"
        )
    ),
    FARMING(
        id = "farming",
        nameAr = "الزراعة",
        shortAr = "زراعة",
        descAr = "كلما صعد مستواك تستطيع زراعة نباتات أفضل وتربية حيوانات أفضل",
        accentHex = 0xFFA3E635,
        milestones = listOf(
            1 to "نباتات وحيوانات المزرعة الأساسية",
            3 to "محاصيل ومواشي نادرة",
            5 to "نباتات سحرية وحيوانات فاخرة"
        )
    );

    companion object {
        const val MAX_LEVEL = 50
        fun xpForNextLevel(level: Int): Int = 40 + (level - 1) * 35
    }
}

data class CraftSkillProgress(
    val level: Int = 1,
    val xp: Int = 0
) {
    val xpNeeded: Int get() = CraftSkillId.xpForNextLevel(level)
    val fraction: Float get() = if (level >= CraftSkillId.MAX_LEVEL) 1f else (xp.toFloat() / xpNeeded.coerceAtLeast(1)).coerceIn(0f, 1f)
}
