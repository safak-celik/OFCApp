package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKitUI.EKEventEditViewAction
import platform.EventKitUI.EKEventEditViewController
import platform.EventKitUI.EKEventEditViewDelegateProtocol
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
private class CalendarEditor :
    NSObject(),
    EKEventEditViewDelegateProtocol {
    private val store = EKEventStore()
    private var editor: EKEventEditViewController? = null

    fun open(event: CalendarExportEvent) {
        check(editor == null) { "Calendar editor is already open" }
        var presenter = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .filter { it.activationState == UISceneActivationStateForegroundActive }
            .firstNotNullOfOrNull { scene ->
                scene.windows.filterIsInstance<UIWindow>().firstOrNull { it.isKeyWindow() }?.rootViewController
            } ?: error("No active window")
        while (presenter.presentedViewController != null) {
            presenter = presenter.presentedViewController!!
        }
        val calendarEvent = EKEvent.eventWithEventStore(store).apply {
            title = event.title
            startDate = NSDate.dateWithTimeIntervalSince1970(event.startMillis / 1000.0)
            endDate = NSDate.dateWithTimeIntervalSince1970(event.endMillis / 1000.0)
            timeZone = NSTimeZone.timeZoneWithName(event.timeZoneId) ?: error("Invalid time zone")
        }
        val controller = EKEventEditViewController().apply {
            eventStore = store
            this.event = calendarEvent
            editViewDelegate = this@CalendarEditor
        }
        editor = controller
        presenter.presentViewController(controller, animated = true, completion = null)
    }

    override fun eventEditViewController(
        controller: EKEventEditViewController,
        didCompleteWithAction: EKEventEditViewAction,
    ) {
        controller.dismissViewControllerAnimated(true) { editor = null }
    }
}

private val calendarEditor = CalendarEditor()

@Composable
internal actual fun rememberCalendarExporter(): ((CalendarExportEvent) -> Unit)? = remember {
    { event -> calendarEditor.open(event) }
}
