package com.example.ofcapp.presentation.login.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.login_welcome_existing_team
import ofcapp.composeapp.generated.resources.login_welcome_register_team
import ofcapp.composeapp.generated.resources.login_welcome_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun WelcomeScreen(
    onRegisterTeamClick: () -> Unit,
    onExistingTeamClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(DimensionsImplementation.spacing.spacingM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(Res.string.login_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
        PrimaryButton(
            text = stringResource(Res.string.login_welcome_register_team),
            onClick = onRegisterTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        SecondaryButton(
            text = stringResource(Res.string.login_welcome_existing_team),
            onClick = onExistingTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
