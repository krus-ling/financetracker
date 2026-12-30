package ru.krusling.limito.core.database.converters

import androidx.room.TypeConverter
import ru.krusling.limito.core.model.AccountType
import ru.krusling.limito.core.model.CategoryType
import ru.krusling.limito.core.model.TransactionType
import kotlin.reflect.typeOf

class DatabaseConverters {

    @TypeConverter
    fun fromAccountType(type: AccountType): String = type.name

    @TypeConverter
    fun toAccountType(value: String): AccountType {
        return try {
            AccountType.valueOf(value)
        } catch (_: IllegalArgumentException) {
            AccountType.CARD
        }
    }

    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType {
        return try {
            TransactionType.valueOf(value)
        } catch (_: IllegalArgumentException) {
            TransactionType.EXPENSE
        }
    }

    @TypeConverter
    fun fromCategoryType(type: CategoryType): String = type.name

    @TypeConverter
    fun toCategoryType(value: String): CategoryType {
        return try {
            CategoryType.valueOf(value)
        } catch (_: IllegalArgumentException) {
            CategoryType.EXPENSE
        }
    }
}