package com.fawrika.app.core.designsystem.teamsicon

val BurnleyBadge3D = TeamBadge3D(
    id = "bur",
    teamShort = "BUR",
    shape = Badge3DShape.SHIELD_FLAT_TOP,
    rimColor = 0xFFF5D061.toInt(),
    baseColor = 0xFF6C1D45.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,38 L48,58 L82,38 L82,49 L48,69 L14,49 Z",
            fillColor = 0xFF99D6EA.toInt()
        )
    ),
    emblemLayers = listOf(
        // التاج الذهبي المجسّم
        BadgeLayer3D(
            pathData = "M31,34 L34,21 L42,27 L48,19 L54,27 L62,21 L65,34 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M34,21 m-2,0 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0 M48,19 m-2.2,0 a2.2,2.2 0 1,0 4.4,0 a2.2,2.2 0 1,0 -4.4,0 M62,21 m-2,0 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0",
            fillColor = 0xFFFFFFFF.toInt(),
            metallic = true
        ),
        // النجمة الذهبية السفلية
        BadgeLayer3D(
            pathData = "M48,65 L50.8,71.5 L57.5,72 L52.3,76.3 L54,83 L48,79.2 L42,83 L43.7,76.3 L38.5,72 L45.2,71.5 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        )
    )
)
