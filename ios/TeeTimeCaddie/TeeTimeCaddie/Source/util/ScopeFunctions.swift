// Replicating https://github.com/JetBrains/kotlin/blob/master/libraries/stdlib/src/kotlin/util/Standard.kt in Swift

import Foundation

@inline(__always) func run<R>(block: () -> R) -> R {
    return block()
}

protocol ScopeFunc {}
extension ScopeFunc {

    @inline(__always) func `let`<R>(block: (Self) -> R) -> R {
        return block(self)
    }

    @inline(__always) func also(block: (Self) -> ()) -> Self {
        block(self)
        return self
    }
}

extension NSObject: ScopeFunc {}
