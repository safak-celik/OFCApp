package com.example.clubsrating.feature.account.presentation

import com.example.clubsrating.feature.account.domain.ProviderResult
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import com.example.clubsrating.feature.account.domain.SignInProvider
import kotlinx.coroutines.CancellationException

/**
 * A Google/Apple sign-in the ViewModel asks the screen to run (the platform UI lives outside the ViewModel).
 * The id ties the result to this request, so a late result of an older request is ignored.
 */
internal data class ProviderRequest(val id: Long, val provider: SignInProvider)

/** Runs the platform sign-in for [provider]; any failure of the launcher becomes [ProviderResult.Failure]. */
internal suspend fun ProviderSignInLaunchers.launch(provider: SignInProvider): ProviderResult {
    val launcher = when (provider) {
        SignInProvider.GOOGLE -> google
        SignInProvider.APPLE -> apple
    } ?: return ProviderResult.Failure
    return try {
        launcher.signIn()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        ProviderResult.Failure
    }
}
