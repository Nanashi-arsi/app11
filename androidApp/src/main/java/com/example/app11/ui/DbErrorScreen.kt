package com.example.app11.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang

/**
 * Экран вместо вылета, если базу данных не удалось открыть
 * (например, потерялся ключ шифрования). Единственный выход — сбросить данные.
 */
@Composable
fun DbErrorScreen(onReset: () -> Unit) {
    val lang = LocalLang.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            lang.t("Fatal error", "Критическая ошибка"),
            color = ErrorRed, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(12.dp))
        Text(
            lang.t(
                "Cannot open the database.\nThe encryption key may be lost.\n" +
                        "You can reset all data and start again.",
                "Не удаётся открыть базу данных.\nВозможно, потерян ключ шифрования.\n" +
                        "Можно сбросить все данные и начать заново."
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(24.dp))
        AppButton(
            onClick = onReset,
            color = ErrorRed,
            modifier = Modifier.fillMaxWidth()
        ) { Text(lang.t("Reset all data", "Сбросить все данные")) }
    }
}
