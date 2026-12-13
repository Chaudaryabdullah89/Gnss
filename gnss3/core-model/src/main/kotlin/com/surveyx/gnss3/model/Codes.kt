package com.surveyx.gnss3.model

/** A field code: a line code joins its points into a line, a point code stays a point. Colour is an AutoCAD colour index. */
data class FieldCode(val code: String, val name: String, val isLine: Boolean, val aci: Int)

/** The road codes every new project starts with (the same as 2.x). */
val DEFAULT_CODES = listOf(
    FieldCode("CL", "Road centreline", true, 1),
    FieldCode("EP-L", "Edge of pavement, left", true, 2),
    FieldCode("EP-R", "Edge of pavement, right", true, 2),
    FieldCode("SH-L", "Shoulder edge, left", true, 3),
    FieldCode("SH-R", "Shoulder edge, right", true, 3),
    FieldCode("DR", "Drain / ditch", true, 5),
    FieldCode("FN", "Fence", true, 6),
    FieldCode("BLD", "Building", true, 8),
    FieldCode("TBM", "Benchmark / control", false, 1),
    FieldCode("GS", "Ground shot", false, 7),
    FieldCode("POLE", "Pole / post", false, 4),
    FieldCode("TREE", "Tree", false, 3),
)

/** AutoCAD colour index to an RGB colour for the screen */
fun aciToRgb(aci: Int): Long = when (aci) {
    1 -> 0xFFE5484D; 2 -> 0xFFD4A300; 3 -> 0xFF2F9E44; 4 -> 0xFF0EA5B7
    5 -> 0xFF2563EB; 6 -> 0xFFC026D3; 8 -> 0xFF8B8B8B; 30 -> 0xFFEA7A1A
    else -> 0xFF475569
}

/** A code typed by hand: upper case, letters, digits, - and _ only, at most 16 */
fun normaliseCode(s: String): String? = s.trim().uppercase().takeIf { Regex("^[A-Z0-9_$-]{1,16}$").matches(it) }
