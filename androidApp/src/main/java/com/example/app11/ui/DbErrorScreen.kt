package com.example.app11.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.LocalAppColors

/**
 * Экран вместо вылета, если базу данных не удалось открыть.
 * Сначала предлагает безопасную повторную попытку без удаления данных и показывает
 * точную причину ошибки; полный сброс вынесен во второстепенное действие.
 */
@Composable
fun DbErrorScreen(
    errorDetail: String? = null,
    onRetry: (() -> Unit)? = null,
    onReset: () -> Unit
) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            lang.t("Could not open database", "Не удаётся открыть базу данных"),
            color = ErrorRed,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            lang.t(
                "Your data has not been deleted. Try opening the database again first.",
                "Данные не удалены. Сначала попробуйте открыть базу повторно."
            ),
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (!errorDetail.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = errorDetail,
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
        if (onRetry != null) {
            AppButton(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(lang.t("Try again", "Повторить"))
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onReset) {
                Text(
                    lang.t("Reset all data", "Сбросить все данные"),
                    color = ErrorRed
                )
            }
        } else {
            AppButton(
                onClick = onReset,
                color = ErrorRed,
                modifier = Modifier.fillMaxWidth()
            ) { Text(lang.t("Reset all data", "Сбросить все данные")) }
        }
    }
}
