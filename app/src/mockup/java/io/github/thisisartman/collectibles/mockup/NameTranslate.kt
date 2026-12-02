package io.github.thisisartman.collectibles.mockup

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
}

/**
 * A translated name to suggest when OpenStreetMap has none (owner, 2026-12-02). ML Kit's on-device translator: the
 * Japanese pack (about 30 MB) is downloaded once, after asking, and names never leave the phone. It translates meaning,
 * not readings, so its answer is only ever a suggestion to check.
 */
internal object NameTranslate {
    private val clients = mutableMapOf<Boolean, Translator>()

    private fun client(toEnglish: Boolean) = clients.getOrPut(toEnglish) {
        Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(if (toEnglish) TranslateLanguage.JAPANESE else TranslateLanguage.ENGLISH)
                .setTargetLanguage(if (toEnglish) TranslateLanguage.ENGLISH else TranslateLanguage.JAPANESE)
                .build(),
        )
    }

    /** The Japanese pack is on the phone (English is always there). */
    suspend fun ready(): Boolean = runCatching {
        RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel::class.java).await()
            .any { it.language == TranslateLanguage.JAPANESE }
    }.getOrDefault(false)

    suspend fun download(): Boolean = runCatching {
        client(true).downloadModelIfNeeded(DownloadConditions.Builder().build()).await(); true
    }.getOrDefault(false)

    /** Brackets hold where it is ("(鎌倉)"), not its name, so they are left out of the translation. */
    suspend fun suggest(name: String, toEnglish: Boolean): String? = runCatching {
        val core = name.replace(Regex("\\s*[(（][^)）]*[)）]"), "").trim().ifBlank { name }
        client(toEnglish).translate(core).await().trim().ifBlank { null }
    }.getOrNull()
}
