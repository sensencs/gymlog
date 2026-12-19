package com.example.gymlog.data

import com.example.gymlog.data.local.HomeTileOrderDao
import com.example.gymlog.data.local.HomeTileOrderEntity
import com.example.gymlog.domain.model.HomeTile
import com.example.gymlog.domain.model.moveHomeTile
import com.example.gymlog.domain.model.normalizeHomeTileOrder
import com.example.gymlog.domain.repository.HomeTileOrderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomHomeTileOrderRepository(
    private val dao: HomeTileOrderDao,
) : HomeTileOrderRepository {
    override val order: Flow<List<HomeTile>> = dao.observeAll()
        .map { rows -> rows.mapNotNull { HomeTile.entries.firstOrNull { tile -> tile.name == it.tileId } } }
        .map(::normalizeHomeTileOrder)
        .distinctUntilChanged()

    override suspend fun move(from: HomeTile, target: HomeTile): List<HomeTile> =
        withContext(Dispatchers.IO) {
            val persistedRows = dao.getAll()
            val persisted = persistedRows.mapNotNull { row ->
                HomeTile.entries.firstOrNull { it.name == row.tileId }
            }
            val next = moveHomeTile(persisted, from, target)
            val canonical = next.mapIndexed { index, tile ->
                HomeTileOrderEntity(tileId = tile.name, position = index)
            }
            if (persistedRows != canonical) {
                dao.replaceAll(canonical)
            }
            next
        }

    override suspend fun reorder(ordered: List<HomeTile>): List<HomeTile> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeHomeTileOrder(ordered)
            val canonical = normalized.mapIndexed { index, tile ->
                HomeTileOrderEntity(tileId = tile.name, position = index)
            }
            if (dao.getAll() != canonical) {
                dao.replaceAll(canonical)
            }
            normalized
        }
}
