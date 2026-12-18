package com.example.clubsrating.presentation.privacy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.privacy_policy_link
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.utils.AppTextStyles
import org.jetbrains.compose.resources.stringResource

const val PRIVACY_POLICY_URL = "https://clubsrating.web.app/datenschutz/"

@Composable
fun PrivacyPolicyTextLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = stringResource(Res.string.privacy_policy_link),
        modifier = modifier.focusRing(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { uriHandler.openUri(PRIVACY_POLICY_URL) },
        style = AppTextStyles.bodySmall(),
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
}
