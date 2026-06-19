package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_host_hint
import ofcapp.composeapp.generated.resources.availability_host_start_prepare
import ofcapp.composeapp.generated.resources.availability_host_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun HostStartFlowEntryCard(
    isStartLoading: Boolean,
    onStartSetup: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        Icon(
            modifier = Modifier.size(width = 200.dp, height = 200.dp),
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = if (isSystemInDarkTheme()) AppColors.PrimaryGreenDark else AppColors.PrimaryGreen,
        )
        Text(
            text = stringResource(Res.string.availability_host_title),
            style = AppTextStyles.titleMediumSemiBold(),
            textAlign = TextAlign.Center,
        )

        Text(
            text = stringResource(Res.string.availability_host_hint),
            style = AppTextStyles.bodyMedium(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.availability_host_start_prepare),
            onClick = onStartSetup,
            enabled = !isStartLoading,
        )
    }
}

@Preview
@Composable
private fun HostStartFlowEntryCardPreview() {
    HostStartFlowEntryCard(
        isStartLoading = false,
        onStartSetup = {},
    )
}
