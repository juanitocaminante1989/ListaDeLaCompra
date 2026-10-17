package com.example.listadelacompra.domain.recipe

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** The Monday of the week [this] day is in; the diet is planned by weeks from Monday to Sunday. */
fun LocalDate.startOfWeek(): LocalDate = minus(DatePeriod(days = dayOfWeek.isoDayNumber - 1))

/** The seven days of the week starting on [this] Monday. */
fun LocalDate.weekDays(): List<LocalDate> = (0 until 7).map { plus(DatePeriod(days = it)) }

/** The last day (Sunday) of the week starting on [this] Monday. */
fun LocalDate.endOfWeek(): LocalDate = plus(DatePeriod(days = 6))

/** Today's date in [timeZone]. */
fun Clock.today(timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDate = todayIn(timeZone)
