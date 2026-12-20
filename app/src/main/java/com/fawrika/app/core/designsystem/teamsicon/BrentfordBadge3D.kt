package com.fawrika.app.core.designsystem.teamsicon

val BrentfordBadge3D = TeamBadge3D(
    id = "bre",
    teamShort = "BRE",
    shape = Badge3DShape.CIRCLE,
    rimColor = 0xFFE30613.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,48 m-35,0 a35,35 0 1,0 70,0 a35,35 0 1,0 -70,0",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,48 m-29,0 a29,29 0 1,0 58,0 a29,29 0 1,0 -58,0",
            fillColor = 0xFFE30613.toInt()
        ),
        BadgeLayer3D(
            pathData = "M35,21 L42,19 L42,77 L35,75 Z M54,19 L61,21 L61,75 L54,77 Z",
            fillColor = 0xFFFFFFFF.toInt()
        )
    ),
    emblemLayers = listOf(
        // أجنحة النحلة المجسّمة
        BadgeLayer3D(
            pathData = "M46,45 C32,30 18,36 23,48 C27,56 39,53 46,49 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2.2f,
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M50,45 C64,30 78,36 73,48 C69,56 57,53 50,49 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2.2f,
            embossed = true
        ),
        // جسم النحلة الذهبي
        BadgeLayer3D(
            pathData = "M48,34 C55,34 59,43 58,54 C57,64 52,71 48,74 C44,71 39,64 38,54 C37,43 41,34 48,34 Z",
            fillColor = 0xFFFACC15.toInt(),
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2.4f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M39,46 L57,46 L57,51 L39,51 Z M40,56 L56,56 L55,61 L41,61 Z M43,66 L53,66 L48,74 Z",
            fillColor = 0xFF111111.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,31 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0",
            fillColor = 0xFF18181B.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M44,26 L39,20 M52,26 L57,20",
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2.4f,
            embossed = true
        )
    )
)
