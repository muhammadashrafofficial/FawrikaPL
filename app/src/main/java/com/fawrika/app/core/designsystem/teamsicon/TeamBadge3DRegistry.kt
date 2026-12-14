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

    fun resolve(teamCode: Int?, teamShort: String): TeamBadge3D? {
        when (teamShort.trim().uppercase()) {
            "ARS" -> return ArsenalBadge3D
            "AVL" -> return AstonVillaBadge3D
            "BOU" -> return BournemouthBadge3D
            "BRE" -> return BrentfordBadge3D
            "BHA" -> return BrightonBadge3D
            "BUR" -> return BurnleyBadge3D
            "CHE" -> return ChelseaBadge3D
            "CRY" -> return CrystalPalaceBadge3D
            "EVE" -> return EvertonBadge3D
            "FUL" -> return FulhamBadge3D
            "IPS" -> return IpswichBadge3D
            "LEE" -> return LeedsBadge3D
            "LIV" -> return LiverpoolBadge3D
            "MCI" -> return ManCityBadge3D
            "MUN" -> return ManUnitedBadge3D
            "NEW" -> return NewcastleBadge3D
            "NFO" -> return NottmForestBadge3D
            "SUN" -> return SunderlandBadge3D
            "TOT" -> return TottenhamBadge3D
            "WHU" -> return WestHamBadge3D
            "WOL" -> return WolvesBadge3D
            "COV" -> return CoventryBadge3D
            "HUL", "HULL" -> return HullCityBadge3D
        }
        return when (teamCode) {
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
