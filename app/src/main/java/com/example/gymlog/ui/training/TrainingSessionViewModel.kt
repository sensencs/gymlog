package com.example.gymlog.ui.training

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import com.example.gymlog.domain.model.TrainingSession
import com.example.gymlog.domain.model.TrainingSessionState
import com.example.gymlog.domain.usecase.TrainingSessionUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class TrainingSessionUiState(
    val session: TrainingSession = TrainingSession(date = LocalDate.now().toEpochDay()),
    val displayElapsedSeconds: Int = 0,
    val finishDialogVisible: Boolean = false,
    val isBusy: Boolean = false,
    val exitRequested: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * 训练页计时会话 ViewModel：
 * - 只从 UseCase/Repository 获取和修改状态；
 * - 所有界面事件经 Mutex 串行进入同一状态机，避免快速切前后台造成重复开始/暂停；
 * - RUNNING 时使用时间戳计算展示秒数，仅更新 UiState，不重复落盘基础秒数。
 */
class TrainingSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GymLogRepositories.trainingSessions(application)
    private val useCase = TrainingSessionUseCase(repository)

    private val _uiState = MutableStateFlow(TrainingSessionUiState())
    val uiState: StateFlow<TrainingSessionUiState> = _uiState.asStateFlow()

    private val transitionMutex = Mutex()
    private var tickerJob: Job? = null
    private var clock: () -> Long = { System.currentTimeMillis() }

    fun onTrainingPageEntered() {
        launchTransition {
            val date = LocalDate.now().toEpochDay()
            val session = useCase.enterTraining(date, clock())
            applySession(session, exitRequested = false)
        }
    }

    /** App 回到前台或页面恢复：仅把自动暂停的会话继续计时，不重复创建。 */
    fun onHostStarted() {
        launchTransition {
            val current = _uiState.value.session
            if (current.state == TrainingSessionState.PAUSED) {
                val resumed = useCase.resumeTraining(current.date, clock())
                applySession(resumed)
            }
        }
    }

    /** 退出页面或 App 切后台：同一状态机暂停并落盘，返回后恢复。 */
    fun onHostStopped() {
        launchTransition {
            val current = _uiState.value.session
            if (current.state == TrainingSessionState.RUNNING) {
                val paused = useCase.pauseTraining(current.date, clock())
                applySession(paused)
            }
        }
    }

    fun requestFinish() {
        val state = _uiState.value.session.state
        if (state == TrainingSessionState.RUNNING || state == TrainingSessionState.PAUSED) {
            _uiState.update { it.copy(finishDialogVisible = true) }
        }
    }

    fun dismissFinishDialog() {
        _uiState.update { it.copy(finishDialogVisible = false) }
    }

    fun completeAndSave() {
        launchTransition {
            val current = _uiState.value.session
            if (current.state != TrainingSessionState.RUNNING &&
                current.state != TrainingSessionState.PAUSED
            ) {
                _uiState.update { it.copy(finishDialogVisible = false, isBusy = false) }
                return@launchTransition
            }
            val finished = useCase.finishTraining(current.date, clock())
            applySession(
                session = finished,
                finishDialogVisible = false,
                exitRequested = true,
            )
        }
    }

    fun abandonTraining() {
        launchTransition {
            val current = _uiState.value.session
            if (current.state != TrainingSessionState.RUNNING &&
                current.state != TrainingSessionState.PAUSED
            ) {
                _uiState.update { it.copy(finishDialogVisible = false, isBusy = false) }
                return@launchTransition
            }
            val restored = useCase.abandonTraining(current.date, clock())
            applySession(
                session = restored,
                finishDialogVisible = false,
                exitRequested = true,
            )
        }
    }

    fun consumeExitRequest() {
        _uiState.update { it.copy(exitRequested = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun launchTransition(block: suspend () -> Unit) {
        viewModelScope.launch {
            transitionMutex.withLock {
                _uiState.update { it.copy(isBusy = true) }
                try {
                    block()
                    // 无操作的恢复/暂停事件也必须退出 busy；有状态变更时 applySession 已清 busy。
                    _uiState.update { if (it.isBusy) it.copy(isBusy = false) else it }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = error.message ?: "训练计时操作失败",
                        )
                    }
                }
            }
        }
    }

    private fun applySession(
        session: TrainingSession,
        finishDialogVisible: Boolean = _uiState.value.finishDialogVisible,
        exitRequested: Boolean = _uiState.value.exitRequested,
    ) {
        _uiState.update {
            it.copy(
                session = session,
                displayElapsedSeconds = session.elapsedSecondsAt(clock()),
                finishDialogVisible = finishDialogVisible,
                isBusy = false,
                exitRequested = exitRequested,
            )
        }
        if (session.state == TrainingSessionState.RUNNING) {
            startTicker()
        } else {
            stopTicker()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val current = _uiState.value.session
                if (current.state != TrainingSessionState.RUNNING) break
                val display = current.elapsedSecondsAt(clock())
                _uiState.update { it.copy(displayElapsedSeconds = display) }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun onCleared() {
        stopTicker()
        super.onCleared()
    }
}
