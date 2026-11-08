package com.unimal.uas_240170129_muhammad_raihann_azhari.ui.inspiration

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.unimal.uas_240170129_muhammad_raihann_azhari.data.remote.Inspiration
import com.unimal.uas_240170129_muhammad_raihann_azhari.data.remote.MealApi
import com.unimal.uas_240170129_muhammad_raihann_azhari.ui.common.UiState
import com.unimal.uas_240170129_muhammad_raihann_azhari.util.AppExecutors
import com.unimal.uas_240170129_muhammad_raihann_azhari.util.TextTranslator
import java.io.IOException

sealed interface TranslationState {
    data object Idle : TranslationState
    data object Loading : TranslationState
    data class Done(val item: Inspiration) : TranslationState
    /** [download] = true bila gagal mengunduh model bahasa (biasanya tanpa internet). */
    data class Failed(val download: Boolean) : TranslationState
}

/** State: Error.message berisi "network" untuk gangguan koneksi, selain itu masalah server. */
class InspirationViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<Inspiration>>()
    val state: LiveData<UiState<Inspiration>> = _state

    private val _translation = MutableLiveData<TranslationState>(TranslationState.Idle)
    val translation: LiveData<TranslationState> = _translation

    private var cached: Inspiration? = null

    fun load(force: Boolean = false) {
        if (!force && _state.value != null) return
        cached = null
        _translation.value = TranslationState.Idle
        _state.value = UiState.Loading
        AppExecutors.io.execute {
            try {
                _state.postValue(UiState.Success(MealApi.fetchRandom()))
            } catch (e: IOException) {
                _state.postValue(UiState.Error(ERROR_NETWORK))
            } catch (e: Exception) {
                _state.postValue(UiState.Error(ERROR_SERVER))
            }
        }
    }

    /** Terjemahkan resep yang sedang tampil ke Bahasa Indonesia. */
    fun translate() {
        val original = (_state.value as? UiState.Success)?.data ?: return
        cached?.let {
            _translation.value = TranslationState.Done(it)
            return
        }
        if (_translation.value == TranslationState.Loading) return
        _translation.value = TranslationState.Loading

        AppExecutors.io.execute {
            try {
                TextTranslator.ensureModel()
            } catch (e: Exception) {
                _translation.postValue(TranslationState.Failed(download = true))
                return@execute
            }
            try {
                val texts = listOf(original.name, original.category, original.area) +
                        original.ingredients + original.instructions.take(400)
                val out = TextTranslator.translateAll(texts)
                val count = original.ingredients.size
                val result = original.copy(
                    name = out[0],
                    category = out[1],
                    area = out[2],
                    ingredients = out.subList(3, 3 + count),
                    instructions = out[3 + count]
                )
                cached = result
                _translation.postValue(TranslationState.Done(result))
            } catch (e: Exception) {
                _translation.postValue(TranslationState.Failed(download = false))
            }
        }
    }

    fun showOriginal() {
        _translation.value = TranslationState.Idle
    }

    companion object {
        const val ERROR_NETWORK = "network"
        const val ERROR_SERVER = "server"
    }
}