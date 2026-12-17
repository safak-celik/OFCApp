package com.example.clubsrating.feature.hosttour.presentation

import com.example.clubsrating.base.BaseViewState

/** [step] is null while no tour is shown. */
data class HostTourViewState(val step: HostTourStep? = null) : BaseViewState
