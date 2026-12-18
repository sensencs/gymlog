package com.example.gymlog.data

import androidx.room.withTransaction
import com.example.gymlog.data.local.DayActionOrderEntity
import com.example.gymlog.data.local.DayTitleEntity
import com.example.gymlog.data.local.ExerciseDaySettingEntity
import com.example.gymlog.data.local.ExerciseRecordType
import com.example.gymlog.data.local.GymLogDatabase
import com.example.gymlog.data.local.SetType
import com.example.gymlog.data.local.TrainingSessionEntity
import com.example.gymlog.data.local.WorkoutSessionEntity
import com.example.gymlog.data.local.WorkoutSetEntity
import com.example.gymlog.domain.model.TrainingSession
import com.example.gymlog.domain.model.TrainingSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 训练计时会话持久化。
 * 进入新会话时在单个事务中保存当天训练数据快照；
 * 放弃训练时按快照恢复实际组、动作设置、标题、排序、原计时行，不改动任何计划表。
 */
class TrainingSessionRepository(private val database: GymLogDatabase) {
    private val sessionDao = database.trainingSessionDao()
    private val workoutSessionDao = database.workoutSessionDao()
    private val workoutDao = database.workoutDao()
    private val settingDao = database.exerciseDaySettingDao()
    private val titleDao = database.dayTitleDao()
    private val orderDao = database.dayActionOrderDao()

    suspend fun getSession(date: Long): TrainingSession = withContext(Dispatchers.IO) {
        sessionDao.get(date).toDomain(date)
    }

    suspend fun saveSession(session: TrainingSession) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = sessionDao.get(session.date)
            sessionDao.upsert(
                TrainingSessionEntity(
                    date = session.date,
                    state = session.state.name,
                    startTime = session.startTime ?: existing?.startTime ?: 0L,
                    elapsedSeconds = session.elapsedSeconds,
                    runningSince = session.runningSince,
                    snapshotJson = existing?.snapshotJson,
                ),
            )
        }
    }

    suspend fun startNewWithSnapshot(
        date: Long,
        started: TrainingSession,
        nowMillis: Long,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val previousTraining = sessionDao.get(date)
            val snapshot = TrainingSessionSnapshot(
                sets = workoutDao.getForDate(date),
                settings = settingDao.getForDate(date),
                title = titleDao.getByDate(date),
                actionOrders = orderDao.getForDate(date),
                previousWorkoutSession = workoutSessionDao.get(date),
                previousTrainingSession = previousTraining?.copy(snapshotJson = null),
            )
            sessionDao.upsert(
                TrainingSessionEntity(
                    date = date,
                    state = started.state.name,
                    startTime = started.startTime ?: nowMillis,
                    elapsedSeconds = started.elapsedSeconds,
                    runningSince = started.runningSince,
                    snapshotJson = snapshot.toJson(),
                ),
            )
        }
    }

    suspend fun finishTraining(
        date: Long,
        finished: TrainingSession,
        nowMillis: Long,
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = sessionDao.get(date) ?: return@withTransaction
            val snapshot = TrainingSessionSnapshot.fromJson(existing.snapshotJson)
            sessionDao.upsert(
                TrainingSessionEntity(
                    date = date,
                    state = TrainingSessionState.FINISHED.name,
                    startTime = finished.startTime ?: existing.startTime,
                    elapsedSeconds = finished.elapsedSeconds,
                    runningSince = null,
                    snapshotJson = null,
                ),
            )
            val previousDurationMillis = snapshot?.previousWorkoutSession?.let {
                (it.lastActivityAt - it.startedAt).coerceAtLeast(0L)
            } ?: 0L
            val totalDurationMillis = previousDurationMillis +
                finished.elapsedSeconds.toLong() * 1000L
            workoutSessionDao.upsert(
                WorkoutSessionEntity(
                    date = date,
                    startedAt = nowMillis - totalDurationMillis,
                    lastActivityAt = nowMillis,
                ),
            )
        }
    }

    suspend fun abandonTraining(date: Long, nowMillis: Long): TrainingSession =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val existing = sessionDao.get(date) ?: return@withTransaction TrainingSession(date)
                if (existing.state != TrainingSessionState.RUNNING.name &&
                    existing.state != TrainingSessionState.PAUSED.name
                ) {
                    return@withTransaction existing.toDomain(date)
                }
                val snapshot = TrainingSessionSnapshot.fromJson(existing.snapshotJson)
                if (snapshot == null) {
                    sessionDao.delete(date)
                    return@withTransaction TrainingSession(date)
                }
                workoutDao.deleteForDate(date)
                if (snapshot.sets.isNotEmpty()) workoutDao.insertAll(snapshot.sets)
                settingDao.deleteForDate(date)
                snapshot.settings.forEach { settingDao.upsert(it) }
                if (snapshot.title != null) {
                    titleDao.upsert(snapshot.title)
                } else {
                    titleDao.deleteByDate(date)
                }
                orderDao.deleteForDate(date)
                if (snapshot.actionOrders.isNotEmpty()) {
                    orderDao.insertAll(snapshot.actionOrders)
                }
                val previousWorkoutSession = snapshot.previousWorkoutSession
                if (previousWorkoutSession != null) {
                    workoutSessionDao.upsert(previousWorkoutSession)
                } else {
                    workoutSessionDao.delete(date)
                }
                val previousTrainingSession = snapshot.previousTrainingSession
                if (previousTrainingSession != null) {
                    sessionDao.upsert(previousTrainingSession.copy(snapshotJson = null))
                } else {
                    sessionDao.delete(date)
                }
                previousTrainingSession?.toDomain(date) ?: TrainingSession(date)
            }
        }
}

