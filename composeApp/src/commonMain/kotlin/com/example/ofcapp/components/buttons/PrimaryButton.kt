package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.preview_primary_button
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.wrapContentSize()) {
        val buttonColors =
            ButtonColors(
                contentColor = Color.Black,
                backgroundColor = Color(0xFF81C784),
                disabledContentColor = Color.Black,
                disabledBackgroundColor = Color.LightGray,
                pressedBackgroundColor = Color(0xFFA5D6A7),
            )
        BasicButton(
            modifier = modifier,
            text = text,
            buttonColors = buttonColors,
            enabled = enabled,
            onClick = onClick,
        )
    }
}

@Preview
@Composable
private fun PrimaryButtonPreview() {
    PrimaryButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.preview_primary_button),
        onClick = {},
    )
}
