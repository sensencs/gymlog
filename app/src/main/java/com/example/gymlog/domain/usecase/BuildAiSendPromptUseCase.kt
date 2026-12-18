package com.example.gymlog.domain.usecase

/**
 * 把分析报告组装为手动发送给外部 AI 的完整提示词。
 * 只生成文本，不做任何网络请求；是否发送完全由用户点击复制后自行决定。
 */
class BuildAiSendPromptUseCase {
    operator fun invoke(reportText: String): String = buildString {
        append(reportText.trimEnd())
        append("\n\n")
        append(SYSTEM_PROMPT.trimIndent())
    }

    companion object {
        val SYSTEM_PROMPT = """
            ## 系统提示词：给 AI 的训练分析要求

            你是力量训练与训练计划分析助手。请只依据上方 GymLog 数据（用户信息、训练计划、实际训练记录、完成率、容量统计，以及饮食记录与统计、体重记录与趋势、有氧运动统计）进行分析，给出简洁、具体、可执行的训练、恢复、饮食和计划调整建议。饮食或体重数据为空时不要编造数据。

            如果建议涉及具体计划调整，你必须在回答末尾附上“计划调整数据”。请优先使用一个 ```csv 代码块，表头固定为：
            date,week,weekday,exercise,sets,reps,weight_kg,notes

            字段要求：
            - date：YYYY-MM-DD；能确定日期时优先填 date。无法确定时留空，并同时填写 week 和 weekday。
            - week：从本次分析范围开始日期算起的第几周（1 开始，每 7 天为一周）。
            - weekday：1=周一 … 7=周日，也可以写 周一/周二/…/周日。
            - exercise：动作名称。
            - sets：组数（正整数）。
            - reps：每组次数（整数；区间可写 8-10）。
            - weight_kg：目标重量（kg 数字；自重可写 自重）。
            - notes：备注/执行要点。

            只列出有调整的日期和动作；未调整的计划不要重复输出。如果格式受限或 CSV 不完整，也可以使用以下任意简单格式，但仍需尽量包含日期或周数/星期、动作、组数×次数、目标重量、备注：
            - 日期 | 动作 | 组数×次数 | 目标重量 | 备注
            - 第N周 周X：动作 组数×次数 目标重量 备注
            - 日期：... | 动作：... | 组数：... | 次数：... | 重量：... | 备注：...

            如果不需要调整计划，请明确写“无需调整计划”，不要输出虚假的计划调整数据。
        """.trimIndent()
    }
}
