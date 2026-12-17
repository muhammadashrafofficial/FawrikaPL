package com.fawrika.app.core.designsystem.teamsicon

/**
 * سجل شعارات الأندية ثلاثية الأبعاد المستخدمة في وضع Safe Mode.
 */
object TeamBadge3DRegistry {

    val all: List<TeamBadge3D> = listOf(
        ArsenalBadge3D,
        AstonVillaBadge3D,
        BournemouthBadge3D,
        BrentfordBadge3D,
        BrightonBadge3D,
        BurnleyBadge3D,
        ChelseaBadge3D,
        CrystalPalaceBadge3D,
        EvertonBadge3D,
        FulhamBadge3D,
        IpswichBadge3D,
        LeedsBadge3D,
        LiverpoolBadge3D,
        ManCityBadge3D,
        ManUnitedBadge3D,
        NewcastleBadge3D,
        NottmForestBadge3D,
        SunderlandBadge3D,
        TottenhamBadge3D,
        WestHamBadge3D,
        WolvesBadge3D,
        CoventryBadge3D,
        HullCityBadge3D
    )

    fun resolve(teamCode: Int?, teamShort: String): TeamBadge3D? = when (teamShort.trim().uppercase()) {
        "ARS" -> ArsenalBadge3D
        "AVL" -> AstonVillaBadge3D
        "BOU" -> BournemouthBadge3D
        "BRE" -> BrentfordBadge3D
        "BHA" -> BrightonBadge3D
        "BUR" -> BurnleyBadge3D
        "CHE" -> ChelseaBadge3D
        "CRY" -> CrystalPalaceBadge3D
        "EVE" -> EvertonBadge3D
        "FUL" -> FulhamBadge3D
        "IPS" -> IpswichBadge3D
        "LEE" -> LeedsBadge3D
        "LIV" -> LiverpoolBadge3D
        "MCI" -> ManCityBadge3D
        "MUN" -> ManUnitedBadge3D
        "NEW" -> NewcastleBadge3D
        "NFO" -> NottmForestBadge3D
        "SUN" -> SunderlandBadge3D
        "TOT" -> TottenhamBadge3D
        "WHU" -> WestHamBadge3D
        "WOL" -> WolvesBadge3D
        "COV" -> CoventryBadge3D
        "HUL", "HULL" -> HullCityBadge3D
        else -> when (teamCode) {
            3 -> ArsenalBadge3D
            7 -> AstonVillaBadge3D
            91 -> BournemouthBadge3D
            94 -> BrentfordBadge3D
            36 -> BrightonBadge3D
            90 -> BurnleyBadge3D
            8 -> ChelseaBadge3D
            31 -> CrystalPalaceBadge3D
            11 -> EvertonBadge3D
            54 -> FulhamBadge3D
            40 -> IpswichBadge3D
            2 -> LeedsBadge3D
            14 -> LiverpoolBadge3D
            43 -> ManCityBadge3D
            1 -> ManUnitedBadge3D
            4 -> NewcastleBadge3D
            17 -> NottmForestBadge3D
            56, 111 -> SunderlandBadge3D
            6 -> TottenhamBadge3D
            21 -> WestHamBadge3D
            39 -> WolvesBadge3D
            96 -> CoventryBadge3D
            88 -> HullCityBadge3D
            else -> null
        }
    }
}
