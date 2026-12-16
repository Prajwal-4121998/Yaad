package com.example.yaad.feature.meaning.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelFileProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val modelFile: File
        get() = File(context.getExternalFilesDir(null), MODEL_FILE_NAME)

    val folderPath: String
        get() = context.getExternalFilesDir(null)?.absolutePath.orEmpty()

    val fileName: String
        get() = MODEL_FILE_NAME

    companion object {
        const val MODEL_FILE_NAME = "embeddinggemma-2-text-270m.litertlm"
    }
}
