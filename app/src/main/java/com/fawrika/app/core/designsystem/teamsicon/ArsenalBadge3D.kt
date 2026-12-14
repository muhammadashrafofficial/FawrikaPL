package com.fawrika.app.core.designsystem.teamsicon

val ArsenalBadge3D = TeamBadge3D(
    id = "ars",
    teamShort = "ARS",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFFD4AF37.toInt(),
    baseColor = 0xFFEF0107.toInt(),
    backgroundLayers = listOf(
        // تظليل النصف الأيمن لعمق إضافي
        BadgeLayer3D(
            pathData = "M48,10 L82,14 L82,90 L48,90 Z",
            fillColor = 0x33000000
        ),
        BadgeLayer3D(
            pathData = "M14,10 L82,10 L82,22 L14,22 Z",
            fillColor = 0xFF063672.toInt()
        ),
        BadgeLayer3D(
            pathData = "M14,22 L82,22 L82,27 L14,27 Z",
            fillColor = 0xFFFFFFFF.toInt()
        )
    ),
    emblemLayers = listOf(
        // ماسورة المدفع الذهبي المجسّم
        BadgeLayer3D(
            pathData = "M24,42 L70,38 L72,41 L72,49 L70,51 L24,52 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M67,37 L74,37 L74,51 L67,51 Z",
            fillColor = 0xFFD4AF37.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M34,41 L37,41 L37,51.5 L34,51.5 Z M52,39.5 L55,39.5 L55,50.5 L52,50.5 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M20,47 A4,4 0 1,0 28,47 A4,4 0 1,0 20,47 Z",
            fillColor = 0xFFF5D061.toInt(),
            embossed = true,
            metallic = true
        ),
        // قاعدة المدفع
        BadgeLayer3D(
            pathData = "M27,52 L58,52 L54,60 L30,60 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        // عجلة المدفع
        BadgeLayer3D(
            pathData = "M44,58 m-11,0 a11,11 0 1,0 22,0 a11,11 0 1,0 -22,0",
            fillColor = 0xFFD4AF37.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M44,58 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0",
            fillColor = 0xFF9E0007.toInt()
        ),
        BadgeLayer3D(
            pathData = "M44,50 L44,66 M36,58 L52,58 M38.5,52.5 L49.5,63.5 M49.5,52.5 L38.5,63.5",
            strokeColor = 0xFFF5D061.toInt(),
            strokeWidth = 2f,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M44,58 m-2.6,0 a2.6,2.6 0 1,0 5.2,0 a2.6,2.6 0 1,0 -5.2,0",
            fillColor = 0xFFFFFFFF.toInt(),
            metallic = true
        )
    )
)
