package com.example.gymlog.timer

import kotlinx.coroutines.flow.StateFlow

/** 倒计时只读状态源；真正的计时和状态写入由 RestTimerService/RestTimerController 负责。 */
interface RestTimerStateSource {
    val state: StateFlow<RestTimerState>
}
