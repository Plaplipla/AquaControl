package com.example.medicioncloro.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

object EvidenciaFotoStorage {
    fun guardarFotoCamara(context: Context, bitmap: Bitmap): Uri {
        val archivo = nuevoArchivo(context, "jpg")
        FileOutputStream(archivo).use { salida ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, salida)) {
                throw IOException("No se pudo guardar la foto tomada.")
            }
        }
        return Uri.fromFile(archivo)
    }

    fun copiarFotoGaleria(context: Context, uri: Uri): Uri {
        val entrada = context.contentResolver.openInputStream(uri)
            ?: throw IOException("No se pudo abrir la foto seleccionada.")
        val extension = context.contentResolver.getType(uri)
            ?.substringAfter('/')?.takeIf { it.isNotBlank() } ?: "jpg"
        val archivo = nuevoArchivo(context, extension)
        entrada.use { origen ->
            archivo.outputStream().use { destino -> origen.copyTo(destino) }
        }
        return Uri.fromFile(archivo)
    }

    private fun nuevoArchivo(context: Context, extension: String): File {
        val carpeta = File(context.filesDir, "evidencias")
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw IOException("No se pudo crear el almacenamiento de evidencias.")
        }
        return File(carpeta, "evidencia-${UUID.randomUUID()}.$extension")
    }
}
