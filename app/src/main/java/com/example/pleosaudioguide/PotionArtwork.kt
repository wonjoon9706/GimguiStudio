package com.example.pleosaudioguide

/** Explicit references keep every collectible in optimized Release APKs. Names remain stable in Room. */
object PotionArtwork {
    private val resources = linkedMapOf(
        "potion_01" to R.drawable.potion_01,
        "potion_02" to R.drawable.potion_02,
        "potion_03" to R.drawable.potion_03,
        "potion_04" to R.drawable.potion_04,
        "potion_05" to R.drawable.potion_05,
        "potion_06" to R.drawable.potion_06,
        "potion_07" to R.drawable.potion_07,
        "potion_08" to R.drawable.potion_08,
        "potion_09" to R.drawable.potion_09,
        "potion_10" to R.drawable.potion_10,
        "potion_11" to R.drawable.potion_11,
        "potion_12" to R.drawable.potion_12,
        "potion_13" to R.drawable.potion_13,
        "potion_14" to R.drawable.potion_14,
        "potion_15" to R.drawable.potion_15,
        "potion_16" to R.drawable.potion_16,
        "potion_17" to R.drawable.potion_17,
        "potion_18" to R.drawable.potion_18,
        "potion_19" to R.drawable.potion_19
    )
    val names: List<String> = resources.keys.toList()
    fun resource(name: String): Int = resources[name] ?: R.drawable.pot_placeholder
}
