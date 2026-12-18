package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrainingSessionStateMachineTest {
    @Test
    fun startNewBeginsRunningAtZeroWithOriginalStartTime() {
        val session = TrainingSessionStateMachine.startNew(date = 20805L, nowMillis = 1_000L)
        assertEquals(20805L, session.date)
        assertEquals(TrainingSessionState.RUNNING, session.state)
        assertEquals(1_000L, session.startTime)
        assertEquals(0, session.elapsedSeconds)
        assertEquals(12, session.elapsedSecondsAt(13_900L))
        assertEquals(0, session.elapsedSecondsAt(500L))
    }

    @Test
    fun pausePersistsFloorSecondsAndStopsElapsedGrowth() {
        val running = TrainingSessionStateMachine.startNew(100L, 1_000L)
        val paused = TrainingSessionStateMachine.pause(running, 11_900L)
        assertEquals(TrainingSessionState.PAUSED, paused.state)
        assertEquals(10, paused.elapsedSeconds)
        assertNull(paused.runningSince)
        assertEquals(1_000L, paused.startTime)
        assertEquals(10, paused.elapsedSecondsAt(99_000L))
        assertEquals(paused, TrainingSessionStateMachine.pause(paused, 120_000L))
    }

    @Test
    fun resumeKeepsAccumulatedSecondsAndDoesNotResetStartTime() {
        val running = TrainingSessionStateMachine.startNew(100L, 1_000L)
        val paused = TrainingSessionStateMachine.pause(running, 11_900L)
        val resumed = TrainingSessionStateMachine.resume(paused, 100_000L)
        assertEquals(TrainingSessionState.RUNNING, resumed.state)
        assertEquals(10, resumed.elapsedSeconds)
        assertEquals(100_000L, resumed.runningSince)
        assertEquals(1_000L, resumed.startTime)
        assertEquals(15, resumed.elapsedSecondsAt(105_000L))
        assertEquals(resumed, TrainingSessionStateMachine.resume(resumed, 200_000L))
    }

    @Test
    fun finishStopsTimerAndKeepsFinalElapsedForRunningAndPaused() {
        val running = TrainingSessionStateMachine.startNew(100L, 1_000L)
        val finishedRunning = TrainingSessionStateMachine.finish(running, 26_900L)
        assertEquals(TrainingSessionState.FINISHED, finishedRunning.state)
        assertEquals(25, finishedRunning.elapsedSeconds)
        assertNull(finishedRunning.runningSince)
        assertEquals(25, finishedRunning.elapsedSecondsAt(500_000L))

        val paused = TrainingSessionStateMachine.pause(running, 12_900L)
        val finishedPaused = TrainingSessionStateMachine.finish(paused, 500_000L)
        assertEquals(TrainingSessionState.FINISHED, finishedPaused.state)
        assertEquals(11, finishedPaused.elapsedSeconds)
        assertNull(finishedPaused.runningSince)
    }

    @Test
    fun idleAndFinishedAreNotModifiedByPauseResumeOrFinish() {
        val idle = TrainingSession(date = 100L)
        assertEquals(idle, TrainingSessionStateMachine.pause(idle, 200L))
        assertEquals(idle, TrainingSessionStateMachine.resume(idle, 200L))
        assertEquals(idle, TrainingSessionStateMachine.finish(idle, 200L))

        val finished = TrainingSession(
            date = 100L,
            state = TrainingSessionState.FINISHED,
            startTime = 500L,
            elapsedSeconds = 25,
        )
        assertEquals(finished, TrainingSessionStateMachine.pause(finished, 1_000L))
        assertEquals(finished, TrainingSessionStateMachine.resume(finished, 1_000L))
        assertEquals(finished, TrainingSessionStateMachine.finish(finished, 1_000L))
    }

    @Test
    fun runningPauseResumeFinishSequenceAccumulatesOnlyActiveSeconds() {
        var session = TrainingSessionStateMachine.startNew(100L, 0L)
        session = TrainingSessionStateMachine.pause(session, 10_900L)
        session = TrainingSessionStateMachine.resume(session, 100_000L)
        session = TrainingSessionStateMachine.pause(session, 105_500L)
        assertEquals(15, session.elapsedSeconds)
        session = TrainingSessionStateMachine.resume(session, 200_000L)
        session = TrainingSessionStateMachine.finish(session, 230_900L)
        assertEquals(TrainingSessionState.FINISHED, session.state)
        assertEquals(45, session.elapsedSeconds)
        assertEquals(0L, session.startTime)
    }
}
