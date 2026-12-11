//
//  GamesListViewModelTests.swift
//  TeeTimeCaddieTests
//

import XCTest
import TeeTimeCaddieKit
@testable import TeeTimeCaddie

/// The Swift twin of `GamesListViewModelTest.kt`.
///
/// The live stream isn't driven here: `observeGames` returns a Kotlin `Flow`, and SKIE gives Swift
/// no public way to build one, so a Swift fake can't serve it. What the tab shows for a given set of
/// games, invitations included, is `toGamesListUiState`, which the SDK tests cover.
@MainActor
final class GamesListViewModelTests: XCTestCase {

    func testStartsLoading() {
        let viewModel = GamesListViewModel(
            gamesRepository: FakeGamesRepository(),
            currentPlayer: { TestData.organizer },
            eventManager: TestData.eventManager
        )

        XCTAssertTrue(viewModel.uiState is GamesListUiStateLoading)
    }

    func testAddGameClickIsLoggedWithItsSource() {
        let analytics = RecordingEventManager()
        let viewModel = GamesListViewModel(
            gamesRepository: FakeGamesRepository(),
            currentPlayer: { TestData.organizer },
            eventManager: analytics.eventManager
        )

        viewModel.onAddGameClick(from: .addButton)
        viewModel.onAddGameClick(from: .emptyList)

        XCTAssertEqual(analytics.events, [
            AnalyticsEvent.AddGameClick(source: .addButton),
            AnalyticsEvent.AddGameClick(source: .emptyList),
        ])
    }

    // MARK: Retrying a failed load

    func testRetryIsLogged() {
        let analytics = RecordingEventManager()
        let viewModel = GamesListViewModel(
            gamesRepository: FakeGamesRepository(),
            currentPlayer: { TestData.organizer },
            eventManager: analytics.eventManager
        )

        viewModel.onRetry()

        XCTAssertEqual(analytics.events, [AnalyticsEvent.GamesListRetryClick.shared])
    }

    func testRetryShowsLoadingAndStartsAnotherLoad() {
        let viewModel = GamesListViewModel(
            gamesRepository: FakeGamesRepository(),
            currentPlayer: { TestData.organizer },
            eventManager: TestData.eventManager
        )
        let attempt = viewModel.loadAttempt

        viewModel.onRetry()

        XCTAssertTrue(viewModel.uiState is GamesListUiStateLoading)
        XCTAssertEqual(viewModel.loadAttempt, attempt + 1)
    }

    // MARK: Answering invitations

    private func invite(id: String = "game-1", course: String = "Pebble Beach") -> InviteRowUiState {
        InviteRowUiState(id: id, course: course, dateAndTime: InviteRowUiStateKt.previewInviteRowUiState.dateAndTime, players: [], isFull: false)
    }

    private func answeringViewModel(_ repository: FakeGamesRepository, _ toastPresenter: TtcToastPresenter) -> GamesListViewModel {
        GamesListViewModel(
            gamesRepository: repository,
            currentPlayer: { TestData.otherPlayer },
            eventManager: TestData.eventManager,
            toastPresenter: toastPresenter
        )
    }

    func testAYesIsSentAndConfirmedWithTheCourse() async {
        let repository = FakeGamesRepository(games: [TestData.game(course: "Pebble Beach")])
        let toastPresenter = TtcToastPresenter()

        await answeringViewModel(repository, toastPresenter).onAnswerInvite(invite(), accept: true)

        XCTAssertEqual(repository.respondRequests.map(\.gameId), ["game-1"])
        XCTAssertEqual(repository.respondRequests.map(\.accept), [true])
        XCTAssertEqual(toastPresenter.message, "Pebble Beach confirmed")
    }

    func testANoIsConfirmedWithoutTheCourse() async {
        let repository = FakeGamesRepository(games: [TestData.game()])
        let toastPresenter = TtcToastPresenter()

        await answeringViewModel(repository, toastPresenter).onAnswerInvite(invite(), accept: false)

        XCTAssertEqual(toastPresenter.message, "Invite declined")
    }

