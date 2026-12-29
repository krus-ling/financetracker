package com.example.financetracker.feature.profile.domain.profile


interface UserAvatarStorage {
    /** Декодирует, обрезает до квадрата 512×512 и сохраняет фото в filesDir/avatars/. */
    suspend fun saveAvatarFromUri(sourceUri: String): String

    /** Безопасно удаляет файл аватара, если он лежит в папке avatars приложения. */
    suspend fun deleteAvatarFile(path: String?)
}