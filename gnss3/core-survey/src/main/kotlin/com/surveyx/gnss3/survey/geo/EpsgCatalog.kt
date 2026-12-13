package com.surveyx.gnss3.survey.geo

/** One entry of the EPSG list: its number, name and whether it is a grid (projected) system. */
data class EpsgEntry(val code: Int, val name: String, val projected: Boolean, val utmZone: Int? = null)

/**
 * The EPSG list that comes with proj4j, searchable by number or by words in the name
 * ("kalianpur 43", "pakistan", "32643"). Loaded once, on first use.
 */
object EpsgCatalog {
    val entries: List<EpsgEntry> by lazy { load() }
    val grids: List<EpsgEntry> by lazy { entries.filter { it.projected } }

    private fun load(): List<EpsgEntry> {
        val stream = EpsgCatalog::class.java.classLoader.getResourceAsStream("proj4/nad/epsg") ?: return emptyList()
        val out = ArrayList<EpsgEntry>(6000)
        var name: String? = null
        val zone = Regex("""\+zone=(\d+)""")
        stream.bufferedReader().useLines { lines ->
            for (line in lines) {
                if (line.startsWith("# ")) { name = line.substring(2).trim(); continue }
                if (!line.startsWith("<")) continue
                val end = line.indexOf('>')
                val code = line.substring(1, end).toIntOrNull() ?: continue
                val def = line.substring(end + 1)
                val projected = !def.contains("+proj=longlat") && !def.contains("+proj=geocent")
                out += EpsgEntry(code, name ?: "EPSG:$code", projected, zone.find(def)?.groupValues?.get(1)?.toInt())
                name = null
            }
        }
        return out
    }

    fun byCode(code: Int): EpsgEntry? = entries.firstOrNull { it.code == code }

    /** Grid systems matching every word of [query] (or its number), best first; at most [limit]. */
    fun search(query: String, limit: Int = 50): List<EpsgEntry> {
        val q = query.trim().lowercase().removePrefix("epsg:").trim()
        if (q.isEmpty()) return emptyList()
        q.toIntOrNull()?.let { n -> return grids.filter { it.code.toString().startsWith(q) }.sortedBy { if (it.code == n) 0 else 1 }.take(limit) }
        val words = q.split(Regex("""[\s/,]+""")).filter { it.isNotBlank() }
        return grids.asSequence()
            .map { it to it.name.lowercase() }
            .filter { (_, name) -> words.all { w -> name.contains(w) } }
            .sortedWith(compareBy({ !it.second.startsWith(words.first()) }, { it.second.length }))
            .map { it.first }.take(limit).toList()
    }
}
