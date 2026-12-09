//
//  FakeGamesRepository.swift
//  TeeTimeCaddieTests
//

import Foundation
import TeeTimeCaddieKit
@testable import TeeTimeCaddie

/// Fixed values the games tests share.
enum TestData {
    static let organizer = Player(
        id: "organizer",
        name: "Dana Park",
        email: "dana@golf.app",
        phone: "5025552345",
        photoUrl: nil
    )

    static let otherPlayer = Player(
        id: "other",
        name: "Sam Pruitt",
        email: "sam@golf.app",
        phone: "5025553456",
        photoUrl: nil
    )

    static let eventManager = EventManager.companion.getInstance(enableLogging: false)

    static func game(
        id: String = "game-1",
        course: String = "Pebble Beach",
        date: LocalDate = LocalDate(year: 2026, month: 6, day: 13),
        time: LocalTime = LocalTime(hour: 9, minute: 0, second: 0, nanosecond: 0),
        slots: Int32 = 4,
        organizer: Player = organizer
    ) -> Game {
        Game(
            id: id,
            organizerId: organizer.id,
            course: Course(id: course.lowercased(), name: course),
            date: date,
            teeTimes: [
                GameTeeTime(
                    time: time,
                    slots: slots,
                    players: [GamePlayer(playerId: organizer.id, name: organizer.name, phone: organizer.phone)]
                )
            ],
            invitees: []
        )
    }
}

/// A hand-written `GamesRepository` for ViewModel tests — the twin of the Android fake.
///
/// SKIE turns the Kotlin interface's suspend functions into `__`-prefixed async requirements; the
/// clean `publishGame(...)` callers use is an extension on top. Kotlin Flows can't be built from
/// Swift (see ``GamesListViewModelTests``), so the flow requirements trap.
final class FakeGamesRepository: GamesRepository {

    struct PublishRequest: Equatable {
        let organizerId: String
        let courseName: String
        let date: String
        let time: String
        let slots: Int32
        var inviteeNames: [String] = []
    }

    private(set) var games: [Game]
    private(set) var publishRequests: [PublishRequest] = []

    /// When set, ``__publishGame`` fails with this instead of publishing.
    var publishFailure: GameErrors?

    /// The stored spelling a published course comes back with. Defaults to the name as typed.
    var storedCourseName: (String) -> String = { $0.trimmingCharacters(in: .whitespaces) }

    init(games: [Game] = []) {
        self.games = games
    }

    func __publishGame(
        organizer: Player,
        courseName: String,
        date: LocalDate,
        time: LocalTime,
        slots: Int32,
        invitees: [NewInvitee]
    ) async throws -> TtcResult<Game> {
        publishRequests.append(PublishRequest(
            organizerId: organizer.id,
            courseName: courseName,
            date: date.description,
            time: time.description,
            slots: slots,
            inviteeNames: invitees.map(\.name)
        ))
        if let publishFailure {
            return failure(publishFailure)
        }
        let name = storedCourseName(courseName)
        let game = TestData.game(
            id: "game-\(publishRequests.count)",
            course: name,
            date: date,
            time: time,
            slots: slots,
            organizer: organizer
        )
        games.append(game)
        return TtcResultSuccess(data: game)
    }

    /// Kotlin's `Failure` is a `TtcResult<Nothing>`. Objective-C generics are erased at runtime,
    /// so viewing it as a `TtcResult<Game>` is exactly what Kotlin's covariance does.
    private func failure(_ error: GameErrors) -> TtcResult<Game> {
        TtcResultFailure(error: GameException(error: error, messageArgs: [], cause: nil)) as Any as! TtcResult<Game>
    }

    /// Each answer, in order: the game's id and whether it was a yes.
    private(set) var respondRequests: [(gameId: String, accept: Bool)] = []

    /// When set, ``__respondToInvite`` fails with this instead of answering.
    var respondFailure: GameErrors?

    /// When true, ``__respondToInvite`` and ``__recordResponse`` wait for ``releaseRequests()``
    /// before answering, so a test can see a request in flight.
    var holdsRequests = false
    private var heldRequests: [CheckedContinuation<Void, Never>] = []

    /// Returns once a request is being held.
    func untilARequestIsHeld() async {
        while heldRequests.isEmpty { await Task.yield() }
    }

    /// Lets every held request answer.
    func releaseRequests() {
        holdsRequests = false
        heldRequests.forEach { $0.resume() }
        heldRequests = []
    }

    private func holdIfAsked() async {
        guard holdsRequests else { return }
        await withCheckedContinuation { heldRequests.append($0) }
    }

    func __respondToInvite(gameId: String, player: Player, accept: Bool) async throws -> TtcResult<Game> {
        respondRequests.append((gameId, accept))
        await holdIfAsked()
        if let respondFailure {
            return failure(respondFailure)
        }
        if let game = games.first(where: { $0.id == gameId }) {
            return TtcResultSuccess(data: game)
        }
        return failure(.notFound)
    }

    /// Each answer the organizer recorded, in order: the game's id, the invitee's number and whether it was a yes.
    private(set) var recordRequests: [(gameId: String, inviteePhone: String, accept: Bool)] = []

    /// When set, ``__recordResponse`` fails with this instead of recording.
    var recordFailure: GameErrors?

    func __recordResponse(
        gameId: String,
        organizer: Player,
        inviteePhone: String,
        accept: Bool
    ) async throws -> TtcResult<Game> {
        recordRequests.append((gameId, inviteePhone, accept))
        await holdIfAsked()
        if let recordFailure {
            return failure(recordFailure)
        }
        if let game = games.first(where: { $0.id == gameId }) {
            return TtcResultSuccess(data: game)
        }
        return failure(.notFound)
    }

    func observeGames(player: Player) -> SkieSwiftFlow<TtcResult<NSArray>> {
        fatalError("Kotlin Flows can't be built from Swift; see GamesListViewModelTests.")
    }

    func observeGame(gameId: String) -> SkieSwiftFlow<TtcResult<Game>> {
        fatalError("Kotlin Flows can't be built from Swift; see GamesListViewModelTests.")
    }
}
