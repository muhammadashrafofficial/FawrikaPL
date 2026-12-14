package com.fawrika.app.core.designsystem.teamsicon

val AstonVillaBadge3D = TeamBadge3D(
    id = "avl",
    teamShort = "AVL",
    shape = Badge3DShape.SHIELD_FLAT_TOP,
    rimColor = 0xFF95BFE5.toInt(),
    baseColor = 0xFF670E36.toInt(),
    backgroundLayers = listOf(
        BadgeLayer3D(
            pathData = "M14,14 L82,14 L82,27 L14,27 Z",
            fillColor = 0xFF95BFE5.toInt()
        ),
        BadgeLayer3D(
            pathData = "M14,26.5 L82,26.5 L82,29.5 L14,29.5 Z",
            fillColor = 0xFFFEE505.toInt(),
            metallic = true
        )
    ),
    emblemLayers = listOf(
        // النجمة الأوروبية في الأعلى
        BadgeLayer3D(
            pathData = "M48,17.2 L49.6,20.5 L53.2,21 L50.5,23.4 L51.2,26.7 L48,25 L44.8,26.7 L45.5,23.4 L42.8,21 L46.4,20.5 Z",
            fillColor = 0xFFFFFFFF.toInt(),
            embossed = true
        ),
        // رأس الأسد الذهبي المجسّم
        BadgeLayer3D(
            pathData = "M48,32 L54,36 L63,34 L63,42 L70,47 L65,54 L67,62 L59,66 L56,74 L48,78 L40,74 L37,66 L29,62 L31,54 L26,47 L33,42 L33,34 L42,36 Z",
            fillColor = 0xFFFEE505.toInt(),
            embossed = true,
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M48,39 L58,44 L59,56 L53,65 L48,68 L43,65 L37,56 L38,44 Z",
            fillColor = 0xFF5A0A2E.toInt()
        ),
        BadgeLayer3D(
            pathData = "M40,46 L46,49 L41,51 Z M56,46 L50,49 L55,51 Z M46,43 L50,43 L50,55 L53,58 L48,62 L43,58 L46,55 Z",
            fillColor = 0xFFFEE505.toInt(),
            metallic = true
        ),
        BadgeLayer3D(
            pathData = "M45.5,56.5 L50.5,56.5 L48,59.5 Z",
            fillColor = 0xFF5A0A2E.toInt()
        )
    )
)
