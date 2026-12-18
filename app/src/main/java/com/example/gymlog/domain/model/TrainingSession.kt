package com.example.gymlog.domain.model

enum class TrainingSessionState {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

/**
 * 当天训练计时会话。
 * - elapsedSeconds 是已落盘的基础秒数；
 * - RUNNING 时真实展示秒数 = elapsedSeconds + (now - runningSince) / 1000；
 * - startTime 为首次开始时间的毫秒时间戳；date 为 LocalDate.toEpochDay()。
 */
data class TrainingSession(
    val date: Long,
    val state: TrainingSessionState = TrainingSessionState.IDLE,
    val startTime: Long? = null,
    val elapsedSeconds: Int = 0,
    val runningSince: Long? = null,
) {
    fun elapsedSecondsAt(nowMillis: Long): Int {
        if (state != TrainingSessionState.RUNNING || runningSince == null) return elapsedSeconds
        val extra = ((nowMillis - runningSince).coerceAtLeast(0L) / 1000L)
            .coerceAtMost(Int.MAX_VALUE - elapsedSeconds.toLong())
            .toInt()
        return elapsedSeconds + extra
    }
}

/** 纯状态机，不访问 Room/Android，便于单元测试和复用。 */
object TrainingSessionStateMachine {
    fun startNew(date: Long, nowMillis: Long): TrainingSession = TrainingSession(
        date = date,
        state = TrainingSessionState.RUNNING,
        startTime = nowMillis,
        elapsedSeconds = 0,
        runningSince = nowMillis,
    )

    fun pause(session: TrainingSession, nowMillis: Long): TrainingSession {
        if (session.state != TrainingSessionState.RUNNING) return session
        return session.copy(
            state = TrainingSessionState.PAUSED,
            elapsedSeconds = session.elapsedSecondsAt(nowMillis),
            runningSince = null,
        )
    }

    fun resume(session: TrainingSession, nowMillis: Long): TrainingSession {
        if (session.state != TrainingSessionState.PAUSED) return session
        return session.copy(
            state = TrainingSessionState.RUNNING,
            runningSince = nowMillis,
        )
    }

    fun finish(session: TrainingSession, nowMillis: Long): TrainingSession {
        if (session.state != TrainingSessionState.RUNNING &&
            session.state != TrainingSessionState.PAUSED
        ) {
            return session
        }
        return session.copy(
            state = TrainingSessionState.FINISHED,
            elapsedSeconds = session.elapsedSecondsAt(nowMillis),
            runningSince = null,
        )
    }
}
