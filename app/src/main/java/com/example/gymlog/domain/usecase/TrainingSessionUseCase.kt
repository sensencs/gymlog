package com.example.gymlog.domain.usecase

import com.example.gymlog.data.TrainingSessionRepository
import com.example.gymlog.domain.model.TrainingSession
import com.example.gymlog.domain.model.TrainingSessionState
import com.example.gymlog.domain.model.TrainingSessionStateMachine

/**
 * 训练计时会话业务入口：
 * Idle/Finished 进入时新建 00:00 会话；Paused 恢复；Running 不重复创建；
 * 暂停/继续/完成/放弃统一走同一状态机，所有持久化交给 Repository。
 */
class TrainingSessionUseCase(private val repository: TrainingSessionRepository) {
    suspend fun getSession(date: Long): TrainingSession = repository.getSession(date)

    suspend fun enterTraining(date: Long, nowMillis: Long): TrainingSession {
        val current = repository.getSession(date)
        return when (current.state) {
            TrainingSessionState.RUNNING -> current
            TrainingSessionState.PAUSED -> {
                val resumed = TrainingSessionStateMachine.resume(current, nowMillis)
                repository.saveSession(resumed)
                resumed
            }
            TrainingSessionState.IDLE,
            TrainingSessionState.FINISHED,
            -> {
                val started = TrainingSessionStateMachine.startNew(date, nowMillis)
                repository.startNewWithSnapshot(date, started, nowMillis)
                started
            }
        }
    }

    suspend fun pauseTraining(date: Long, nowMillis: Long): TrainingSession {
        val current = repository.getSession(date)
        if (current.state != TrainingSessionState.RUNNING) return current
        val paused = TrainingSessionStateMachine.pause(current, nowMillis)
        repository.saveSession(paused)
        return paused
    }

    suspend fun resumeTraining(date: Long, nowMillis: Long): TrainingSession {
        val current = repository.getSession(date)
        if (current.state != TrainingSessionState.PAUSED) return current
        val resumed = TrainingSessionStateMachine.resume(current, nowMillis)
        repository.saveSession(resumed)
        return resumed
    }

    suspend fun finishTraining(date: Long, nowMillis: Long): TrainingSession {
        val current = repository.getSession(date)
        if (current.state != TrainingSessionState.RUNNING &&
            current.state != TrainingSessionState.PAUSED
        ) {
            return current
        }
        val finished = TrainingSessionStateMachine.finish(current, nowMillis)
        repository.finishTraining(date, finished, nowMillis)
        return finished
    }

    suspend fun abandonTraining(date: Long, nowMillis: Long): TrainingSession {
        val current = repository.getSession(date)
        if (current.state != TrainingSessionState.RUNNING &&
            current.state != TrainingSessionState.PAUSED
        ) {
            return current
        }
        return repository.abandonTraining(date, nowMillis)
    }
}
