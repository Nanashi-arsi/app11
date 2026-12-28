package com.example.app11.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.obsidian.ObsidianVault
import com.example.app11.shared.storage.AndroidFileStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Состояние блока «Obsidian» в настройках. */
data class ObsidianUiState(
    val folderLabel: String? = null,     // имя выбранной папки (null — папка ещё не выбрана)
    val importing: Boolean = false,
    val importedCount: Int? = null,      // сколько заметок прочитано в последнем импорте
    val titles: List<String> = emptyList(),
    val error: String? = null
)

/**
 * Импорт Obsidian-заметок через SAF.
 *
 * Папка выбирается в UI (ActivityResultContracts.OpenDocumentTree), сюда приходит уже
 * готовый tree-URI. Разрешение сохраняется (takePersistableUriPermission) и URI кладётся
 * в SharedPreferences, поэтому импорт работает и после перезапуска приложения.
 * Чтение файлов — на Dispatchers.IO; в UI ничего не блокируется.
 */
class ObsidianImportViewModel(context: Context) : ViewModel() {

    private val app: Context = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(ObsidianUiState(folderLabel = savedUri()?.let(::labelOf)))
    val state: StateFlow<ObsidianUiState> = _state.asStateFlow()

    /** Пользователь выбрал папку в системном пикере. */
    fun onFolderPicked(uri: Uri, lang: Lang = Lang.EN) {
        persistPermission(uri)
        prefs.edit().putString(KEY_TREE_URI, uri.toString()).apply()
        _state.update { it.copy(folderLabel = labelOf(uri), importedCount = null, titles = emptyList(), error = null) }
        import(uri, lang)
    }

    /** Кнопка «импортировать» для уже выбранной папки. */
    fun importSaved(lang: Lang = Lang.EN) {
        val uri = savedUri()
        if (uri == null) {
            _state.update {
                it.copy(
                    error = lang.t(
                        "Choose an Obsidian folder first",
                        "Сначала выбери папку Obsidian"
                    )
                )
            }
            return
        }
        persistPermission(uri)   // на случай, если система отозвала доступ
        import(uri, lang)
    }

    private fun import(uri: Uri, lang: Lang) {
        if (_state.value.importing) return
        _state.update { it.copy(importing = true, error = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val storage = AndroidFileStorage(app, uri)
                    if (!storage.isAvailable()) {
                        throw IOException(
                            lang.t(
                                "No access to the selected folder",
                                "Нет доступа к выбранной папке"
                            )
                        )
                    }
                    Result.success(ObsidianVault(storage).importNotes())
                } catch (e: Exception) {
                    Result.failure<Nothing>(e)
                }
            }
            result.fold(
                onSuccess = { notes ->
                    _state.update {
                        it.copy(
                            importing = false,
                            importedCount = notes.size,
                            titles = notes.map { n -> n.note.title.ifBlank { n.entry.name } }.take(5),
                            error = null
                        )
                    }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(importing = false, error = e.message ?: e.javaClass.simpleName)
                    }
                }
            )
        }
    }

    private fun savedUri(): Uri? =
        prefs.getString(KEY_TREE_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() }

    private fun persistPermission(uri: Uri) {
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            // Разрешение могло быть уже сохранено или пикер выдал только временный доступ;
            // импорт всё равно попробуем — ошибка доступа проявится в isAvailable().
        }
    }

    private fun labelOf(uri: Uri): String = try {
        DocumentsContract.getTreeDocumentId(uri).substringAfter(':').ifBlank { uri.toString() }
    } catch (e: Exception) {
        uri.toString()
    }

    companion object {
        private const val PREFS = "app11_obsidian"
        private const val KEY_TREE_URI = "tree_uri"
    }
}
