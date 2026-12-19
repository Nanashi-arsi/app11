package com.example.app11.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.i18n.LocalLang

/**
 * Заглушка вместо экранов модуля 11, пока модуль выключен в ModuleRegistry.
 * Кнопка включает модуль обратно через [com.example.app11.viewmodel.GameViewModel.setModuleEnabled].
 */
@Composable
fun ModuleDisabledScreen(onEnable: () -> Unit) {
    val lang = LocalLang.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            lang.t("Module 11 is disabled", "Модуль 11 выключен"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            lang.t(
                "> enable the module to open its tabs again",
                "> включи модуль, чтобы снова открыть его вкладки"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onEnable,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text("[ ${lang.t("ENABLE", "ВКЛЮЧИТЬ")} ]", fontSize = 16.sp)
        }
    }
}
