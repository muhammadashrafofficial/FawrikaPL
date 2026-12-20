package com.fawrika.app.core.designsystem.teamsicon

val WolvesBadge3D = TeamBadge3D(
    id = "wol",
    teamShort = "WOL",
    shape = Badge3DShape.HEXAGON,
    rimColor = 0xFF1F2229.toInt(),
    baseColor = 0xFFFDB913.toInt(),
    emblemLayers = listOf(
        // رأس الذئب الهندسي الأسود المجسّم
        BadgeLayer3D(
            pathData = "M32,26 L42,36 L54,36 L64,26 L70,45 L62,56 L55,70 L48,74 L41,70 L34,56 L26,45 Z",
            fillColor = 0xFF14161A.toInt(),
            embossed = true
        ),
        // عينا الذئب الذهبيتان المتوهجتان
        BadgeLayer3D(
            pathData = "M35,45 L44,49 L38,51 Z M61,45 L52,49 L58,51 Z",
            fillColor = 0xFFFDB913.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M45,60 L51,60 L48,66 Z",
            fillColor = 0xFFFDB913.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,36 L48,56",
            strokeColor = 0xFFFDB913.toInt(),
            strokeWidth = 2f,
            metallic = true
        )
    )
)
