package com.example.listadelacompra.domain.label

/**
 * The health mark (oval) of a meat product, like `ES 10.01234/BU CE`: the [sector] (`10`), the
 * establishment's registration [number] and the [provinceCode] of its province (`BU`). [province]
 * is that province's name, null when the code isn't one the app knows. It says where the product
 * was made or packed, not where the animal was born or raised.
 */
data class HealthMark(
    val sector: String,
    val number: String,
    val provinceCode: String,
    val province: String?
) {
    /** The mark as printed, without the `ES` and `CE` around it. */
    val text: String get() = "$sector.$number/$provinceCode"

    /** True for sector `10`, meat and its derivatives. */
    val isMeat: Boolean get() = sector == MEAT_SECTOR

    companion object {
        const val MEAT_SECTOR = "10"
    }
}

/**
 * What [LabelParser] found in the text read from a label; each field is null when the text didn't
 * have it. The origin fields are the places the label names, as written.
 */
data class LabelInfo(
    val healthMark: HealthMark? = null,
    val lot: String? = null,
    val expiry: String? = null,
    val bornIn: String? = null,
    val raisedIn: String? = null,
    val slaughteredIn: String? = null,
    val origin: String? = null
) {
    /** True when nothing was found. */
    val isEmpty: Boolean
        get() = healthMark == null && lot == null && expiry == null &&
            bornIn == null && raisedIn == null && slaughteredIn == null && origin == null
}