private fun TrainingSessionEntity?.toDomain(date: Long): TrainingSession {
    if (this == null) return TrainingSession(date = date)
    val state = runCatching { TrainingSessionState.valueOf(state) }
        .getOrDefault(TrainingSessionState.IDLE)
    return TrainingSession(
        date = date,
        state = state,
        startTime = startTime,
        elapsedSeconds = elapsedSeconds,
        runningSince = runningSince,
    )
}

internal data class TrainingSessionSnapshot(
    val sets: List<WorkoutSetEntity>,
    val settings: List<ExerciseDaySettingEntity>,
    val title: DayTitleEntity?,
    val actionOrders: List<DayActionOrderEntity>,
    val previousWorkoutSession: WorkoutSessionEntity?,
    val previousTrainingSession: TrainingSessionEntity?,
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("sets", JSONArray().apply { sets.forEach { put(it.toJson()) } })
        root.put("settings", JSONArray().apply { settings.forEach { put(it.toJson()) } })
        root.put("actionOrders", JSONArray().apply { actionOrders.forEach { put(it.toJson()) } })
        root.putNullable("title", title?.let {
            JSONObject().apply {
                put("date", it.date)
                put("title", it.title)
            }
        })
        root.putNullable("previousWorkoutSession", previousWorkoutSession?.let {
            JSONObject().apply {
                put("date", it.date)
                put("startedAt", it.startedAt)
                put("lastActivityAt", it.lastActivityAt)
            }
        })
        root.putNullable("previousTrainingSession", previousTrainingSession?.let {
            JSONObject().apply {
                put("date", it.date)
                put("state", it.state)
                put("startTime", it.startTime)
                put("elapsedSeconds", it.elapsedSeconds)
                putNullable("runningSince", it.runningSince)
            }
        })
        return root.toString()
    }

    companion object {
        fun fromJson(raw: String?): TrainingSessionSnapshot? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val root = JSONObject(raw)
                TrainingSessionSnapshot(
                    sets = root.optJSONArray("sets").objects().map { it.toWorkoutSet() },
                    settings = root.optJSONArray("settings").objects().map { it.toDaySetting() },
                    actionOrders = root.optJSONArray("actionOrders").objects().map {
                        DayActionOrderEntity(
                            date = it.getLong("date"),
                            actionKey = it.getString("actionKey"),
                            sortOrder = it.getInt("sortOrder"),
                        )
                    },
                    title = root.optJSONObject("title")?.let {
                        DayTitleEntity(date = it.getLong("date"), title = it.getString("title"))
                    },
                    previousWorkoutSession = root.optJSONObject("previousWorkoutSession")?.let {
                        WorkoutSessionEntity(
                            date = it.getLong("date"),
                            startedAt = it.getLong("startedAt"),
                            lastActivityAt = it.getLong("lastActivityAt"),
                        )
                    },
                    previousTrainingSession = root.optJSONObject("previousTrainingSession")?.let {
                        TrainingSessionEntity(
                            date = it.getLong("date"),
                            state = it.getString("state"),
                            startTime = it.getLong("startTime"),
                            elapsedSeconds = it.getInt("elapsedSeconds"),
                            runningSince = it.nullableLong("runningSince"),
                            snapshotJson = null,
                        )
                    },
                )
            }.getOrNull()
        }
    }
}

private fun WorkoutSetEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("date", date)
    put("exerciseId", exerciseId)
    put("exerciseName", exerciseName)
    put("setType", setType.name)
    put("weightKg", weightKg)
    put("reps", reps)
    put("done", done)
    put("orderIndex", orderIndex)
    putNullable("note", note)
    putNullable("rpe", rpe)
}

private fun JSONObject.toWorkoutSet(): WorkoutSetEntity = WorkoutSetEntity(
    id = getLong("id"),
    date = getLong("date"),
    exerciseId = getLong("exerciseId"),
    exerciseName = getString("exerciseName"),
    setType = runCatching { SetType.valueOf(getString("setType")) }.getOrDefault(SetType.DEFAULT),
    weightKg = getDouble("weightKg"),
    reps = getInt("reps"),
    done = getBoolean("done"),
    orderIndex = getInt("orderIndex"),
    note = nullableString("note"),
    rpe = if (has("rpe") && !isNull("rpe")) optDouble("rpe").toFloat() else null,
)

private fun ExerciseDaySettingEntity.toJson(): JSONObject = JSONObject().apply {
    put("date", date)
    put("exerciseId", exerciseId)
    putNullable("restSeconds", restSeconds)
    put("recordType", recordType.name)
    put("orderIndex", orderIndex)
}

private fun JSONObject.toDaySetting(): ExerciseDaySettingEntity = ExerciseDaySettingEntity(
    date = getLong("date"),
    exerciseId = getLong("exerciseId"),
    restSeconds = nullableInt("restSeconds"),
    recordType = runCatching { ExerciseRecordType.valueOf(getString("recordType")) }
        .getOrDefault(ExerciseRecordType.WEIGHT_REPS),
    orderIndex = getInt("orderIndex"),
)

private fun DayActionOrderEntity.toJson(): JSONObject = JSONObject().apply {
    put("date", date)
    put("actionKey", actionKey)
    put("sortOrder", sortOrder)
}

private fun JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optJSONObject(it) }
}

private fun JSONObject.putNullable(key: String, value: Any?) {
    put(key, value ?: JSONObject.NULL)
}

private fun JSONObject.nullableLong(key: String): Long? =
    if (!has(key) || isNull(key)) null else optLong(key)

private fun JSONObject.nullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

private fun JSONObject.nullableString(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key)
