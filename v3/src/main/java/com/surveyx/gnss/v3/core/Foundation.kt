package com.surveyx.gnss.v3.core

enum class Destination(val label: String) {
    HOME("Home"), MAP("Map"), SURVEY("Survey"), TOOLS("Tools"), PROJECTS("Projects")
}
enum class Appearance(val label: String) {
    SYSTEM("System"), DARK("Dark"), LIGHT("Light"), SUNLIGHT("Sunlight");
    companion object {
        fun fromStored(value: String?): Appearance = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
enum class FixState(val label: String) {
    NO_FIX("NO FIX"), PHONE("PHONE GNSS"), SINGLE("SINGLE"), DGNSS("DGNSS"), FLOAT("RTK FLOAT"), FIXED("RTK FIXED")
}
data class PositionStatus(
    val fix: FixState = FixState.NO_FIX,
    val easting: Double? = null,
    val northing: Double? = null,
    val elevation: Double? = null,
    val horizontalAccuracy: Double? = null,
    val satellites: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val verticalAccuracy: Double? = null,
    val crs: String? = null,
    val timestampMillis: Long? = null,
    val source: String = "Phone",
    val accuracyKind: String = "Android estimated horizontal accuracy",
    val hdop: Double? = null,
    val correctionAge: Double? = null
)
object BuildStage {
    const val label = "3.0 ALPHA 6"
    const val hardwareAvailable = false // External receiver engine is not implemented
}
