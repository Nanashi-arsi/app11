package com.example.app11.shared.data

import com.example.app11.shared.db.App11Database
import com.example.app11.shared.domain.repository.GameTransaction

/** Транзакция SQLDelight: всё внутри блока выполняется атомарно («всё или ничего»). */
class SqlDelightGameTransaction(private val db: App11Database) : GameTransaction {
    override fun <T> run(block: () -> T): T = db.transactionWithResult { block() }
}
