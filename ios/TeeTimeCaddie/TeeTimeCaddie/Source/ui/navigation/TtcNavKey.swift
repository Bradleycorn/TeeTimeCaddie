//
//  CdiNavKey.swift
//  Native-iOS
//
//  Created by Bradley Ball on 8/29/25.
//
import SwiftUI
import TeeTimeCaddieKit

/// A protocol that defines the requirements for all navigation destinations in the app.
///
/// `TtcNavKey` provides a unified interface for navigation destinations, enabling compile-time
/// safety, authentication enforcement, and feature toggle integration. All destinations in the
/// navigation system must conform to this protocol.
///
/// ## Core Requirements
/// - **View Building**: Each destination must know how to build its associated view
/// - **Authentication**: Destinations can declare if they require user authentication
/// - **Feature Toggles**: Destinations can be controlled by feature toggles for A/B testing
/// - **Identity**: A destination is its own identity. Two destinations are equal when they are the
///   same type with the same values
///
/// ## Protocol Conformance
/// The protocol extends `Hashable`, for storage in navigation stacks and for duplicate navigation
/// prevention. Conforming types rely on Swift's synthesized `Equatable` and `Hashable`, which
/// compare by value. Don't base equality on `hashValue`: different values can share a hash, and
/// payload-free enum cases of different types always do.
///
/// ## Usage Examples
/// ```swift
/// // Simple destination without parameters
/// struct SettingsDestination: TtcNavKey {
///     static let shared = SettingsDestination()
///
///     func destinationView(_ navigator: any Navigator, eventManager: EventManager) -> some View {
///         SettingsScreen(onBackClicked: { navigator.pop() })
///     }
/// }
///
/// // Feature-based destinations with parameters
/// enum ProfileDestinations: TtcNavKey {
///     case profile
///     case editProfile
///     case changePassword(userId: String)
///
///     var authRequired: Bool { true }
///
///     func destinationView(_ navigator: any Navigator, eventManager: EventManager) -> some View {
///         // Return appropriate view based on case
///     }
/// }
/// ```
protocol TtcNavKey: Hashable {
    
    /// The feature toggle that controls access to this destination.
    ///
    /// When set, the navigation system checks if the feature is enabled before
    /// allowing navigation. If the feature is disabled, navigation attempts are
    /// silently blocked.
    ///
    /// **Default**: `nil` - Most destinations are not controlled by feature toggles
    //var featureToggle: FeatureToggles? { get }
    
    /// The type of view that this destination produces.
    ///
    /// This associated type enables compile-time type safety while allowing
    /// different destinations to return different view types.
    associatedtype Screen: View

    /// Builds and returns the SwiftUI view for this destination.
    ///
    /// This method is called by the navigation system when the destination needs
    /// to be displayed. The view should be configured with appropriate navigation
    /// callbacks to enable user interactions.
    ///
    /// **Important**: Views should receive navigation callbacks rather than direct
    /// access to the Navigator instance to maintain separation of concerns. Do not pass
    /// the navigator into the view, or make it available as an environment object.
    ///
    /// - Parameters:
    ///   - navigator: The Navigator instance for creating navigation callbacks
    ///   - eventManager: For logging taps on controls the navigation layer owns, such as toolbar
    ///     buttons, which have no ViewModel to log through
    /// - Returns: The configured SwiftUI view for this destination
    ///
    /// ## Example Implementation
    /// ```swift
    /// func destinationView(_ navigator: any Navigator, eventManager: EventManager) -> some View {
    ///     ProfileScreen(
    ///         onEditClicked: { navigator.navigateToEditProfile() },
    ///         onBackClicked: { navigator.pop() }
    ///     )
    /// }
    /// ```
    @MainActor
    @ViewBuilder
    func destinationView(_ navigator: any Navigator, eventManager: EventManager) -> Screen
}

/// Default implementations for optional CdiNavKey properties.
///
/// These extensions provide sensible defaults for most navigation destinations,
/// allowing conforming types to only override the properties they need to customize.
extension TtcNavKey {
    /// Default implementation: destinations are not controlled by feature toggles.
    ///
    /// Override this property to return a specific `FeatureToggles` value for
    /// destinations that should be controlled by feature flags.
    //var featureToggle: FeatureToggles? { nil }
}

/// Type-erased wrapper for TtcNavKey that enables storage in heterogeneous collections.
///
/// Swift's type system prevents storing different types conforming to the same protocol
/// in the same collection when the protocol has associated types. `AnyTtcNavKey` solves
/// this limitation by wrapping any `TtcNavKey` conforming type in a concrete struct.
///
/// ## Why This Is Necessary
/// Without type erasure, navigation stacks couldn't store different destination types
/// together because Swift requires collections to have a single, known element type.
/// This wrapper maintains type safety while allowing flexible navigation stack storage.
///
/// ## Usage
/// The navigation system uses this wrapper internally. Extension methods on `Navigator`
/// provide both `any TtcNavKey` and `AnyTtcNavKey` overloads for developer convenience:
///
/// ```swift
/// // Both calls are equivalent - the first automatically wraps the destination
/// navigator.navigate(to: ProfileDestinations.profile)
/// navigator.navigate(to: AnyCdiNavKey(ProfileDestinations.profile))
/// ```
///
/// ## Hash and Equality
/// Two wrappers are equal when their destinations are the same type with the same values.
/// Destinations of different types are never equal, even when their hashes match.
struct AnyTtcNavKey: Hashable {
    /// The wrapped navigation destination.
    ///
    /// This property provides access to the underlying destination while maintaining
    /// type erasure. The navigation system uses this to call destination methods
    /// and access destination properties.
    let wrapped: any TtcNavKey

    /// The wrapped destination as an `AnyHashable`, whose equality checks the type as well as the
    /// value.
    private let hashable: AnyHashable

    /// Creates a type-erased wrapper around the specified navigation destination.
    ///
    /// - Parameter navKey: The destination to wrap
    init(_ navKey: any TtcNavKey) {
        self.wrapped = navKey
        self.hashable = AnyHashable(navKey)
    }

    func hash(into hasher: inout Hasher) {
        hashable.hash(into: &hasher)
    }

    static func == (lhs: AnyTtcNavKey, rhs: AnyTtcNavKey) -> Bool {
        lhs.hashable == rhs.hashable
    }
}
