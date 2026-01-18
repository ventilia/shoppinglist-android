package com.example.shoppinglist.utils

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImagePickerUtil {

    fun getFileFromUri(context: Context, uri: Uri): File? {
        return try {
            Log.d("ImagePickerUtil", "Converting URI to File: $uri")


            val inputStream = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ImagePickerUtil", "Failed to open input stream for URI: $uri")
                return null
            }


            var fileName = getFileNameFromUri(context, uri)
            var fileExtension = fileName.substringAfterLast('.', "")


            if (fileExtension.isEmpty() || !isValidImageExtension(fileExtension)) {
                val mimeType = context.contentResolver.getType(uri) ?: detectMimeType(inputStream)
                fileExtension = getExtensionFromMimeType(mimeType)
                fileName = "${fileName.substringBeforeLast('.')}.${fileExtension}"
            }

            Log.d("ImagePickerUtil", "File name: $fileName, extension: $fileExtension")


            val tempFile = File(
                context.cacheDir,
                "${System.currentTimeMillis()}_$fileName"
            )


            FileOutputStream(tempFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()

            Log.d("ImagePickerUtil", "✅ File created: ${tempFile.absolutePath}, size: ${tempFile.length()} bytes")
            tempFile
        } catch (e: Exception) {
            Log.e("ImagePickerUtil", "❌ Error converting URI to File", e)
            null
        }
    }


    private fun getFileNameFromUri(context: Context, uri: Uri): String {
        var fileName = ""

        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (displayNameIndex != -1) {
                        fileName = cursor.getString(displayNameIndex)
                    }
                }
            }
        }

        if (fileName.isEmpty()) {
            fileName = uri.lastPathSegment ?: "image_${System.currentTimeMillis()}"
        }


        fileName = fileName.replace(Regex("[^\\w\\.\\-]"), "_")
        return fileName
    }


    private fun detectMimeType(inputStream: InputStream): String {
        val buffer = ByteArray(4)
        val bytesRead = inputStream.read(buffer, 0, 4)
        inputStream.reset()

        return when {
            bytesRead >= 3 && buffer[0] == 0xFF.toByte() && buffer[1] == 0xD8.toByte() && buffer[2] == 0xFF.toByte() -> "image/jpeg"
            bytesRead >= 4 && buffer[0] == 0x89.toByte() && buffer[1] == 0x50.toByte() &&
                    buffer[2] == 0x4E.toByte() && buffer[3] == 0x47.toByte() -> "image/png"
            bytesRead >= 3 && buffer[0] == 0x47.toByte() && buffer[1] == 0x49.toByte() &&
                    buffer[2] == 0x46.toByte() -> "image/gif"
            else -> "image/jpeg"
        }
    }


    private fun getExtensionFromMimeType(mimeType: String): String {
        return when (mimeType.lowercase()) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/gif" -> "gif"
            else -> "jpg"
        }
    }


    private fun isValidImageExtension(extension: String): Boolean {
        val validExtensions = listOf("jpg", "jpeg", "png", "gif")
        return validExtensions.contains(extension.lowercase())
    }


    fun clearTempImages(context: Context) {
        try {
            val cacheDir = context.cacheDir
            cacheDir.listFiles()?.forEach { file ->
                if (file.name.contains("_") && (file.name.endsWith(".jpg") ||
                            file.name.endsWith(".jpeg") || file.name.endsWith(".png") ||
                            file.name.endsWith(".gif"))) {
                    file.delete()
                    Log.d("ImagePickerUtil", "Deleted temp file: ${file.name}")
                }
            }
        } catch (e: Exception) {
            Log.e("ImagePickerUtil", "Error clearing temp images", e)
        }
    }
}