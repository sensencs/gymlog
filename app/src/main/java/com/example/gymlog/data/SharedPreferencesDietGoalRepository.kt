package com.example.gymlog.data

import android.content.Context
import android.content.SharedPreferences
import com.example.gymlog.domain.model.DietGoals
import com.example.gymlog.domain.repository.DietGoalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** 饮食目标存于 SharedPreferences（与饮水目标共用偏好）；监听变化以便主页与饮食页同步。 */
class SharedPreferencesDietGoalRepository(context: Context) : DietGoalRepository {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(GymLogSettings.PREFS_NAME, Context.MODE_PRIVATE)

    override fun observeGoals(): Flow<DietGoals> = callbackFlow {
        send(GymLogSettings.dietGoals(appContext))
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in GymLogSettings.DIET_GOAL_KEYS) {
                trySend(GymLogSettings.dietGoals(appContext))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    override suspend fun saveGoals(goals: DietGoals) {
        withContext(Dispatchers.IO) {
            GymLogSettings.setDietGoals(appContext, goals)
        }
    }
}
