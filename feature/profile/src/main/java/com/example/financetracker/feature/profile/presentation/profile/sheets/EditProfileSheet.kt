package com.example.financetracker.feature.profile.presentation.profile.sheets

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import com.example.financetracker.core.uikit.components.feedback.AppSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.model.AppSettings
import com.example.financetracker.core.uikit.components.avatar.UserAvatar
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.components.input.AppTextField
import com.example.financetracker.core.uikit.components.sheet.AppFormBottomSheet
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import com.example.financetracker.feature.profile.R
import com.example.financetracker.feature.profile.presentation.profile.AvatarChange

/** Хранит черновик профиля до закрытия шторки и передаёт изменения на сохранение. */
@Composable
internal fun EditProfileSheet(
    initialName: String,
    initialAvatarPath: String?,
    isSaving: Boolean,
    onSave: (name: String, avatarChange: AvatarChange) -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
) {
    var draftName by rememberSaveable { mutableStateOf(initialName) }
    var pickedAvatarUri by rememberSaveable { mutableStateOf<String?>(null) }
    var isAvatarRemoved by rememberSaveable { mutableStateOf(false) }

    val previewAvatarModel = pickedAvatarUri ?: initialAvatarPath.takeUnless { isAvatarRemoved }
    val avatarChange = pickedAvatarUri?.let { AvatarChange.Replace(it) } ?: when {
        isAvatarRemoved && initialAvatarPath != null -> AvatarChange.Remove
        else -> AvatarChange.Keep
    }
    val hasUnsavedChanges = draftName.trim() != initialName.trim() ||
        avatarChange != AvatarChange.Keep

    val photoPickerLauncher = if (LocalInspectionMode.current) {
        null
    } else {
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                pickedAvatarUri = uri.toString()
                isAvatarRemoved = false
            }
        }
    }

    AppFormBottomSheet(
        title = stringResource(R.string.profile_edit_title),
        primaryButtonText = stringResource(R.string.profile_edit_save),
        cancelButtonText = stringResource(R.string.profile_edit_cancel),
        isPrimaryEnabled = !isSaving,
        hasUnsavedChanges = hasUnsavedChanges,
        animateImeResize = true,
        isOverlayActive = isSaving,
        showHeader = false,
        overlayContent = snackbarHostState?.let { hostState ->
            {
                AppSnackbarHost(
                    hostState = hostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
        onDismiss = onDismiss,
        onPrimaryClick = {
            snackbarHostState?.currentSnackbarData?.dismiss()
            onSave(draftName, avatarChange)
            // Экран закрывает шторку после подтверждения сохранения.
            false
        },
    ) { clearFocus ->
        EditProfileAvatar(
            avatarModel = previewAvatarModel,
            name = draftName,
            enabled = !isSaving,
            onPickPhoto = {
                clearFocus()
                photoPickerLauncher?.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRemovePhoto = {
                pickedAvatarUri = null
                isAvatarRemoved = true
            },
        )
        EditProfileName(
            name = draftName,
            enabled = !isSaving,
            onNameChange = { draftName = it.take(AppSettings.MAX_USER_NAME_LENGTH) },
        )
    }
}

private val ProfileCameraBadgeSize = 28.dp

/** Объединяет контуры аватара и бейджа камеры в одну область нажатия. */
private object ProfileAvatarPickerShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val badgeSize = with(density) { ProfileCameraBadgeSize.roundToPx().toFloat() }
        val badgeLeft = if (layoutDirection == LayoutDirection.Ltr) size.width - badgeSize else 0f
        val path = Path().apply {
            addOval(Rect(0f, 0f, size.width, size.height))
            addOval(Rect(badgeLeft, size.height - badgeSize, badgeLeft + badgeSize, size.height))
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun EditProfileAvatar(
    avatarModel: String?,
    name: String,
    enabled: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val appColors = MaterialTheme.appColors
    val pickPhotoDescription = stringResource(R.string.profile_edit_avatar_cd)

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(ProfileAvatarPickerShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onPickPhoto)
                .semantics { contentDescription = pickPhotoDescription },
        ) {
            UserAvatar(avatarModel = avatarModel, userName = name, size = 88.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(ProfileCameraBadgeSize)
                    .background(appColors.brand, CircleShape)
                    .border(2.dp, colors.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(AppIcons.Camera),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = appColors.onBrand,
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ProfilePhotoAction(
                label = stringResource(
                    if (avatarModel == null) R.string.profile_edit_pick_photo else R.string.profile_edit_replace_photo,
                ),
                iconRes = AppIcons.Camera,
                containerColor = appColors.primaryTint,
                contentColor = appColors.primaryAccent,
                enabled = enabled,
                onClick = onPickPhoto,
            )
            if (avatarModel != null) {
                ProfilePhotoAction(
                    label = stringResource(R.string.profile_edit_remove_photo),
                    iconRes = AppIcons.Delete,
                    containerColor = colors.errorContainer,
                    contentColor = colors.error,
                    enabled = enabled,
                    onClick = onRemovePhoto,
                )
            }
        }
    }
}

@Composable
private fun ProfilePhotoAction(
    label: String,
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.padding(end = 6.dp).size(16.dp),
        )
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EditProfileName(
    name: String,
    enabled: Boolean,
    onNameChange: (String) -> Unit,
) {
    AppTextField(
        value = name,
        onValueChange = onNameChange,
        label = stringResource(R.string.profile_edit_name_label),
        placeholder = stringResource(R.string.profile_edit_name_placeholder),
        enabled = enabled,
        singleLine = true,
        trailingIcon = if (name.isEmpty()) null else {
            {
                IconButton(onClick = { onNameChange("") }, enabled = enabled) {
                    Icon(
                        painter = painterResource(AppIcons.Close),
                        contentDescription = stringResource(R.string.profile_edit_clear_name_cd),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        supportingText = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_edit_name_helper),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        R.string.profile_edit_name_counter,
                        name.length,
                        AppSettings.MAX_USER_NAME_LENGTH,
                    ),
                    maxLines = 1,
                )
            }
        },
    )
}

@Preview(name = "Light", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun EditProfileSheetLightPreview() {
    FinancetrackerTheme {
        EditProfileSheet(
            initialName = "",
            initialAvatarPath = null,
            isSaving = false,
            onSave = { _, _ -> },
            onDismiss = {},
        )
    }
}

@Preview(name = "Dark", widthDp = 360, locale = "ru", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large font", widthDp = 360, locale = "ru", fontScale = 1.3f)
@Composable
private fun EditProfileSheetDarkPreview() {
    FinancetrackerTheme {
        EditProfileSheet(
            initialName = "Егор",
            initialAvatarPath = "/preview/avatar.jpg",
            isSaving = false,
            onSave = { _, _ -> },
            onDismiss = {},
        )
    }
}