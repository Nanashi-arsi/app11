package com.example.app11.shared.db

import app.cash.sqldelight.db.SqlDriver

/**
 * Единая точка создания [App11Database] по платформенному драйверу.
 *
 * Колонки-флаги (`errorPending`, `avatarChosen`, `isDone`, `isCompleted`) объявлены в `.sq`
 * как `INTEGER AS kotlin.Boolean`: SQLDelight сам читает/пишет их как 0/1, адаптеры не нужны.
 */
fun createApp11Database(driver: SqlDriver): App11Database = App11Database(driver)
