package com.example.app11.shared.domain.repository

/**
 * Граница транзакции БД («всё или ничего»).
 * Реализация на SQLDelight: `db.transactionWithResult { block() }`.
 */
interface GameTransaction {
    fun <T> run(block: () -> T): T
}
