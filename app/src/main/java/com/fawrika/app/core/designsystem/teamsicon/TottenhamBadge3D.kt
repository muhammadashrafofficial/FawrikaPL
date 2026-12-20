package com.fawrika.app.core.designsystem.teamsicon

val TottenhamBadge3D = TeamBadge3D(
    id = "tot",
    teamShort = "TOT",
    shape = Badge3DShape.CIRCLE,
    rimColor = 0xFF132257.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,48 m-35,0 a35,35 0 1,0 70,0 a35,35 0 1,0 -70,0",
            strokeColor = 0xFF132257.toInt(),
            strokeWidth = 2.2f
        )
    ),
    emblemLayers = listOf(
        // الكرة الكحلية الكلاسيكية
        BadgeLayer3D(
            pathData = "M48,68 m-11,0 a11,11 0 1,0 22,0 a11,11 0 1,0 -22,0",
            fillColor = 0xFF132257.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,57 L48,79 M38,65 Q48,71 58,65 M40,74 Q48,69 56,74",
            strokeColor = 0xFFFFFFFF.toInt(),
            strokeWidth = 1.8f
        ),
        // ساقا الديك
        BadgeLayer3D(
            pathData = "M45,50 L45,58 M51,50 L51,58",
            strokeColor = 0xFF132257.toInt(),
            strokeWidth = 2.8f,
            embossed = true
        ),
        // الديك الشامخ ثلاثي الأبعاد
        BadgeLayer3D(
            pathData = "M34,27 L40,24 C41,21 44,20 47,21 L47,17 L50,20 L52,18 L52,23 C50,26 49,30 51,34 C55,35 61,32 65,24 C67,30 65,36 60,40 L68,36 C67,43 61,49 52,51 L43,51 C37,50 35,44 37,37 C38,33 39,30 39,28 Z",
            fillColor = 0xFF132257.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M43,24.5 m-1.3,0 a1.3,1.3 0 1,0 2.6,0 a1.3,1.3 0 1,0 -2.6,0",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        BadgeLayer3D(
            pathData = "M42,41 C47,44 53,43 58,39",
            strokeColor = 0xFFFFFFFF.toInt(),
            strokeWidth = 1.6f
        )
    )
)
