package com.example.gymlog.domain.usecase

import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/**
 * AI 对话上下文组装：仅在用户点击发送时调用。
 * 训练/计划复用现有报告生成；饮食/体重/有氧复用现有 Repository Flow 与统计聚合 UseCase。
 * 本类只组合结果并格式化，不直接访问 DAO，也不发起网络请求。
 */
class BuildAiChatContextUseCase(
    private val trainingReport: BuildAiAnalysisReportUseCase,
    private val getDietMacroSummary: GetDietMacroSummaryUseCase,
    private val observeDietTrend: ObserveDietNutritionTrendUseCase,
    private val observeWeightCurve: ObserveWeightCurveUseCase,
    private val observeLatestWeight: ObserveLatestWeightUseCase,
    private val observeAerobicStats: ObserveAerobicStatsUseCase,
    private val buildPrompt: BuildAiSendPromptUseCase,
) {
    suspend operator fun invoke(startDate: LocalDate, endDate: LocalDate): String = coroutineScope {
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()
        val reportAsync = async { trainingReport(startDate, endDate) }
        val dietTotalsAsync = async { getDietMacroSummary.range(startEpoch, endEpoch) }
        val dietTrendAsync = async { observeDietTrend(startEpoch, endEpoch).first() }
        val weightPointsAsync = async { observeWeightCurve(startDate, endDate).first() }
        val latestWeightAsync = async { observeLatestWeight().first() }
        val aerobicStatsAsync = async { observeAerobicStats(startDate, endDate).first() }
        val contextText = buildAiChatContextText(
            startDate = startDate,
            endDate = endDate,
            trainingReport = reportAsync.await(),
            dietTotals = dietTotalsAsync.await(),
            dietTrend = dietTrendAsync.await(),
            weightPoints = weightPointsAsync.await(),
            latestWeight = latestWeightAsync.await(),
            aerobicStats = aerobicStatsAsync.await(),
        )
        buildPrompt(contextText)
    }
}
