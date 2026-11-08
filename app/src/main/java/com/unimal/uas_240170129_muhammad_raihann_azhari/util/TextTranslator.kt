package com.unimal.uas_240170129_muhammad_raihann_azhari.util

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

/**
 * Penerjemah Inggris -> Indonesia memakai Google ML Kit (berjalan di perangkat).
 * Model bahasa (~30 MB) diunduh sekali; sesudahnya bisa dipakai tanpa internet.
 * Semua fungsi bersifat blocking: panggil dari thread background.
 */
object TextTranslator {

    @Volatile
    private var translator: Translator? = null

    private fun client(): Translator =
        translator ?: synchronized(this) {
            translator ?: Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(TranslateLanguage.INDONESIAN)
                    .build()
            ).also { translator = it }
        }

    /** Unduh model bila belum ada. Melempar exception bila gagal (umumnya tanpa internet). */
    fun ensureModel() {
        Tasks.await(client().downloadModelIfNeeded(DownloadConditions.Builder().build()))
    }

    fun translateAll(texts: List<String>): List<String> {
        val t = client()
        return texts.map { if (it.isBlank()) it else Tasks.await(t.translate(it)) }
    }
}