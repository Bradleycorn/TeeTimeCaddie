//
//  EventStream.swift
//  TeeTimeCaddie
//

import Foundation
import Synchronization

/// One-shot events from a ViewModel to its screen, such as "the game was published, leave the
/// form". The Swift counterpart of the `Channel`-backed `events` flows on Android.
///
/// Each `for await` loop gets its own stream, so a screen that disappears and comes back starts
/// listening again. An event sent while nobody is listening is dropped: a result that arrives
/// after its screen has gone acts on nothing.
///
/// ```swift
/// .task {
///     for await event in viewModel.events {
///         switch event { ... }
///     }
/// }
/// ```
nonisolated final class EventStream<Event: Sendable>: AsyncSequence, Sendable {
    typealias Element = Event

    private let listeners = Mutex<[UUID: AsyncStream<Event>.Continuation]>([:])

    /// Starts a new listener. Events sent from now on reach it until its loop ends.
    func makeAsyncIterator() -> AsyncStream<Event>.Iterator {
        let (stream, continuation) = AsyncStream.makeStream(of: Event.self)
        let id = UUID()
        continuation.onTermination = { [weak self] _ in
            self?.listeners.withLock { _ = $0.removeValue(forKey: id) }
        }
        listeners.withLock { $0[id] = continuation }
        return stream.makeAsyncIterator()
    }

    /// Delivers `event` to everyone listening now, and to nobody else.
    func send(_ event: Event) {
        listeners.withLock { listeners in
            for continuation in listeners.values {
                continuation.yield(event)
            }
        }
    }

    /// Ends every current listener's loop once it has read what was already sent. A loop started
    /// afterwards listens as normal.
    func finish() {
        // Taken out first: finishing runs `onTermination`, which takes the lock itself.
        let current = listeners.withLock { listeners in
            defer { listeners.removeAll() }
            return Array(listeners.values)
        }
        current.forEach { $0.finish() }
    }
}
