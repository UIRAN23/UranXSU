package org.bakasu.bakasu.data.module

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.ModuleActionUpdate

class ModuleActionRepository(
    private val context: Context,
    private val ksuCliRepository: KsuCliRepository,
) {
    fun execute(moduleId: String): Flow<ModuleActionUpdate> = callbackFlow {
        val task = launch(Dispatchers.IO) {
            val successful = runCatching {
                ksuCliRepository.runModuleAction(
                    moduleId = moduleId,
                    onStdout = { trySend(ModuleActionUpdate.Output(it)) },
                    onStderr = { trySend(ModuleActionUpdate.Output(it, isError = true)) },
                )
            }.getOrDefault(false)
            trySend(ModuleActionUpdate.Completed(successful))
            close()
        }
        awaitClose { task.cancel() }
    }

    suspend fun saveLog(content: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val date = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Date())
            val fileName = "UranXSU_module_action_log_$date.log"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values)
                    ?: error("Failed to create MediaStore entry for $fileName")
                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray())
                    } ?: error("Failed to open output stream for $fileName")
                    val publish = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, publish, null, null)
                } catch (t: Throwable) {
                    resolver.delete(uri, null, null)
                    throw t
                }
                "${Environment.DIRECTORY_DOWNLOADS}/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                val file = File(dir, fileName)
                file.writeText(content)
                file.absolutePath
            }
        }
    }
}
