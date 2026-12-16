package com.example.clubsrating.presentation.onboarding.googleanalytics

import com.example.clubsrating.base.BaseEvent

sealed interface PrivacyConsentEvent : BaseEvent {
    data object AcceptAnalytics : PrivacyConsentEvent

    data object DeclineAnalytics : PrivacyConsentEvent
}
