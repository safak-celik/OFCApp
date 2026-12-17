package com.example.clubsrating.feature.guidedtour.presentation

import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import org.jetbrains.compose.resources.StringResource

/** One step of a guided tour. The first step of a tour is its welcome, the last one finishes it. */
sealed interface TourStep {
    val tour: GuidedTour
    val destination: TourDestination
    val target: TourTarget?
    val title: StringResource
    val text: StringResource
}

val GuidedTour.steps: List<TourStep>
    get() = when (this) {
        GuidedTour.HOST -> HostTourStep.entries
        GuidedTour.PLAYER -> PlayerTourStep.entries
    }
