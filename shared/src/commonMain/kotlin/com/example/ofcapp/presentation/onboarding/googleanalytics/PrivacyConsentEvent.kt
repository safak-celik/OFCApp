package com.example.ofcapp.presentation.onboarding.googleanalytics

import com.example.ofcapp.base.BaseEvent

sealed interface PrivacyConsentEvent : BaseEvent {
    data object AcceptAnalytics : PrivacyConsentEvent

    data object DeclineAnalytics : PrivacyConsentEvent
}
