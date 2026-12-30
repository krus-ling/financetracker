package ru.krusling.limito.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.krusling.limito.core.model.CategoryType

@Entity(tableName = "categories")
data class CategoryEntity (
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: CategoryType,
    val iconRes: String,
    val budgetLimit: Long? = null,
    val isSystem: Boolean = false,
    val isHidden: Boolean = false,
)