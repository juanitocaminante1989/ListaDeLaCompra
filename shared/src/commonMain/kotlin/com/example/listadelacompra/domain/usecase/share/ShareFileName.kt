package com.example.listadelacompra.domain.usecase.share

/** Extension of the files shared in the app's own format; each platform opens them with the app. */
const val SHARE_FILE_EXTENSION = "listacompra"

/**
 * The name of the file [name] is shared in, without the characters file systems don't allow, so
 * the receiver sees what it is before opening it.
 */
fun shareFileName(name: String): String {
    val safe = name.map { if (it in "/\\:*?\"<>|" || it.isISOControl()) '_' else it }.joinToString("").trim()
    return "${safe.ifEmpty { "compra" }.take(60)}.$SHARE_FILE_EXTENSION"
}
