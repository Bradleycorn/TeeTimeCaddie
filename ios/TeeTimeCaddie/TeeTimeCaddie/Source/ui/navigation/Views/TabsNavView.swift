//
//  TabsNavView.swift
//  TeeTimeCaddie
//
//  Created by Bradley Ball on 9/14/25.
//
import SwiftUI
import TeeTimeCaddieKit

/// Top-level navigation for the **signed-in** app: the tab bar and a stack per tab.
///
/// `TabsNavView` creates the bottom tab bar interface.
///
/// ## Navigation Integration
/// State for the TabView is provided by the passed in `Navigator`.
///
/// The counterpart for the signed-out half is ``AuthNavView``. `TeeTimeCaddieView` picks between
/// the two by branching on `SessionState` — they are alternatives, never destinations of one
/// another. The Android twin is `NavBarNavDisplay`.
struct TabsNavView: View {

    /// The TabNavigator that manages navigation state and tab switching.
    ///
    /// Created here rather than passed in from the root. Where it is owned decides how long the tab
    /// stacks live: owned here, signing out discards them, instead of leaving a signed-out player's
    /// Games history waiting behind the credentials screen. The Android twin, `NavBarNavDisplay`,
    /// does the same.
    @State private var navigator = TabNavigator()

    private let eventManager: EventManager

    init(eventManager: EventManager = AppModule.shared.eventManager()) {
        self.eventManager = eventManager
    }

    /// The tab bar's selection, logging each tap. Only a tap goes through this binding: code that
    /// switches tabs sets `navigator.currentTab` directly, so it isn't counted as a click.
    private var tabSelection: Binding<AppTabs> {
        Binding(
            get: { navigator.currentTab },
            set: { tab in
                eventManager.logEvent(event: AnalyticsEvent.TabBarClick(tab: tab.analyticsTab))
                navigator.currentTab = tab
            }
        )
    }

    var body: some View {
        TabView(selection: tabSelection) {
            ForEach(navigator.tabs, id: \.self) { tab in
                TabNavStack(for: tab, navigator, eventManager: eventManager)
                    .tabItem {
                        Label(tab.iconText, icon: tab.icon)
                    }
            }
        }
    }
}
