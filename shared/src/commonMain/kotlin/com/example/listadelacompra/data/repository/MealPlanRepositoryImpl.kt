package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.MealPlanDao
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.data.mapper.toEntity
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.recipe.mealPlanBetween
import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/**
 * The weekly diet over [MealPlanDao]: joins the one-day entries with the recurring meals and
 * their skipped days.
 */
class MealPlanRepositoryImpl(
    private val dao: MealPlanDao
) : MealPlanRepository {

    override fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>> {
        val fromDay = from.toEpochDays()
        val toDay = to.toEpochDays()
        return combine(
            dao.getEntries(fromDay, toDay),
            dao.getRecurring(fromDay, toDay),
            dao.getSkips(fromDay, toDay)
        ) { entries, recurring, skips ->
            val skipsByMeal = skips.groupBy({ it.recurringId }, { LocalDate.fromEpochDays(it.date) })
            mealPlanBetween(
                entries = entries.map { it.toDomain() },
                recurring = recurring.map { it.toDomain(skipsByMeal[it.id].orEmpty().toSet()) },
                from = from,
                to = to
            )
        }
    }

    override suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean) {
        if (repeatWeekly) {
            dao.insertRecurringMeals(date.dayOfWeek.isoDayNumber, meal, recipeIds, date.toEpochDays())
        } else {
            dao.insertEntries(recipeIds.map { MealPlanEntry(date = date, meal = meal, recipeId = it).toEntity() })
        }
    }

    override suspend fun removeEntry(entry: MealPlanEntry) {
        val recurringId = entry.recurringId
        if (recurringId != null) {
            dao.insertSkip(RecurringMealSkipEntity(recurringId = recurringId, date = entry.date.toEpochDays()))
        } else {
            dao.deleteEntry(entry.id)
        }
    }

    override suspend fun getRecurringStart(recurringId: Long): LocalDate? =
        dao.getRecurringById(recurringId)?.let { LocalDate.fromEpochDays(it.startDate) }

    override suspend fun endRecurring(recurringId: Long, lastDate: LocalDate) =
        dao.setRecurringEnd(recurringId, lastDate.toEpochDays())

    override suspend fun deleteRecurring(recurringId: Long) =
        dao.deleteRecurring(recurringId)

    override suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int =
        dao.countEntriesFrom(recipeId, from.toEpochDays())

    override suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate) =
        dao.deleteEntriesFrom(recipeId, from.toEpochDays())

    override suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long> =
        dao.getRecurringIdsFrom(recipeId, from.toEpochDays())
}
