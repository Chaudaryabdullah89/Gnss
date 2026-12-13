package com.surveyx.gnss3.model

/** How good the current position is, from the receiver's GGA quality (or the phone). */
enum class FixQuality(val label: String, val grade: Grade) {
    NONE("No position", Grade.BAD),
    PHONE("Phone GPS", Grade.FAIR),
    SINGLE("Single", Grade.FAIR),
    DGNSS("DGNSS", Grade.FAIR),
    RTK_FLOAT("RTK float", Grade.FAIR),
    RTK_FIX("RTK fix", Grade.GOOD);

    enum class Grade { GOOD, FAIR, BAD }

    companion object {
        /** NMEA GGA quality indicator to a fix quality */
        fun fromGga(q: Int?): FixQuality = when (q) {
            1 -> SINGLE; 2 -> DGNSS; 4 -> RTK_FIX; 5 -> RTK_FLOAT; else -> NONE
        }
    }
}

/** The position status shown in the status chip, and what it means in plain words. */
data class PositionStatus(
    val quality: FixQuality = FixQuality.NONE,
    /** horizontal accuracy (m), when the source reports it */
    val accuracyM: Double? = null,
    val satellites: Int? = null,
    /** age of the RTK corrections (s) */
    val correctionAgeS: Double? = null,
) {
    /** "RTK fix · 1.2 cm", "Phone GPS · 4 m", "No position" */
    fun chipText(): String {
        val a = accuracyM ?: return quality.label
        return "${quality.label} · ${formatAccuracy(a)}"
    }

    /** One or two sentences: what this means for the work, and what to do. */
    fun explanation(): String = when (quality) {
        FixQuality.NONE -> "No position yet. Start the phone GPS or connect a receiver, and stand where the sky is open."
        FixQuality.PHONE -> "The phone's own GPS, good to a few metres: fine for finding a site, not for setting out or levels. Connect an RTK receiver for centimetres."
        FixQuality.SINGLE -> "The receiver works alone, good to about a metre. Start NTRIP corrections to reach RTK fix."
        FixQuality.DGNSS -> "Corrected, good to under a metre. Not yet RTK: check the corrections are coming in."
        FixQuality.RTK_FLOAT -> "Corrections are working but not settled, good to decimetres. Wait for RTK fix before setting out; keep the pole still and the sky open."
        FixQuality.RTK_FIX -> "Centimetre position. Ready for survey and setting out." +
            (correctionAgeS?.takeIf { it > 5 }?.let { " Corrections are ${it.toInt()} s old: check the internet connection." } ?: "")
    }

    companion object {
        fun formatAccuracy(m: Double): String = when {
            m < 1 -> "%.1f cm".format(m * 100)
            m < 10 -> "%.1f m".format(m)
            else -> "%.0f m".format(m)
        }
    }
}
