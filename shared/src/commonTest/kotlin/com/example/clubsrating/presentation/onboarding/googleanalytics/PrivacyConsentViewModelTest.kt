package com.example.clubsrating.presentation.onboarding.googleanalytics

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrivacyConsentViewModelTest {
    private val settings = MapSettings()

    private fun viewModel() = PrivacyConsentViewModel(settings)

    @Test
    fun withoutAnAnswerTheQuestionIsOpenAndAnalyticsIsOff() {
        val state = viewModel().state
        assertFalse(state.isConsentResolved)
        assertFalse(state.isAnalyticsEnabled)
    }

    @Test
    fun acceptingEnablesAnalytics() {
        val viewModel = viewModel()
        viewModel.onEvent(PrivacyConsentEvent.AcceptAnalytics)
        assertTrue(viewModel.state.isConsentResolved)
        assertTrue(viewModel.state.isAnalyticsEnabled)
    }

    @Test
    fun decliningAnswersTheQuestionButKeepsAnalyticsOff() {
        val viewModel = viewModel()
        viewModel.onEvent(PrivacyConsentEvent.DeclineAnalytics)
        assertTrue(viewModel.state.isConsentResolved)
        assertFalse(viewModel.state.isAnalyticsEnabled)
    }

    @Test
    fun anAcceptedConsentSurvivesARestart() {
        viewModel().onEvent(PrivacyConsentEvent.AcceptAnalytics)
        assertTrue(viewModel().state.isAnalyticsEnabled)
    }

    @Test
    fun aDeclinedConsentIsNotAskedForAgainAfterARestart() {
        viewModel().onEvent(PrivacyConsentEvent.DeclineAnalytics)
        assertTrue(viewModel().state.isConsentResolved)
        assertFalse(viewModel().state.isAnalyticsEnabled)
    }

    @Test
    fun consentCanBeWithdrawn() {
        val viewModel = viewModel()
        viewModel.onEvent(PrivacyConsentEvent.AcceptAnalytics)
        viewModel.onEvent(PrivacyConsentEvent.DeclineAnalytics)
        assertFalse(viewModel().state.isAnalyticsEnabled)
    }
}
