package com.fawrika.app.core.designsystem.teamsicon

val EvertonBadge3D = TeamBadge3D(
    id = "eve",
    teamShort = "EVE",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFFFFFFF.toInt(),
    baseColor = 0xFF003399.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,10 L82,14 L82,90 L48,90 Z",
            fillColor = 0x26000000
        )
    ),
    emblemLayers = listOf(
        // أكاليل الغار الذهبية
        BadgeLayer3D(
            pathData = "M29,70 C21,59 21,44 29,34 M67,70 C75,59 75,44 67,34",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 3.5f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M24,45 L29,48 L25,52 Z M23,55 L29,57 L26,62 Z M72,45 L67,48 L71,52 Z M73,55 L67,57 L70,62 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // برج المنارة الأبيض المجسّم
        BadgeLayer3D(
            pathData = "M48,20 L63,36 L33,36 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,18 m-2.5,0 a2.5,2.5 0 1,0 5,0 a2.5,2.5 0 1,0 -5,0",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M36,38 L60,38 L63,72 L33,72 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M30,72 L66,72 L68,76 L28,76 Z",
            fillColor = 0xFFE2E8F0.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M43,72 L43,58 C43,54 53,54 53,58 L53,72 Z M45,44 L51,44 L51,50 L45,50 Z",
            fillColor = 0xFF002673.toInt()
        )
    )
)
