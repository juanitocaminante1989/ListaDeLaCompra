package com.example.listadelacompra.domain.repository

/** Whether the bundled starter data was already dealt with on this install. */
interface InitialDataRepository {
    /** True once the initial data was loaded, or skipped because the user already had data. */
    suspend fun isInitialDataLoaded(): Boolean
    suspend fun setInitialDataLoaded()
}
