package com.example.listadelacompra.domain.repository

/**
 * Runs several repository calls as one change: either all of them are saved, or none if one
 * fails. Lets a use case apply its rules over several writes without depending on the database.
 */
interface TransactionRunner {
    suspend fun <R> run(block: suspend () -> R): R
}
