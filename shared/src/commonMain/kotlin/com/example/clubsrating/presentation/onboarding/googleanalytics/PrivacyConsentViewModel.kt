package com.example.clubsrating.presentation.onboarding.googleanalytics

import com.example.clubsrating.base.BaseViewModel
import com.russhwolf.settings.Settings

class PrivacyConsentViewModel(
    private val settings: Settings,
    initialState: PrivacyConsentViewState = PrivacyConsentViewState.initial(
        isConsentResolved = settings.getInt(KEY_ANALYTICS_CONSENT, CONSENT_UNKNOWN) != CONSENT_UNKNOWN,
        isAnalyticsEnabled = settings.getInt(KEY_ANALYTICS_CONSENT, CONSENT_UNKNOWN) == CONSENT_ACCEPTED,
    ),
) : BaseViewModel<PrivacyConsentViewState, PrivacyConsentEvent>(initialState = initialState) {
    override fun onEvent(event: PrivacyConsentEvent) {
        when (event) {
            PrivacyConsentEvent.AcceptAnalytics -> updateConsent(CONSENT_ACCEPTED)
            PrivacyConsentEvent.DeclineAnalytics -> updateConsent(CONSENT_DECLINED)
        }
    }

    private fun updateConsent(consentValue: Int) {
        settings.putInt(KEY_ANALYTICS_CONSENT, consentValue)
        updateState {
            copy(
                isConsentResolved = true,
                isAnalyticsEnabled = consentValue == CONSENT_ACCEPTED,
            )
        }
    }

    private companion object {
        const val KEY_ANALYTICS_CONSENT = "analytics_consent"
        const val CONSENT_UNKNOWN = -1
        const val CONSENT_DECLINED = 0
        const val CONSENT_ACCEPTED = 1
    }
}
