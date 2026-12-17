package com.example.gymlog.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** 从相册选择一张本地图片绑定到某个动作；复制到私有目录，不申请存储权限。 */
object ExerciseImageOverrideStore {
    fun importFromUri(context: Context, exerciseId: Long, uri: Uri): Result<File> = runCatching {
        val appContext = context.applicationContext
        val dir = File(appContext.filesDir, "exercise_media").apply { mkdirs() }
        val target = File(dir, "exercise_${exerciseId}_${System.currentTimeMillis()}.img")
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("无法读取所选图片")
        input.use { source ->
            FileOutputStream(target).use { output -> source.copyTo(output) }
        }
        if (target.length() <= 0L) {
            target.delete()
            error("所选图片为空")
        }
        val previous = GymLogSettings.localExerciseImagePath(appContext, exerciseId)?.let { File(it) }
        GymLogSettings.setLocalExerciseImagePath(appContext, exerciseId, target.absolutePath)
        if (previous != null && previous.absoluteFile != target.absoluteFile) previous.delete()
        ExerciseMediaRepository.notifyMediaChanged()
        target
    }

    fun restoreDefault(context: Context, exerciseId: Long) {
        val appContext = context.applicationContext
        val previous = GymLogSettings.localExerciseImagePath(appContext, exerciseId)?.let { File(it) }
        GymLogSettings.setLocalExerciseImagePath(appContext, exerciseId, null)
        previous?.delete()
        ExerciseMediaRepository.notifyMediaChanged()
    }
}
