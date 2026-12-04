package com.distractionapps.checkin.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.distractionapps.checkin.domain.time.newId
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Spec §4 ("Fotos"): el cache del picker puede ser borrado por el OS en
 * cualquier momento, así que al elegir una foto se copia a
 * filesDir/checkin-photos/ antes de guardar la URI.
 */
@Singleton
class PhotoStorage @Inject constructor(@ApplicationContext private val context: Context) {
    private val photosDir: File
        get() = File(context.filesDir, "checkin-photos").apply { mkdirs() }

    fun persist(sourceUri: Uri): String {
        val extension = context.contentResolver.getType(sourceUri)?.substringAfterLast('/') ?: "jpg"
        val destination = File(photosDir, "${newId()}.$extension")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        return Uri.fromFile(destination).toString()
    }

    /** Para la cámara: crea el archivo destino de antemano y devuelve (uri de contenido para la cámara, uri a guardar en la nota). */
    fun prepareCameraCapture(): Pair<Uri, String> {
        val destination = File(photosDir, "${newId()}.jpg")
        destination.createNewFile()
        val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destination)
        return contentUri to Uri.fromFile(destination).toString()
    }

    fun delete(uriString: String?) {
        if (uriString == null) return
        val path = Uri.parse(uriString).path ?: return
        File(path).takeIf { it.exists() }?.delete()
    }
}
