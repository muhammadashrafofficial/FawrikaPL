package com.fawrika.app.core.designsystem.teamsicon

val LeedsBadge3D = TeamBadge3D(
    id = "lee",
    teamShort = "LEE",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFF1D428A.toInt(),
    baseColor = 0xFFFFFFFF.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,10 L82,10 L82,30 L14,30 Z",
            fillColor = 0xFFFFCD00.toInt()
        ),
        BadgeLayer3D(
            pathData = "M14,29 L82,29 L82,34 L14,34 Z",
            fillColor = 0xFF1D428A.toInt()
        )
    ),
    emblemLayers = listOf(
        // الميدالية الزرقاء + وردة يوركشاير المجسّمة
        BadgeLayer3D(
            pathData = "M48,57 m-20,0 a20,20 0 1,0 40,0 a20,20 0 1,0 -40,0",
            fillColor = 0xFF1D428A.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,41 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0 M62,51 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0 M56.5,67 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0 M39.5,67 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0 M34,51 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M48,56 m-7.5,0 a7.5,7.5 0 1,0 15,0 a7.5,7.5 0 1,0 -15,0",
            fillColor = 0xFFFFCD00.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,56 m-3,0 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0",
            fillColor = 0xFF1D428A.toInt()
        )
    )
)
