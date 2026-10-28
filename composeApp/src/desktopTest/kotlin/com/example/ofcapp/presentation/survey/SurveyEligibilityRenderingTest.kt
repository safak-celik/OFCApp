package com.example.ofcapp.presentation.survey

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.example.ofcapp.presentation.settings.ProfileThemeColorMode
import com.example.ofcapp.utils.AppTheme
import kotlin.test.Test
import kotlin.test.assertFalse

class SurveyEligibilityRenderingTest {
    @Test
    fun unresolvedEligibilityShowsLoadingInsteadOfTheRejectionOrSurvey() {
        val pending = SurveyScreenViewState.empty().copy(isCurrentUserEligibleForCurrentPoll = false)
        val loading = render(pending)

        assertFalse(loading.contentEquals(render(pending.copy(isEligibilityResolved = true))))
        assertFalse(
            loading.contentEquals(
                render(pending.copy(isEligibilityResolved = true, isCurrentUserEligibleForCurrentPoll = true)),
            ),
        )
    }

    private fun render(state: SurveyScreenViewState): ByteArray {
        val scene = ImageComposeScene(width = 780, height = 1000, density = Density(2f)) {
            AppTheme(ProfileThemeColorMode.GREEN, false) {
                SurveyScreenContent(state = state, onSubmit = {}, onRatingChanged = { _, _ -> })
            }
        }
        return try {
            scene.render(0L).close()
            scene.render(1_000_000_000L).use { image ->
                checkNotNull(image.encodeToData()).use { it.bytes }
            }
        } finally {
            scene.close()
        }
    }
}
