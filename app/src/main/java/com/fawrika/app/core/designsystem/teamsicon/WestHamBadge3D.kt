package com.fawrika.app.core.designsystem.teamsicon

val WestHamBadge3D = TeamBadge3D(
    id = "whu",
    teamShort = "WHU",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFF1BB1E7.toInt(),
    baseColor = 0xFF7A263A.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M48,10 L82,14 L82,90 L48,90 Z",
            fillColor = 0x29000000
        ),
        BadgeLayer3D(
            pathData = "M14,22 L82,22 L82,26 L14,26 Z",
            fillColor = 0xFF1BB1E7.toInt()
        )
    ),
    emblemLayers = listOf(
        // المطرقتان المتقاطعتان الذهبيتان
        BadgeLayer3D(
            pathData = "M31,70 L65,36",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 5.5f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M65,70 L31,36",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 5.5f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M22,38 L37,23 L45,31 L30,46 Z",
            fillColor = 0xFFF5D061.toInt(),
            strokeColor = 0xFF4A1220.toInt(),
            strokeWidth = 1.5f,
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M59,23 L74,38 L66,46 L51,31 Z",
            fillColor = 0xFFF5D061.toInt(),
            strokeColor = 0xFF4A1220.toInt(),
            strokeWidth = 1.5f,
            embossed = true,
            metallic = true
        ),
        // البرشام السماوي الأوسط
        BadgeLayer3D(
            pathData = "M48,53 m-4,0 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0",
            fillColor = 0xFF1BB1E7.toInt(),
            strokeColor = 0xFFFFFFFF.toInt(),
            strokeWidth = 1.5f,
            embossed = true
        )
    )
)
