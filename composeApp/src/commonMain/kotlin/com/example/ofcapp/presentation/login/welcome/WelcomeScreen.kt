package com.example.ofcapp.presentation.login.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppTextStyles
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
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top)
    ) {
        Text(
            text = stringResource(Res.string.login_welcome_title),
            style = AppTextStyles.headlineMediumBold(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

        Text(
            style = AppTextStyles.bodyLarge(),
            textAlign = TextAlign.Center,
            text = "Schön, dass du hier bist! Registriere jetzt dein Team, um gemeinsam loszulegen. Falls deine Mannschaft bereits von einem Host erstellt wurde, kannst du dich direkt anmelden."
        )

        Spacer(modifier = Modifier.weight(1f))

        PrimaryButton(
            text = stringResource(Res.string.login_welcome_register_team),
            onClick = onRegisterTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(Res.string.login_welcome_existing_team),
            onClick = onExistingTeamClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview(){
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        WelcomeScreen(
            onRegisterTeamClick = {},
            onExistingTeamClick = {}
        )
    }
}
