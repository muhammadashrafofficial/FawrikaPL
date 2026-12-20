package com.fawrika.app.core.designsystem.teamsicon

val BrightonBadge3D = TeamBadge3D(
    id = "bha",
    teamShort = "BHA",
    shape = Badge3DShape.CIRCLE,
    rimColor = 0xFFFFCD00.toInt(),
    baseColor = 0xFF0057B8.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,48 m-31,0 a31,31 0 1,0 62,0 a31,31 0 1,0 -62,0",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,48 m-27,0 a27,27 0 1,0 54,0 a27,27 0 1,0 -54,0",
            fillColor = 0xFF0057B8.toInt()
        ),
        BadgeLayer3D(
            pathData = "M24,60 Q32,54 40,60 T56,60 T72,60 C67,70 58,75 48,75 C38,75 29,70 24,60 Z",
            fillColor = 0xFF38BDF8.toInt()
        ),
        BadgeLayer3D(
            pathData = "M27,64 Q34,59 41,64 T55,64 T69,64 L66,68 Q56,63 48,68 T30,68 Z",
            fillColor = 0xFFFFFFFF.toInt()
        )
    ),
    emblemLayers = listOf(
        // طائر النورس المحلّق
        BadgeLayer3D(
            pathData = "M22,42 C32,31 44,34 49,43 C56,33 67,29 76,34 C65,37 58,43 52,51 C44,50 38,47 32,48 C28,45 25,43 22,42 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M22,42 L15,44 L23,46 Z",
            fillColor = 0xFFFFCD00.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M49,43 C54,39 62,35 71,34",
            strokeColor = 0xFF003D82.toInt(),
            strokeWidth = 1.5f
        )
    )
)
