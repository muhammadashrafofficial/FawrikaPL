package com.fawrika.app.core.designsystem.teamsicon

val ManUnitedBadge3D = TeamBadge3D(
    id = "mun",
    teamShort = "MUN",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFFBE122.toInt(),
    baseColor = 0xFFDA291C.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,10 L82,10 L82,28 L14,28 Z",
            fillColor = 0xFFFBE122.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M14,27.5 L82,27.5 L82,30.5 L14,30.5 Z",
            fillColor = 0xFF111111.toInt()
        ),
        BadgeLayer3D(
            pathData = "M37,23 L59,23 L56,26.5 L40,26.5 Z M41,22 L45,15 L47,22 Z M49,22 L52,15 L55,22 Z",
            fillColor = 0xFFDA291C.toInt()
        )
    ),
    emblemLayers = listOf(
        // الرمح الثلاثي الذهبي المجسّم
        BadgeLayer3D(
            pathData = "M48,34 L53,44 L50.5,44 L50.5,77 L45.5,77 L45.5,44 L43,44 Z",
            fillColor = 0xFFFBE122.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M31,42 L31,52 C31,58 39,61 48,61 C57,61 65,58 65,52 L65,42",
            strokeColor = 0xFFFBE122.toInt(),
            strokeWidth = 4.5f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M31,36 L35.5,44 L26.5,44 Z M65,36 L69.5,44 L60.5,44 Z",
            fillColor = 0xFFFBE122.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M42,67 L54,67 L54,70 L42,70 Z",
            fillColor = 0xFF111111.toInt()
        )
    )
)
