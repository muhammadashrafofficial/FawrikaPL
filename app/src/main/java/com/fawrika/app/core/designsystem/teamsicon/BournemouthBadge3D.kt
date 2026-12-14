package com.fawrika.app.core.designsystem.teamsicon

val BournemouthBadge3D = TeamBadge3D(
    id = "bou",
    teamShort = "BOU",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFD4AF37.toInt(),
    baseColor = 0xFFDA291C.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M27,10 L38,10 L38,90 L27,90 Z M58,10 L69,10 L69,90 L58,90 Z",
            fillColor = 0xFF141414.toInt()
        )
    ),
    emblemLayers = listOf(
        // الميدالية الوسطى الداكنة بإطار ذهبي مجسّم
        BadgeLayer3D(
            pathData = "M48,52 m-21,0 a21,21 0 1,0 42,0 a21,21 0 1,0 -42,0",
            fillColor = 0xFF16161A.toInt(),
            strokeColor = 0xFFD4AF37.toInt(),
            strokeWidth = 2.8f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M40,56 C41,45 45,39 50,36 C53,41 56,47 57,56",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 2.8f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M50,36 C56,33 61,35 61,40 C56,41 52,39 50,36 Z",
            fillColor = 0xFF10B981.toInt(),
            embossed = true
        ),
        // ثمرتا الكرز المجسّمتان
        BadgeLayer3D(
            pathData = "M39,58 m-8,0 a8,8 0 1,0 16,0 a8,8 0 1,0 -16,0",
            fillColor = 0xFFEF233C.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M57,59 m-8,0 a8,8 0 1,0 16,0 a8,8 0 1,0 -16,0",
            fillColor = 0xFFEF233C.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M36,55 m-2.1,0 a2.1,2.1 0 1,0 4.2,0 a2.1,2.1 0 1,0 -4.2,0 M54,56 m-2.1,0 a2.1,2.1 0 1,0 4.2,0 a2.1,2.1 0 1,0 -4.2,0",
            fillColor = 0xCCFFFFFF.toInt()
        )
    )
)
