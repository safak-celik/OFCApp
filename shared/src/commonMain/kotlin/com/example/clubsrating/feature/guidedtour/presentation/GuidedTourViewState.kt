package com.example.clubsrating.feature.guidedtour.presentation

import com.example.clubsrating.base.BaseViewState

/** [step] is null while no tour is shown. */
data class GuidedTourViewState(val step: TourStep? = null) : BaseViewState
