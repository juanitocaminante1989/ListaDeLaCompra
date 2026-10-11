package com.example.listadelacompra.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.example.listadelacompra.domain.repository.TransactionRunner

/**
 * Runs the block in a write transaction of [database]. The DAO calls made inside it use the same
 * connection, which Room keeps in the coroutine context, so they all take part in the transaction.
 */
class RoomTransactionRunner(
    private val database: AppDatabase
) : TransactionRunner {

    override suspend fun <R> run(block: suspend () -> R): R =
        database.useWriterConnection { connection ->
            connection.immediateTransaction { block() }
        }
}
