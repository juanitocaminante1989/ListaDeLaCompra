package com.example.listadelacompra.domain.label

/**
 * Finds the health mark, lot, expiry date and origin in the text read (by OCR) from a product's
 * label. Reading is forgiving, as OCR confuses letters and drops spaces, but it never invents:
 * what isn't found stays null, and the user can correct the text and parse it again.
 */
object LabelParser {
    // Sector, number and province: `10.01234/BU`. The `ES` and `CE` around it are often misread.
    private val healthMarkRegex = Regex("""(\d{2})\s*[.,]\s*(\d{3,6})\s*/\s*([A-Za-z]{1,3})""")
    private val lotRegex = Regex("""(?i)\b(?:lote|lot)\b\s*[:.]?\s*([A-Z0-9][A-Z0-9\-/]{2,})""")
    private val expiryRegex = Regex(
        """(?i)(?:caducidad|caduca(?:\s+el)?|cad\.?|consumir\s+(?:preferentemente\s+)?antes\s+del?)\s*[:.]?\s*(\d{1,2}\s*[./\-]\s*\d{1,2}\s*[./\-]\s*\d{2,4})"""
    )
    private val bornRegex = verbRegex("nacido")
    private val raisedRegex = verbRegex("criado")
    private val slaughteredRegex = verbRegex("sacrificado")
    private val originRegex = Regex(
        """(?i)\borigen\s*[:.]?\s*([A-Za-zÁÉÍÓÚÜÑáéíóúüñ][A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]*?)(?=\s*(?:[,.;/\n]|nacido|criado|sacrificado|lote|caducidad|$))"""
    )

    private fun verbRegex(verb: String) = Regex(
        """(?i)\b$verb\s*(?:en)?\s*[:.]?\s*([A-Za-zÁÉÍÓÚÜÑáéíóúüñ][A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]*?)(?=\s*(?:[,.;/\n]|nacido|criado|sacrificado|origen|lote|caducidad|$))"""
    )

    fun parse(text: String): LabelInfo = LabelInfo(
        healthMark = healthMark(text),
        lot = lotRegex.find(text)?.groupValues?.get(1)?.trim(),
        expiry = expiryRegex.find(text)?.groupValues?.get(1)?.replace(Regex("""\s+"""), ""),
        bornIn = place(bornRegex, text),
        raisedIn = place(raisedRegex, text),
        slaughteredIn = place(slaughteredRegex, text),
        origin = place(originRegex, text)
    )

    private fun place(regex: Regex, text: String): String? =
        regex.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    private fun healthMark(text: String): HealthMark? {
        for (match in healthMarkRegex.findAll(text)) {
            val (sector, number, letters) = match.destructured
            val code = provinceCode(letters.uppercase()) ?: continue
            return HealthMark(sector, number, code, Provinces[code])
        }
        return null
    }

    /**
     * The province code in [letters], which may carry the `CE` that follows the mark glued on
     * (`BUCE`) or a letter more than the code has.
     */
    private fun provinceCode(letters: String): String? = when {
        letters in Provinces -> letters
        letters.length > 1 && letters.take(2) in Provinces -> letters.take(2)
        letters.take(1) in Provinces -> letters.take(1)
        else -> null
    }

    /** Provinces by the code the mark uses after the slash (the license-plate letters). */
    val Provinces: Map<String, String> = mapOf(
        "VI" to "Álava", "AB" to "Albacete", "A" to "Alicante", "AL" to "Almería", "O" to "Asturias",
        "AV" to "Ávila", "BA" to "Badajoz", "PM" to "Baleares", "B" to "Barcelona", "BI" to "Bizkaia",
        "BU" to "Burgos", "CC" to "Cáceres", "CA" to "Cádiz", "S" to "Cantabria", "CS" to "Castellón",
        "CR" to "Ciudad Real", "CO" to "Córdoba", "C" to "A Coruña", "CU" to "Cuenca", "SS" to "Gipuzkoa",
        "GI" to "Girona", "GR" to "Granada", "GU" to "Guadalajara", "H" to "Huelva", "HU" to "Huesca",
        "J" to "Jaén", "LO" to "La Rioja", "GC" to "Las Palmas", "LE" to "León", "L" to "Lleida",
        "LU" to "Lugo", "M" to "Madrid", "MA" to "Málaga", "MU" to "Murcia", "NA" to "Navarra",
        "OR" to "Ourense", "P" to "Palencia", "PO" to "Pontevedra", "SA" to "Salamanca",
        "TF" to "Santa Cruz de Tenerife", "SG" to "Segovia", "SE" to "Sevilla", "SO" to "Soria",
        "T" to "Tarragona", "TE" to "Teruel", "TO" to "Toledo", "V" to "Valencia", "VA" to "Valladolid",
        "ZA" to "Zamora", "Z" to "Zaragoza", "CE" to "Ceuta", "ML" to "Melilla"
    )
}
