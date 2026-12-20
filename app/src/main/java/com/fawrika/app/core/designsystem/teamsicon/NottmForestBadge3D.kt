package com.fawrika.app.core.designsystem.teamsicon

val NottmForestBadge3D = TeamBadge3D(
    id = "nfo",
    teamShort = "NFO",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFFFFFFF.toInt(),
    baseColor = 0xFFDD0000.toInt(),
    emblemLayers = listOf(
        // النجمتان الأوروبيتان الذهبيتان
        BadgeLayer3D(
            pathData = "M37,16 L38.6,19.4 L42.3,19.8 L39.5,22.2 L40.3,25.8 L37,23.9 L33.7,25.8 L34.5,22.2 L31.7,19.8 L35.4,19.4 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M59,16 L60.6,19.4 L64.3,19.8 L61.5,22.2 L62.3,25.8 L59,23.9 L55.7,25.8 L56.5,22.2 L53.7,19.8 L57.4,19.4 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // شجرة الغابة البيضاء المجسّمة
        BadgeLayer3D(
            pathData = "M48,29 C54,29 58,33 58,38 C63,39 66,44 65,49 C64,54 59,57 53,57 L43,57 C37,57 32,54 31,49 C30,44 33,39 38,38 C38,33 42,29 48,29 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M44,54 L52,54 L54,67 L42,67 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,37 C51,37 53,39 53,42 C53,46 48,49 48,49 C48,49 43,46 43,42 C43,39 45,37 48,37 Z",
            fillColor = 0xFFB80000.toInt()
        ),
        // موجتا نهر ترينت
        BadgeLayer3D(
            pathData = "M29,71 Q38,66 48,71 T67,71 M34,78 Q41,74 48,78 T62,78",
            strokeColor = 0xFFFFFFFF.toInt(),
            strokeWidth = 3.2f,
            embossed = true
        )
    )
)
