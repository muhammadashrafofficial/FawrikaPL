package com.fawrika.app.core.designsystem.teamsicon

val LiverpoolBadge3D = TeamBadge3D(
    id = "liv",
    teamShort = "LIV",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFF00B2A9.toInt(),
    baseColor = 0xFFC8102E.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M24,18 Q48,12 72,18 L68,26 Q48,21 28,26 Z",
            fillColor = 0xFF00B2A9.toInt()
        )
    ),
    emblemLayers = listOf(
        // الشعلتان الذهبيتان
        BadgeLayer3D(
            pathData = "M25,46 C28,51 28,56 25,60 C22,56 22,51 25,46 Z M71,46 C74,51 74,56 71,60 C68,56 68,51 71,46 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // الطائر الأسطوري المجنّح الذهبي
        BadgeLayer3D(
            pathData = "M48,43 L68,29 L64,39 L70,41 L61,48 L66,52 L53,55 L48,52 L43,55 L30,52 L35,48 L26,41 L32,39 L28,29 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M45,29 C45,26 48,25 51,26 L56,28 L52,31 L52,48 L56,64 L48,76 L40,64 L44,48 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M55,28 C59,25 62,26 62,30 C58,31 56,30 55,28 Z",
            fillColor = 0xFF00B2A9.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,44 L51,51 L48,58 L45,51 Z",
            fillColor = 0xFFA60D26.toInt()
        )
    )
)
