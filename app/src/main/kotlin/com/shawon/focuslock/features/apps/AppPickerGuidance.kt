package com.shawon.focuslock.features.apps

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object AppPickerGuidance {

    val pickerDefinition = TourDefinition(
        tourId = TourId.APP_PICKER,
        learnInfo = ScreenLearnInfo(
            title = "Essential Apps Picker",
            purpose = "Select which installed apps remain usable during focus sessions while all other apps stay blocked.",
            keyPoints = listOf(
                "Phone calls, default dialer, keyboards, clock/alarms, calculator, compass, and system file pickers are always exempt — no need to select them here.",
                "When editing defaults during an active session or locked routine, adding new apps is locked; you can only remove apps.",
                "Routines can either inherit your default Essential apps or save their own custom app list.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "ap_search",
                targetId = "picker_search",
                title = "Search Installed Apps",
                description = "Type an app name or package identifier to locate any launchable app on your phone without scrolling through the whole list.",
            ),
            TourStep(
                id = "ap_categories",
                targetId = "picker_categories",
                title = "Category Filters & Quick Actions",
                description = "Filter apps by category such as Productivity, Social, or Video, or use Select all and Clear to adjust your allowlist quickly.",
                onlyIfTargetVisible = true,
            ),
            TourStep(
                id = "ap_list",
                targetId = "picker_list",
                title = "Toggle Allowed Apps",
                description = "Checked apps stay open during focus sessions; unchecked apps are blocked. If adding new apps is locked because of an active commitment, only removing apps is permitted.",
            ),
            TourStep(
                id = "ap_done",
                targetId = "picker_done_bar",
                title = "Confirm & Save Selection",
                description = "Shows the total number of selected Essential apps. Tap Done to apply your changes before starting your session or saving your routine.",
            ),
        ),
    )
}
