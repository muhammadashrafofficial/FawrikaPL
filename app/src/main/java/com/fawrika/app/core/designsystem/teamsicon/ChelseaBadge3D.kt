package com.fawrika.app.core.designsystem.teamsicon

val ChelseaBadge3D = TeamBadge3D(
    id = "che",
    teamShort = "CHE",
    shape = Badge3DShape.CIRCLE,
    rimColor = 0xFFD4AF37.toInt(),
    baseColor = 0xFF034694.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,48 m-32,0 a32,32 0 1,0 64,0 a32,32 0 1,0 -64,0",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,48 m-27,0 a27,27 0 1,0 54,0 a27,27 0 1,0 -54,0",
            fillColor = 0xFF034694.toInt()
        ),
        BadgeLayer3D(
            pathData = "M18.5,48 m-3,0 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0 M77.5,48 m-3,0 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0",
            fillColor = 0xFFDC2626.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,15.5 L49.4,18.2 L52.3,18.5 L50.1,20.4 L50.7,23.2 L48,21.7 L45.3,23.2 L45.9,20.4 L43.7,18.5 L46.6,18.2 Z",
            fillColor = 0xFFD4AF37.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,72.8 L49.4,75.5 L52.3,75.8 L50.1,77.7 L50.7,80.5 L48,79 L45.3,80.5 L45.9,77.7 L43.7,75.8 L46.6,75.5 Z",
            fillColor = 0xFFD4AF37.toInt(),
            metallic = true
        )
    ),
    emblemLayers = listOf(
        // التاج الملكي الذهبي
        BadgeLayer3D(
            pathData = "M35,37 L37,27 L43,32 L48,25 L53,32 L59,27 L61,37 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // شعار الأسد الفضي المجسّم
        BadgeLayer3D(
            pathData = "M34,40 L62,40 L66,48 L61,57 L62,64 L48,71 L34,64 L35,57 L30,48 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M39,45 L46,48 L40,51 Z M57,45 L50,48 L56,51 Z M45,55 L51,55 L48,60 Z",
            fillColor = 0xFF034694.toInt()
        ),
        BadgeLayer3D(
            pathData = "M48,43 L48,56 M42,61 L48,64 L54,61",
            strokeColor = 0xFF034694.toInt(),
            strokeWidth = 2.2f
        )
    )
)
