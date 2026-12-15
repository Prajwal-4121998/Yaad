package com.example.yaad.feature.snap.ui

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

fun createCameraTempUri(context: Context): Uri {
    val cameraDir = File(context.cacheDir, "camera")
    if (!cameraDir.exists()) {
        cameraDir.mkdirs()
    }
    val file = File(cameraDir, "${UUID.randomUUID()}.jpg")
    val authority = "${context.packageName}.fileprovider"
    return FileProvider.getUriForFile(context, authority, file)
}

fun deleteCameraTempFile(context: Context, uriString: String) {
    runCatching {
        val uri = Uri.parse(uriString)
        val fileName = uri.lastPathSegment
        if (fileName != null) {
            val file = File(File(context.cacheDir, "camera"), fileName)
            if (file.exists()) {
                file.delete()
            }
        }
    }
}
