package com.example.gymlog.ui.training

/** 训练计时展示格式：mm:ss；超过 99 分钟继续累加分钟，不截断。 */
fun formatTrainingElapsed(elapsedSeconds: Int): String {
    val safeSeconds = elapsedSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
