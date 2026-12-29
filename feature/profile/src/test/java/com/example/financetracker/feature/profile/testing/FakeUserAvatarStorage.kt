package com.example.financetracker.feature.profile.testing

import com.example.financetracker.feature.profile.domain.profile.UserAvatarStorage
import java.io.IOException

/** Хранит историю сохранения и удаления аватаров для тестов профиля. */
class FakeUserAvatarStorage : UserAvatarStorage {
    val savedUris = mutableListOf<String>()
    val deletedPaths = mutableListOf<String>()
    var shouldFailSave: Boolean = false

    override suspend fun saveAvatarFromUri(sourceUri: String): String {
        if (shouldFailSave) throw IOException("Failed to save test avatar")
        savedUris += sourceUri
        return "/avatars/avatar_${savedUris.size}.jpg"
    }

    override suspend fun deleteAvatarFile(path: String?) {
        if (path != null) deletedPaths += path
    }
}
