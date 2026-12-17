package com.example.gymlog.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymlog.data.GymLogRepositories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 应用启动后的幂等数据整理任务；UI 不直接构造 Repository。 */
class AppStartupViewModel(application: Application) : AndroidViewModel(application) {
    private val trainingPlanRepository = GymLogRepositories.trainingPlan(application)
    private val exerciseAliasRepository = GymLogRepositories.exerciseAliases(application)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { trainingPlanRepository.matchUnmatchedPlanEntries() }
            runCatching { exerciseAliasRepository.seedXunjiAliasesIfNeeded() }
        }
    }
}
