package com.fawrika.app.core.designsystem.teamsicon

val CrystalPalaceBadge3D = TeamBadge3D(
    id = "cry",
    teamShort = "CRY",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFFFFFFF.toInt(),
    baseColor = 0xFF1B458F.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M27,10 L38,10 L38,90 L27,90 Z M58,10 L69,10 L69,90 L58,90 Z",
            fillColor = 0xFFC4122E.toInt()
        )
    ),
    emblemLayers = listOf(
        // النسر الذهبي المجنّح ثلاثي الأبعاد
        BadgeLayer3D(
            pathData = "M48,21 L52,25 L50,28 L55,34 L75,24 L71,34 L76,38 L66,42 L72,47 L56,47 L53,55 L48,52 L43,55 L40,47 L24,47 L30,42 L20,38 L25,34 L21,24 L41,34 L46,28 L44,25 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,25 L50,30 L53,40 L48,46 L43,40 L46,30 Z",
            fillColor = 0xFFFFFFFF.toInt()
        ),
        // الكرة أسفل النسر
        BadgeLayer3D(
            pathData = "M48,66 m-11,0 a11,11 0 1,0 22,0 a11,11 0 1,0 -22,0",
            fillColor = 0xFFFFFFFF.toInt(),
            strokeColor = 0xFF111111.toInt(),
            strokeWidth = 2f,
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,61 L52.5,64.2 L50.8,69.5 L45.2,69.5 L43.5,64.2 Z",
            fillColor = 0xFF111111.toInt()
        )
    )
)
