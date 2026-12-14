package com.example.listadelacompra.di

import androidx.datastore.core.DataStore
import androidx.room.RoomDatabase
import com.example.listadelacompra.data.ai.DeviceMemory
import com.example.listadelacompra.data.ai.ModelDirectory
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.data.local.AppLocaleStore
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import io.ktor.client.engine.HttpClientEngine
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

class KoinGraphTest {

    /** Fails if some constructor asks for something no module provides. */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `every definition finds what it needs`() {
        module { includes(appModules - platformModule) }.verify(
            extraTypes = listOf(
                // Given by each platform's platformModule.
                RoomDatabase.Builder::class,
                DataStore::class,
                AppLocaleStore::class,
                ReminderScheduler::class,
                BuildMode::class,
                ModelDirectory::class,
                DeviceMemory::class,
                // Navigation arguments, passed with parametersOf.
                Long::class,
                LocalDate::class,
                // The recipe the assistant read, passed to the editor with parametersOf.
                RecipeDraft::class,
                // How LoadInitialDataUseCase reads the bundled file.
                Function1::class,
                // HttpClient picks the engine of each platform by itself.
                HttpClientEngine::class
            )
        )
    }
}
