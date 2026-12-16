package com.example.clubsrating.presentation.onboarding.googleanalytics

import com.example.clubsrating.base.BaseViewState

data class PrivacyConsentViewState(val isConsentResolved: Boolean, val isAnalyticsEnabled: Boolean) : BaseViewState {
    companion object {
        fun initial(
            isConsentResolved: Boolean,
            isAnalyticsEnabled: Boolean,
        ) = PrivacyConsentViewState(
            isConsentResolved = isConsentResolved,
            isAnalyticsEnabled = isAnalyticsEnabled,
        )
    }
}
