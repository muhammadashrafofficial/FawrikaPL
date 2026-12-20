package com.fawrika.app.core.designsystem.teamsicon

val FulhamBadge3D = TeamBadge3D(
    id = "ful",
    teamShort = "FUL",
    shape = Badge3DShape.SHIELD_FLAT_TOP,
    rimColor = 0xFF2B2B30.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,14 L82,14 L82,90 L48,90 Z",
            fillColor = 0xFF171717.toInt()
        ),
        BadgeLayer3D(
            pathData = "M14,56 L82,22 L82,36 L14,70 Z",
            fillColor = 0xFFCC0000.toInt()
        )
    ),
    emblemLayers = listOf(
        // الماسة المركزية المجسّمة
        BadgeLayer3D(
            pathData = "M48,26 L64,48 L48,70 L32,48 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2.5f,
            embossed = true
        ),
        // السيفان القرمزيان المتقاطعان
        BadgeLayer3D(
            pathData = "M40,38 L56,58 M56,38 L40,58",
            strokeColor = 0xFFCC0000.toInt(),
            strokeWidth = 4f,
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,48 m-4.5,0 a4.5,4.5 0 1,0 9,0 a4.5,4.5 0 1,0 -9,0",
            fillColor = 0xFF171717.toInt(),
            embossed = true,
            metallic = true
        )
    )
)
