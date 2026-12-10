package com.videomimic.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.videomimic.app.data.*
import com.videomimic.app.domain.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class FormState(
    val reference: String = "",
    val subject: String = "",
    val platform: Platform = Platform.TIKTOK,
    val camera: Camera = Camera.HANDHELD,
    val seconds: Int = 8,
    val prompt: String = "",
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val store = SettingsStore(app)
    private val repo = VideoRepository(app, store)

    val form = MutableStateFlow(FormState())
    val gen = MutableStateFlow<GenState>(GenState.Idle)
    val settings = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private var job: Job? = null

    fun update(f: (FormState) -> FormState) = form.update(f)

    fun onShared(text: String) = form.update { it.copy(reference = text) }

    fun buildPrompt() = form.update {
        it.copy(prompt = StylePromptBuilder.build(MimicInput(it.reference, it.subject, it.platform, it.camera, it.seconds)))
    }

    fun generate() {
        if (form.value.prompt.isBlank()) buildPrompt()
        val f = form.value
        job?.cancel()
        job = viewModelScope.launch {
            gen.value = GenState.Running("submitting", null)
            runCatching { repo.generate(f.prompt, f.seconds.toString(), "720x1280") { gen.value = it } }
                .onFailure { e ->
                    val msg = (e as? HttpException)?.let { "HTTP ${it.code()}: ${it.response()?.errorBody()?.string()?.take(200)}" }
                        ?: e.message ?: "Unknown error"
                    gen.value = GenState.Failed(msg)
                }
        }
    }

    fun cancel() { job?.cancel(); gen.value = GenState.Idle }

    fun saveSettings(s: ApiSettings) = viewModelScope.launch { store.save(s) }
}
