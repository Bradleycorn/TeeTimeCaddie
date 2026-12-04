import Foundation
import Factory
import TeeTimeCaddieKit

final class AuthModule: SharedContainer {
    static let shared = AuthModule()
    var manager = ContainerManager()
        
    var authRepository: Factory<AuthRepository> {
        self { AppModule.shared.teeTimeCaddieSdk().authRepository }
            .singleton
    }

    var playerRepository: Factory<PlayerRepository> {
        self { AppModule.shared.teeTimeCaddieSdk().playerRepository }
            .singleton
    }

    /// The SDK holds this as a lazy singleton, so `.singleton` here mirrors Hilt rather than being
    /// what guarantees a single `sessionState` flow.
    var sessionManager: Factory<SessionManager> {
        self { AppModule.shared.teeTimeCaddieSdk().sessionManager }
            .singleton
    }

    /// Stateless, so `.singleton` only mirrors Hilt's `@Singleton` on Android's twin.
    var profilePhotoReader: Factory<ProfilePhotoReader> {
        self {
            ProfilePhotoReader(
                maxDimension: Int(PlayerPhoto.shared.MAX_DIMENSION),
                jpegQuality: Double(PlayerPhoto.shared.JPEG_QUALITY) / 100
            )
        }
        .singleton
    }
}
