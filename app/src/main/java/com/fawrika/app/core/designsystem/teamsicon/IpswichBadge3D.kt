package com.fawrika.app.core.designsystem.teamsicon

val IpswichBadge3D = TeamBadge3D(
    id = "ips",
    teamShort = "IPS",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFFFFFFF.toInt(),
    baseColor = 0xFF0044A9.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M22,65 L48,80 L74,65 L70,73 L48,86 L26,73 Z",
            fillColor = 0xFFDC2626.toInt()
        )
    ),
    emblemLayers = listOf(
        // النجوم العلوية
        BadgeLayer3D(
            pathData = "M48,16 L49.4,19 L52.6,19.3 L50.1,21.4 L50.9,24.5 L48,22.8 L45.1,24.5 L45.9,21.4 L43.4,19.3 L46.6,19 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M34,21 m-2.2,0 a2.2,2.2 0 1,0 4.4,0 a2.2,2.2 0 1,0 -4.4,0 M62,21 m-2.2,0 a2.2,2.2 0 1,0 4.4,0 a2.2,2.2 0 1,0 -4.4,0",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        // رأس الحصان الأبيض المجسّم
        BadgeLayer3D(
            pathData = "M43,27 L49,31 L53,27 L55,34 C62,36 67,42 68,49 L62,53 L56,50 L51,51 C53,57 57,62 62,67 L34,67 C33,57 35,47 41,40 L37,39 L42,34 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M56,41 m-2,0 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0",
            fillColor = 0xFF0044A9.toInt()
        ),
        BadgeLayer3D(
            pathData = "M43,39 C40,45 39,53 41,62",
            strokeColor = 0xFF0044A9.toInt(),
            strokeWidth = 2.2f
        )
    )
)
