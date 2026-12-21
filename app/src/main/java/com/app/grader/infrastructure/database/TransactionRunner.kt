package com.app.grader.infrastructure.database

import androidx.room.withTransaction

interface TransactionRunner {
    suspend fun <R> runInTransaction(block: suspend () -> R): R
}

class RoomTransactionRunner(
    private val database: AppDatabase,
) : TransactionRunner {
    override suspend fun <R> runInTransaction(block: suspend () -> R): R {
        return database.withTransaction(block)
    }
}

object DirectTransactionRunner : TransactionRunner {
    override suspend fun <R> runInTransaction(block: suspend () -> R): R = block()
}
