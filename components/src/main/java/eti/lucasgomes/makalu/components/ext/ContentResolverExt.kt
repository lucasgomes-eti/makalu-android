package eti.lucasgomes.makalu.components.ext

import android.content.ContentResolver
import android.net.Uri
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun ContentResolver.readBytes(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    openInputStream(uri)?.use { it.readBytes() }
        ?: throw FileNotFoundException("Error while reading file from memory.")
}
