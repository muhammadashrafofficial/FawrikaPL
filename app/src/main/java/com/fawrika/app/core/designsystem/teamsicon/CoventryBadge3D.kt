package com.fawrika.app.core.designsystem.teamsicon

val CoventryBadge3D = TeamBadge3D(
    id = "cov",
    teamShort = "COV",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFF1B365D.toInt(),
    baseColor = 0xFF77BBFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,10 L82,10 L82,26 L14,26 Z",
            fillColor = 0xFF1B365D.toInt()
        )
    ),
    emblemLayers = listOf(
        // برج القلعة الأبيض فوق الفيل
        BadgeLayer3D(
            pathData = "M34,34 L34,28 L39,28 L39,31 L43,31 L43,28 L49,28 L49,31 L53,31 L53,28 L58,28 L58,34 L56,43 L36,43 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M43,35 L49,35 L49,41 L43,41 Z",
            fillColor = 0xFF1B365D.toInt()
        ),
        // الفيل الكحلي المجسّم
        BadgeLayer3D(
            pathData = "M29,44 L58,44 C64,44 68,48 68,54 L68,59 C71,59 73,56 73,52 L77,53 C77,61 72,65 65,64 L62,63 L62,73 L55,73 L55,63 L41,63 L41,73 L34,73 L34,60 L28,60 L26,53 C26,48 27,44 29,44 Z",
            fillColor = 0xFF1B365D.toInt(),
            embossed = true
        ),
        // الناب العاجي والأذن السماوية
        BadgeLayer3D(
            pathData = "M62,56 C67,57 70,56 72,53 C71,58 67,60 62,59 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M50,48 C56,47 59,51 58,57 C54,58 50,55 50,48 Z",
            fillColor = 0xFF77BBFF.toInt()
        )
    )
)
