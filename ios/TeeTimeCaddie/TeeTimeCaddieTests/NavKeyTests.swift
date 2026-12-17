//
//  NavKeyTests.swift
//  TeeTimeCaddieTests
//

import XCTest
@testable import TeeTimeCaddie

@MainActor
final class NavKeyTests: XCTestCase {

    func testKeysOfTheSameTypeWithDifferentValuesAreNotEqual() {
        XCTAssertNotEqual(
            GamesDestinations.gameDetails(id: "a"),
            GamesDestinations.gameDetails(id: "b")
        )
        XCTAssertNotEqual(
            AnyTtcNavKey(GamesDestinations.gameDetails(id: "a")),
            AnyTtcNavKey(GamesDestinations.gameDetails(id: "b"))
        )
    }

    func testKeysWithTheSameValueAreEqual() {
        XCTAssertEqual(
            AnyTtcNavKey(GamesDestinations.gameDetails(id: "a")),
            AnyTtcNavKey(GamesDestinations.gameDetails(id: "a"))
        )
    }

    /// Payload-free enum cases at the same position hash identically whatever their type, so these
    /// two keys share a hash value.
    func testKeysOfDifferentTypesAreNotEqualEvenWhenTheirHashesMatch() {
        XCTAssertEqual(GamesDestinations.newGame.hashValue, AppTabs.profile.hashValue)
        XCTAssertNotEqual(AnyTtcNavKey(GamesDestinations.newGame), AnyTtcNavKey(AppTabs.profile))
    }

    func testPushingTwoDifferentGamesAddsTwoEntries() {
        let navigator = TabNavigator()

        navigator.navigateToGameDetails(id: "a")
        navigator.navigateToGameDetails(id: "b")

        XCTAssertEqual(navigator.backstack(for: .games).wrappedValue.count, 2)
    }

    func testPushingTheSameDestinationTwiceAddsOneEntry() {
        let navigator = TabNavigator()

        navigator.navigateToGameDetails(id: "a")
        navigator.navigateToGameDetails(id: "a")

        XCTAssertEqual(navigator.backstack(for: .games).wrappedValue.count, 1)
    }

    func testSwitchingTabsFromAPushedScreenChangesTheTab() {
        let navigator = TabNavigator()
        navigator.navigateToNewGame()

        navigator.navigate(to: AppTabs.profile)

        XCTAssertEqual(navigator.currentTab, .profile)
    }
}
