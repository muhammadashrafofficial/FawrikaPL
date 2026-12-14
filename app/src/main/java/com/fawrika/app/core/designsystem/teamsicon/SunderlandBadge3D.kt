package com.fawrika.app.core.designsystem.teamsicon

val SunderlandBadge3D = TeamBadge3D(
    id = "sun",
    teamShort = "SUN",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFD4AF37.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M23,10 L34,10 L34,90 L23,90 Z M43,10 L53,10 L53,90 L43,90 Z M62,10 L73,10 L73,90 L62,90 Z",
            fillColor = 0xFFEB172B.toInt()
        )
    ),
    emblemLayers = listOf(
        // ميدالية الدفة البحرية الذهبية
        BadgeLayer3D(
            pathData = "M48,50 m-20,0 a20,20 0 1,0 40,0 a20,20 0 1,0 -40,0",
            fillColor = 0xFF141418.toInt(),
            strokeColor = 0xFFD4AF37.toInt(),
            strokeWidth = 2.8f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,50 m-11,0 a11,11 0 1,0 22,0 a11,11 0 1,0 -22,0",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 2.8f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,34 L48,66 M32,50 L64,50 M37,39 L59,61 M59,39 L37,61",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 2.6f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,50 m-4.5,0 a4.5,4.5 0 1,0 9,0 a4.5,4.5 0 1,0 -9,0",
            fillColor = 0xFFEB172B.toInt(),
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 2f,
            embossed = true,
            metallic = true
        )
    )
)
