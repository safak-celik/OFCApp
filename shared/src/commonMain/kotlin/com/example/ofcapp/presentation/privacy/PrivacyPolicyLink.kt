package com.example.ofcapp.presentation.privacy

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.privacy_policy_link
import org.jetbrains.compose.resources.stringResource

const val PRIVACY_POLICY_URL = "https://ofcapp.web.app/datenschutz/"

@Composable
fun PrivacyPolicyTextLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = stringResource(Res.string.privacy_policy_link),
        modifier = modifier.clickable { uriHandler.openUri(PRIVACY_POLICY_URL) },
        style = AppTextStyles.bodySmall(),
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
}
