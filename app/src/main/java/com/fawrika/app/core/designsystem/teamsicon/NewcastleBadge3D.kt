package com.fawrika.app.core.designsystem.teamsicon

val NewcastleBadge3D = TeamBadge3D(
    id = "new",
    teamShort = "NEW",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFD4AF37.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M23,10 L34,10 L34,90 L23,90 Z M43,10 L53,10 L53,90 L43,90 Z M62,10 L73,10 L73,90 L62,90 Z",
            fillColor = 0xFF141414.toInt()
        )
    ),
    emblemLayers = listOf(
        // درع القلعة الداخلي الداكن
        BadgeLayer3D(
            pathData = "M28,33 L68,33 L68,60 C68,69 58,76 48,79 C38,76 28,69 28,60 Z",
            fillColor = 0xFF141418.toInt(),
            strokeColor = 0xFFD4AF37.toInt(),
            strokeWidth = 2.4f,
            embossed = true,
            metallic = true
        ),
        // برج القلعة الذهبي المجسّم
        BadgeLayer3D(
            pathData = "M35,44 L35,38 L40,38 L40,42 L45,42 L45,38 L51,38 L51,42 L56,42 L56,38 L61,38 L61,44 L59,46 L59,66 L37,66 L37,46 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M43,66 L43,56 C43,52 53,52 53,56 L53,66 Z M41,47 L45,47 L45,51 L41,51 Z M51,47 L55,47 L55,51 L51,51 Z",
            fillColor = 0xFF141418.toInt()
        ),
        // الراية السماوية فوق البرج
        BadgeLayer3D(
            pathData = "M48,19 L48,38",
            strokeColor = 0xFFD4AF37.toInt(),
            strokeWidth = 2f,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,20 L61,24.5 L48,29 Z",
            fillColor = 0xFF38BDF8.toInt(),
            embossed = true
        )
    )
)
