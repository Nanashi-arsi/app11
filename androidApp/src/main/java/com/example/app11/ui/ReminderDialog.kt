package com.example.app11.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.reminder.ReminderScheduler
import com.example.app11.reminder.ReminderSettings

/**
 * Окно настройки ежедневного напоминания: переключатель и время.
 * На Android 13+ при включении запрашивается разрешение на уведомления.
 */
@Composable
fun ReminderDialog(onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    val saved = remember { ReminderSettings.load(ctx) }
    var enabled by remember { mutableStateOf(saved.enabled) }
    var hour by remember { mutableIntStateOf(saved.hour) }
    var minute by remember { mutableIntStateOf(saved.minute) }
    // Сообщение, почему напоминание нельзя включить (нет разрешения / уведомления выключены)
    var warning by remember { mutableStateOf<String?>(null) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            enabled = false
            warning = lang.t(
                "[!] notifications are denied — the reminder cannot work without permission",
                "[!] уведомления запрещены — без разрешения напоминание работать не будет"
            )
        }
    }

    ConsoleDialog(
        title = lang.t("> DAILY_REMINDER", "> ЕЖЕДНЕВНОЕ_НАПОМИНАНИЕ"),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("[ CANCEL ]", "[ ОТМЕНА ]")) }
            TextButton(onClick = {
                if (enabled && !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                    // Не сохраняем enabled=true, если уведомления всё равно не покажутся
                    enabled = false
                    warning = lang.t(
                        "[!] notifications are disabled — the reminder was not enabled",
                        "[!] уведомления запрещены — напоминание не включено"
                    )
                    return@TextButton
                }
                val v = ReminderSettings.Value(enabled, hour, minute)
                ReminderSettings.save(ctx, v)
                ReminderScheduler.apply(ctx, v)
                onDismiss()
            }) { Text(lang.t("[ SAVE ]", "[ СОХРАНИТЬ ]")) }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    warning = null
                    when {
                        !on -> enabled = false
                        Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED -> {
                            // Включим, только если пользователь реально разрешит уведомления
                            enabled = true
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        !NotificationManagerCompat.from(ctx).areNotificationsEnabled() -> {
                            enabled = false
                            warning = lang.t(
                                "[!] notifications are disabled in system settings — enable them to use the reminder",
                                "[!] уведомления выключены в настройках системы — включи их, чтобы пользоваться напоминанием"
                            )
                        }
                        else -> enabled = true
                    }
                }
            )
            Text(
                if (enabled) lang.t("ON", "ВКЛ") else lang.t("OFF", "ВЫКЛ"),
                fontWeight = FontWeight.Bold
            )
        }
        warning?.let {
            Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("HOUR", "ЧАС"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { hour = (hour + 23) % 24 }) {
                    GlyphIcon(
                        Glyph.MINUS, sizeDp = 18.dp,
                        contentDescription = lang.t("hour back", "час назад")
                    )
                }
                Text("%02d".format(hour), fontSize = 20.sp)
                TextButton(onClick = { hour = (hour + 1) % 24 }) {
                    GlyphIcon(
                        Glyph.PLUS, sizeDp = 18.dp,
                        contentDescription = lang.t("hour forward", "час вперёд")
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()) {
            Text(lang.t("MINUTE", "МИНУТА"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { minute = (minute + 55) % 60 }) {
                    GlyphIcon(
                        Glyph.MINUS, sizeDp = 18.dp,
                        contentDescription = lang.t("minus 5 minutes", "минус 5 минут")
                    )
                }
                Text("%02d".format(minute), fontSize = 20.sp)
                TextButton(onClick = { minute = (minute + 5) % 60 }) {
                    GlyphIcon(
                        Glyph.PLUS, sizeDp = 18.dp,
                        contentDescription = lang.t("plus 5 minutes", "плюс 5 минут")
                    )
                }
            }
        }
        Text(
            lang.t(
                "> time is approximate: the system may shift it by a few minutes",
                "> время приблизительное: система может сдвинуть его на несколько минут"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
