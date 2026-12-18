package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.AchievementEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** 进程内成就提示事件流：评估写入成功后发布，后续 UI 通过 events 订阅。 */
class AchievementEventBus {
    private val _events = MutableSharedFlow<AchievementEvent>(
        replay = 0,
        extraBufferCapacity = 64,
    )
    val events: SharedFlow<AchievementEvent> = _events.asSharedFlow()

    fun publish(event: AchievementEvent) {
        _events.tryEmit(event)
    }
}
