package com.example.financetracker.core.uikit.components.avatar

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.financetracker.core.uikit.components.icon.AppIcons
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import com.example.financetracker.core.uikit.theme.appColors
import java.io.File

@Composable
fun UserAvatar(
    avatarModel: Any?,
    userName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    borderColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentDescription: String? = null,
) {
    val appColors = MaterialTheme.appColors
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    val resolvedModel = remember(avatarModel) {
        when (avatarModel) {
            is String -> avatarModel.takeIf { it.isNotBlank() }?.let { path ->
                if (path.startsWith("content://") || path.startsWith("file://")) {
                    path
                } else File(path)
            }
            else -> avatarModel
        }
    }
    val initial = remember(userName) {
        val trimmed = userName.trim()
        if (trimmed.isEmpty()) null
        else Character.toChars(trimmed.codePointAt(0)).concatToString().uppercase()
    }
    val letterFontSize = with(LocalDensity.current) { (size * 0.42f).toSp() }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(appColors.primaryTint)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(
                text = initial,
                fontSize = letterFontSize,
                fontWeight = FontWeight.Bold,
                color = appColors.primaryAccent,
                maxLines = 1,
            )
        } else {
            Icon(
                painter = painterResource(AppIcons.Profile),
                contentDescription = if (resolvedModel == null) contentDescription else null,
                tint = appColors.primaryAccent,
                modifier = Modifier.size(size * 0.48f),
            )
        }

        if (!isPreview && resolvedModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(resolvedModel)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(name = "Light", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun UserAvatarPreview() {
    FinancetrackerTheme {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(avatarModel = null, userName = "", size = 44.dp)
            UserAvatar(avatarModel = null, userName = "Егор", size = 54.dp)
            UserAvatar(avatarModel = null, userName = "Егор", size = 88.dp)
        }
    }
}