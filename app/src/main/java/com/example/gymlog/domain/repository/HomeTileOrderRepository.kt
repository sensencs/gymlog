package com.example.gymlog.domain.repository

import com.example.gymlog.domain.model.HomeTile
import kotlinx.coroutines.flow.Flow

/** 主页磁贴顺序的唯一持久化入口；排序规则在 HomeTile.kt 纯函数中集中定义。 */
interface HomeTileOrderRepository {
    val order: Flow<List<HomeTile>>

    suspend fun move(from: HomeTile, target: HomeTile): List<HomeTile>
}
