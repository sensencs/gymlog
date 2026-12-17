package com.example.gymlog.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** 把图库选中的图片复制到应用私有 filesDir/home_media，不申请任何存储权限。 */
object HomeImageStore {
    private const val DIR_NAME = "home_media"

    fun currentFile(context: Context): File? {
        val path = GymLogSettings.homeImagePath(context) ?: return null
        return File(path).takeIf { it.isFile && it.length() > 0L }
    }

    fun importFromUri(context: Context, uri: Uri): Result<File> = runCatching {
        val appContext = context.applicationContext
        val dir = File(appContext.filesDir, DIR_NAME).apply { mkdirs() }
        val target = File(dir, "home_${System.currentTimeMillis()}.img")
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("无法读取所选图片")
        input.use { source ->
            FileOutputStream(target).use { output -> source.copyTo(output) }
        }
        if (target.length() <= 0L) {
            target.delete()
            error("所选图片为空")
        }
        val previous = currentFile(appContext)
        GymLogSettings.setHomeImagePath(appContext, target.absolutePath)
        if (previous != null && previous.absoluteFile != target.absoluteFile) {
            previous.delete()
        }
        target
    }
}
