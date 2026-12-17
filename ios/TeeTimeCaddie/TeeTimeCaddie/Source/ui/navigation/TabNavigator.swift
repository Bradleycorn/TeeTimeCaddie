//
//  TabNavigator.swift
//  TeeTimeCaddie
//
//  Created by Bradley Ball on 8/29/25.
//
import SwiftUI

/// The ``Navigator`` for the signed-in app: one back stack per ``AppTabs``.
///
/// `TabsNavView` owns it and renders each tab's stack through ``TabNavStack``. Switching tabs keeps
/// where you were in each one.
///
/// ## Behavior
/// - **Per-tab stacks**: each tab keeps its own history; ``backstack(for:)`` binds a named tab's.
/// - **Tabs as destinations**: navigating to an ``AppTabs`` value switches to that tab rather than
///   pushing anything.
/// - **No duplicate pushes**: navigating to the destination already on top does nothing.
///
/// Screens never see the navigator; they take callbacks, wired up in each destination's
/// `destinationView(_:eventManager:)`. See ``Navigator`` and ``TtcNavKey``.
///
/// ## Usage
/// ```swift
/// // Push onto the current tab's stack
/// navigator.navigateToGameDetails(id: game.id)
///
/// // Switch tabs, returning that tab to its root
/// navigator.navigate(to: AppTabs.profile, clearBackStack: true)
///
/// // Go back
/// navigator.pop()
/// ```
@MainActor
@Observable
final class TabNavigator: Navigator {
    /// All available tabs in the top level TabView, in bar order.
    ///
    /// Derived from the enum so adding a tab is one edit in ``AppTabs``, not two — a hand-kept list
    /// is how a tab ends up with a backstack but no tab bar entry, or the reverse.
    let tabs: [AppTabs] = AppTabs.allCases

    /// The currently selected tab.
    /// Use this as a binding for the TabView's selection.
    var currentTab: AppTabs
    
    /// Navigation stacks for each tab, mapping a tab to its backstack of destinations
    private var tabBackstacks: Dictionary<AppTabs, [AnyTtcNavKey]>

    /// The destination on screen in the selected tab, or nil at that tab's root.
    var currentDestination: AnyTtcNavKey? { currentBackstack.last }

    /// The navigation stack for the currently active tab
    private var currentBackstack: [AnyTtcNavKey] {
        get { tabBackstacks[currentTab]! }
        set { tabBackstacks[currentTab] = newValue }
    }
        
    /// Initializes a new TabNavigator with empty navigation stacks for each tab.
    ///
    /// Sets up the initial state with the first tab as the current tab and empty
    /// backstacks for all tabs.
    init() {
        let stacks: Dictionary<AppTabs, [AnyTtcNavKey]> = Dictionary(uniqueKeysWithValues: tabs.map { ($0, []) })
        let startDestination = tabs.first!
        tabBackstacks = stacks
        currentTab = startDestination
    }
        
    /// Returns a binding to the navigation stack for the specified tab.
    ///
    /// This method provides SwiftUI with access to the navigation state for a specific tab,
    /// enabling the NavigationStack to manage the backstack automatically.
    ///
    /// - Parameter tab: The tab whose backstack to retrieve
    /// - Returns: A binding to the tab's navigation stack
    /// - Note: Will trigger a fatal error if the tab doesn't have an associated backstack
    func backstack(for tab: AppTabs) -> Binding<[AnyTtcNavKey]> {
        guard let _ = tabBackstacks[tab] else { fatalError("No backstack found for tab \(tab)") }

        return Binding(
            get: { self.tabBackstacks[tab]! },
            set: { self.tabBackstacks[tab] = $0 }
        )
    }
        
    /// Navigates to the specified destination with optional backstack clearing.
    ///
    ///  While this method can be called directly, prefer using the overload that accepts
    ///  `any TtcNavKey` for better type safety and convenience.
    ///
    /// This is the core navigation method:
    /// - Tab switching (when destination is a tab)
    /// - Backstack management (appending to current tab's stack)
    /// - Duplicate navigation prevention
    ///
    /// - Parameters:
    ///   - navKey: The wrapped destination to navigate to
    ///   - clearBackStack: Whether to clear the current backstack before navigation
    func navigate(to navKey: AnyTtcNavKey, clearBackStack: Bool) {
        let key = navKey.wrapped
 
        // If we're already at the requested destination, do nothing
        if let tabKey = key as? AppTabs, tabKey == currentTab && !clearBackStack { return }
        if currentBackstack.last == navKey { return }
        
        // If the destination is a tab, switch to it
        if let tabKey = key as? AppTabs {
            if tabKey != currentTab {
                currentTab = tabKey
            }
        }
        
        // If we need to clear the backstack, do so
        if clearBackStack {
            clearbackstack()
        }
        
        // If the destination is NOT a tab, add it to the current tab's backstack
        if key as? AppTabs == nil {
            currentBackstack.append(navKey)
        }

    }

    /// Removes the topmost destination from the current tab's navigation stack.
    ///
    /// This is equivalent to tapping the back button in the navigation bar.
    /// If the backstack is empty, this method does nothing.
    func pop() {
        if !currentBackstack.isEmpty {
            currentBackstack.removeLast()
        }
    }
    
    /// Removes destinations from the navigation stack until reaching the specified destination.
    ///
    /// This method provides fine-grained control over navigation stack management by allowing
    /// you to pop multiple destinations at once to reach a specific target.
    ///
    /// - Parameters:
    ///   - key: The destination to pop up to
    ///   - inclusive: If `true`, also removes the target destination; if `false`, keeps it
    ///
    /// ## Examples
    /// ```swift
    /// // Pop back to New Game (keeping it in the stack)
    /// navigator.popUpTo(to: GamesDestinations.newGame, inclusive: false)
    ///
    /// // Pop back to and remove New Game
    /// navigator.popUpTo(to: GamesDestinations.newGame, inclusive: true)
    ///
    /// // Clear entire backstack (pop to tab root)
    /// navigator.popUpTo(to: AppTabs.games, inclusive: false)
    /// ```
    func popUpTo(to navKey: AnyTtcNavKey, inclusive: Bool) {
        let key = navKey.wrapped

        // if we're popping up to the current tab's root view, just clear the backstack.
        if let tabKey = key as? AppTabs, tabKey == currentTab {
            clearbackstack()
            return
        }
        
        if let index = currentBackstack.firstIndex(of: AnyTtcNavKey(key)) {
            currentBackstack.popUpTo(index: index, inclusive: inclusive)
        }
    }
    
    /// Removes all destinations from the current tab's navigation stack.
    ///
    /// This returns the user to the tab's root view by clearing all navigation history
    /// for the current tab. Other tabs' navigation stacks remain unchanged.
    func clearbackstack() {
        currentBackstack.removeAll()
    }
}
