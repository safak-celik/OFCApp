package com.example.clubsrating.presentation.teamcalendar

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.domain.model.teamcalendar.CalendarExportData
import kotlinx.datetime.LocalDate

data class CreateEventDraft(
    val date: LocalDate? = null,
    val type: CalendarEventType = CalendarEventType.TRAINING,
    val hour: Int = 20,
    val minute: Int = 0,
)

data class TeamCalendarScreenViewState(
    val currentUserId: String? = null,
    val allEvents: List<CalendarEventUiModel> = emptyList(),
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val isCreateSheetOpen: Boolean = false,
    val createDraft: CreateEventDraft = CreateEventDraft(),
    val isCreating: Boolean = false,
    val createErrorMessage: String? = null,
    val createFailure: AppError? = null,
    val participantsEventId: String? = null,
    val detailsEventId: String? = null,
    val pendingNotificationEventId: String? = null,
    val notificationEventUnavailable: Boolean = false,
    val pendingDeletionId: String? = null,
    val isDeleting: Boolean = false,
    val pendingReactionIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val loadError: AppError? = null,
    val actionFailure: ActionFailure? = null,
    val calendarExportRequest: CalendarExportData? = null,
    val calendarExportError: CalendarExportFailure? = null,
) : BaseViewState
