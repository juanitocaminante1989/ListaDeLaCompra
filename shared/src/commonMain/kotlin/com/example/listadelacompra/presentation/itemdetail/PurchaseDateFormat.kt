package com.example.listadelacompra.presentation.itemdetail

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val PurchaseDateTimeFormat = LocalDateTime.Format {
    day()
    char('/')
    monthNumber()
    char('/')
    year()
    chars(" · ")
    hour()
    char(':')
    minute()
}

/** "dd/MM/yyyy · HH:mm" in the device time zone, for an epoch-millis timestamp. */
fun formatPurchaseDate(epochMillis: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).format(PurchaseDateTimeFormat)
