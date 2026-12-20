package com.fawrika.app.core.designsystem.teamsicon

val ManCityBadge3D = TeamBadge3D(
    id = "mci",
    teamShort = "MCI",
    shape = Badge3DShape.CIRCLE,
    rimColor = 0xFF1C2C5B.toInt(),
    baseColor = 0xFF6CABDD.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,48 m-33,0 a33,33 0 1,0 66,0 a33,33 0 1,0 -66,0",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,48 m-29,0 a29,29 0 1,0 58,0 a29,29 0 1,0 -58,0",
            fillColor = 0xFF6CABDD.toInt()
        )
    ),
    emblemLayers = listOf(
        // الدرع الداخلي البارز داخل الدائرة
        BadgeLayer3D(
            pathData = "M27,26 L69,26 L69,50 C69,64 58,72 48,76 C38,72 27,64 27,50 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M29.5,28.5 L66.5,28.5 L66.5,48 L29.5,48 Z",
            fillColor = 0xFF6CABDD.toInt()
        ),
        // السفينة الذهبية
        BadgeLayer3D(
            pathData = "M35,44 L61,44 L57,49 L39,49 Z",
            fillColor = 0xFFD4AF37.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M37,42 L43,32 L45,42 Z M46,42 L48,30 L52,42 Z M53,42 L56,33 L59,42 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // النصف السفلي الكحلي والأنهار الثلاثة
        BadgeLayer3D(
            pathData = "M29.5,48 L66.5,48 L66.5,50 C66.5,62 56.5,69.5 48,73.2 C39.5,69.5 29.5,62 29.5,50 Z",
            fillColor = 0xFF1C2C5B.toInt()
        ),
        BadgeLayer3D(
            pathData = "M33,55 L49,71 M40,51 L57,68 M49,50 L63,63",
            strokeColor = 0xFF6CABDD.toInt(),
            strokeWidth = 3.2f
        ),
        // الوردة الحمراء المركزية
        BadgeLayer3D(
            pathData = "M48,60 m-4,0 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0",
            fillColor = 0xFFDC2626.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,60 m-1.5,0 a1.5,1.5 0 1,0 3,0 a1.5,1.5 0 1,0 -3,0",
            fillColor = 0xFFF5D061.toInt(),
            metallic = true
        )
    )
)