    func testAYesThatLosesTheLastSlotSaysTheGameJustFilledUp() async {
        let repository = FakeGamesRepository(games: [TestData.game()])
        repository.respondFailure = .gameFull
        let toastPresenter = TtcToastPresenter()

        await answeringViewModel(repository, toastPresenter).onAnswerInvite(invite(), accept: true)

        XCTAssertEqual(toastPresenter.message, "This game just filled up")
    }

    func testAnyOtherFailureShowsItsOwnMessage() async {
        let toastPresenter = TtcToastPresenter()

        await answeringViewModel(FakeGamesRepository(), toastPresenter).onAnswerInvite(invite(), accept: true)

        XCTAssertEqual(toastPresenter.message, GameErrors.notFound.message.localized())
    }

    func testEachTapOnYesOrNoIsLoggedOnceWithItsResponseAndSource() async {
        let analytics = RecordingEventManager()
        let viewModel = GamesListViewModel(
            gamesRepository: FakeGamesRepository(games: [TestData.game()]),
            currentPlayer: { TestData.otherPlayer },
            eventManager: analytics.eventManager,
            toastPresenter: TtcToastPresenter()
        )

        await viewModel.onAnswerInvite(invite(), accept: true)
        await viewModel.onAnswerInvite(invite(), accept: false)

        XCTAssertEqual(analytics.events, [
            AnalyticsEvent.AnswerInviteClick(response: .yes, source: .gamesList),
            AnalyticsEvent.AnswerInviteClick(response: .no, source: .gamesList),
        ])
    }

    func testTheClickIsLoggedEvenWhenTheAnswerFails() async {
        let analytics = RecordingEventManager()
        let repository = FakeGamesRepository(games: [TestData.game()])
        repository.respondFailure = .gameFull
        let viewModel = GamesListViewModel(
            gamesRepository: repository,
            currentPlayer: { TestData.otherPlayer },
            eventManager: analytics.eventManager,
            toastPresenter: TtcToastPresenter()
        )

        await viewModel.onAnswerInvite(invite(), accept: true)

        XCTAssertEqual(analytics.events, [AnalyticsEvent.AnswerInviteClick(response: .yes, source: .gamesList)])
    }

    func testATapIsLoggedEvenWhenNothingCanBeSent() async {
        let analytics = RecordingEventManager()
        let repository = FakeGamesRepository(games: [TestData.game()])
        let viewModel = GamesListViewModel(
            gamesRepository: repository,
            currentPlayer: { nil },
            eventManager: analytics.eventManager,
            toastPresenter: TtcToastPresenter()
        )

        await viewModel.onAnswerInvite(invite(), accept: true)

        XCTAssertTrue(repository.respondRequests.isEmpty)
        XCTAssertEqual(analytics.events, [AnalyticsEvent.AnswerInviteClick(response: .yes, source: .gamesList)])
    }

    func testASecondTapWhileTheAnswerIsOnItsWayIsNeitherSentNorLogged() async {
        let analytics = RecordingEventManager()
        let repository = FakeGamesRepository(games: [TestData.game()])
        repository.holdsRequests = true
        let viewModel = GamesListViewModel(
            gamesRepository: repository,
            currentPlayer: { TestData.otherPlayer },
            eventManager: analytics.eventManager,
            toastPresenter: TtcToastPresenter()
        )

        let first = Task { await viewModel.onAnswerInvite(invite(), accept: true) }
        await repository.untilARequestIsHeld()
        await viewModel.onAnswerInvite(invite(), accept: true)
        repository.releaseRequests()
        await first.value

        XCTAssertEqual(repository.respondRequests.map(\.gameId), ["game-1"])
        XCTAssertEqual(analytics.events, [AnalyticsEvent.AnswerInviteClick(response: .yes, source: .gamesList)])
    }
}
