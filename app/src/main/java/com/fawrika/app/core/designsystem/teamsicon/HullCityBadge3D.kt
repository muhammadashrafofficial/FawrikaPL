package com.fawrika.app.core.designsystem.teamsicon

val HullCityBadge3D = TeamBadge3D(
    id = "hul",
    teamShort = "HUL",
    shape = Badge3DShape.SHIELD,
    rimColor = 0xFF1F2229.toInt(),
    baseColor = 0xFFF59E0B.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,22 L30,26 L14,31 Z M82,22 L66,26 L82,31 Z M14,37 L27,40 L14,44 Z M82,37 L69,40 L82,44 Z",
            fillColor = 0xFF141414.toInt()
        )
    ),
    emblemLayers = listOf(
        // أذنا النمر ورأسه الأسود المجسّم
        BadgeLayer3D(
            pathData = "M29,28 C29,22 36,21 40,26 L36,34 Z M67,28 C67,22 60,21 56,26 L60,34 Z",
            fillColor = 0xFF14161A.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M31,32 L48,26 L65,32 L70,50 L62,67 L48,75 L34,67 L26,50 Z",
            fillColor = 0xFF14161A.toInt(),
            embossed = true
        ),
        // وجه النمر الكهرماني
        BadgeLayer3D(
            pathData = "M35,36 L48,31 L61,36 L65,49 L58,63 L48,69 L38,63 L31,49 Z",
            fillColor = 0xFFFBBF24.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,31 L51,42 L45,42 Z M32,46 L41,49 L34,53 Z M64,46 L55,49 L62,53 Z",
            fillColor = 0xFF14161A.toInt()
        ),
        BadgeLayer3D(
            pathData = "M37,43 L45,46 L39,47.5 Z M59,43 L51,46 L57,47.5 Z",
            fillColor = 0xFF14161A.toInt()
        ),
        BadgeLayer3D(
            pathData = "M40,56 C40,52 44,51 48,54 C52,51 56,52 56,56 C56,62 52,65 48,65 C44,65 40,62 40,56 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        BadgeLayer3D(
            pathData = "M44,53 L52,53 L48,58 Z",
            fillColor = 0xFF14161A.toInt()
        )
    )
)
