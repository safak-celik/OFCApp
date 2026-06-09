package com.example.ofcapp.screens.onboarding.googleanalytics

import com.example.ofcapp.base.BaseViewState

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
