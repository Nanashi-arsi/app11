package com.example.app11.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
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
            lang.t("[FATAL ERROR]", "[КРИТИЧЕСКАЯ ОШИБКА]"),
            color = ErrorRed, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(12.dp))
        Text(
            lang.t(
                "DATABASE CANNOT BE OPENED.\nThe encryption key may be lost.\n" +
                        "You can reset all data and start again.",
                "НЕ УДАЁТСЯ ОТКРЫТЬ БАЗУ ДАННЫХ.\nВозможно, потерян ключ шифрования.\n" +
                        "Можно сбросить все данные и начать заново."
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onReset,
            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(lang.t("[ RESET ALL DATA ]", "[ СБРОСИТЬ ВСЕ ДАННЫЕ ]")) }
    }
}
