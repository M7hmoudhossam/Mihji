package com.videomimic.app.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

sealed interface GenState {
    data object Idle : GenState
    data class Running(val status: String, val progress: Int?) : GenState
    data class Done(val file: File, val galleryUri: Uri?) : GenState
    data class Failed(val message: String) : GenState
}

class VideoRepository(private val context: Context, private val store: SettingsStore) {

    suspend fun generate(prompt: String, seconds: String, size: String, onUpdate: (GenState) -> Unit) {
        val s = store.current()
        if (s.apiKey.isBlank()) throw IllegalStateException("Set API Key in Settings first.")
        val api = VideoApi.create(s)

        var job = api.create(VideoRequest(s.model, prompt, seconds, size))
        onUpdate(GenState.Running(job.status ?: "queued", job.progress))

        val deadline = System.currentTimeMillis() + 15 * 60_000
        while (job.status != "completed") {
            if (job.status == "failed") throw IllegalStateException(job.error?.message ?: "Generation failed")
            if (System.currentTimeMillis() > deadline) throw IllegalStateException("Timed out")
            delay(5_000)
            job = api.get(job.id)
            onUpdate(GenState.Running(job.status ?: "in_progress", job.progress))
        }

        onUpdate(GenState.Running("downloading", 100))
        val body = job.url?.let { api.download(it) } ?: api.content(job.id)
        val file = withContext(Dispatchers.IO) {
            File(context.cacheDir, "video_${job.id}.mp4").also { f ->
                body.byteStream().use { input -> f.outputStream().use { input.copyTo(it) } }
            }
        }
        onUpdate(GenState.Done(file, saveToGallery(file)))
    }

    private suspend fun saveToGallery(file: File): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/VideoMimic")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)!!
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }
}
