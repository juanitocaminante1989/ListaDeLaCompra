package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.domain.model.MealType
import kotlinx.coroutines.flow.Flow

/**
 * The weekly diet: recipes planned for one day (the `meal_plan` table) and recipes repeated every
 * week (`meal_plan_recurring`, with the days they were skipped in `meal_plan_recurring_skips`).
 */
@Dao
abstract class MealPlanDao {

    /** Entries from day [from] to day [to], both included, as days since 1970-01-01. */
    @Query("SELECT * FROM meal_plan WHERE date BETWEEN :from AND :to ORDER BY date ASC, id ASC")
    abstract fun getEntries(from: Long, to: Long): Flow<List<MealPlanEntryEntity>>

    /** A recipe already planned for that meal of that day is left as it is. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntries(entries: List<MealPlanEntryEntity>)

    @Query("DELETE FROM meal_plan WHERE id = :id")
    abstract suspend fun deleteEntry(id: Long)

    @Query("SELECT COUNT(*) FROM meal_plan WHERE recipeId = :recipeId AND date >= :from")
    abstract suspend fun countEntriesFrom(recipeId: Long, from: Long): Int

    @Query("DELETE FROM meal_plan WHERE recipeId = :recipeId AND date >= :from")
    abstract suspend fun deleteEntriesFrom(recipeId: Long, from: Long)

    @Query("SELECT id FROM meal_plan_recurring WHERE recipeId = :recipeId AND (endDate IS NULL OR endDate >= :from)")
    abstract suspend fun getRecurringIdsFrom(recipeId: Long, from: Long): List<Long>

    /** Recurring meals active at some point between [from] and [to]. */
    @Query(
        "SELECT * FROM meal_plan_recurring WHERE startDate <= :to AND (endDate IS NULL OR endDate >= :from) ORDER BY id ASC"
    )
    abstract fun getRecurring(from: Long, to: Long): Flow<List<RecurringMealEntity>>

    @Query("SELECT * FROM meal_plan_recurring_skips WHERE date BETWEEN :from AND :to")
    abstract fun getSkips(from: Long, to: Long): Flow<List<RecurringMealSkipEntity>>

    @Query("SELECT * FROM meal_plan_recurring WHERE id = :id")
    abstract suspend fun getRecurringById(id: Long): RecurringMealEntity?

    @Query(
        "SELECT EXISTS (SELECT 1 FROM meal_plan_recurring WHERE dayOfWeek = :dayOfWeek AND meal = :meal " +
            "AND recipeId = :recipeId AND endDate IS NULL)"
    )
    abstract suspend fun hasOpenRecurring(dayOfWeek: Int, meal: MealType, recipeId: Long): Boolean

    @Insert
    abstract suspend fun insertRecurring(recurring: RecurringMealEntity): Long

    @Query("UPDATE meal_plan_recurring SET endDate = :endDate WHERE id = :id")
    abstract suspend fun setRecurringEnd(id: Long, endDate: Long)

    @Query("DELETE FROM meal_plan_recurring WHERE id = :id")
    abstract suspend fun deleteRecurring(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSkip(skip: RecurringMealSkipEntity)

    /** Repeats each of [recipeIds] every week; those already repeating on that day and meal are left as they are. */
    @Transaction
    open suspend fun insertRecurringMeals(dayOfWeek: Int, meal: MealType, recipeIds: Collection<Long>, startDate: Long) {
        recipeIds.forEach { recipeId ->
            if (!hasOpenRecurring(dayOfWeek, meal, recipeId)) {
                insertRecurring(RecurringMealEntity(dayOfWeek = dayOfWeek, meal = meal, recipeId = recipeId, startDate = startDate))
            }
        }
    }
}
