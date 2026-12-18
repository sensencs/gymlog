package com.example.gymlog.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.gymlog.domain.model.MealType

/**
 * 饮食记录独立表：不进入 workout_sets，不影响训练容量/日历训练统计。
 * date 为 LocalDate.toEpochDay()；mealType 由 Room 以枚举名存为 TEXT。
 */
@Entity(
    tableName = "diet_record",
    indices = [
        Index("date"),
        Index("date", "mealType"),
    ],
)
data class DietRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: Long,
    val mealType: MealType,
    val foodName: String,
    val amount: String,
    val calories: Int? = null,
    val note: String? = null,
    val proteinGrams: Double? = null,
    @ColumnInfo(name = "fatG") val fatGrams: Double? = null,
    @ColumnInfo(name = "carbsG") val carbsGrams: Double? = null,
    @ColumnInfo(name = "fiberG") val fiberGrams: Double? = null,
    val sodiumMg: Double? = null,
)
