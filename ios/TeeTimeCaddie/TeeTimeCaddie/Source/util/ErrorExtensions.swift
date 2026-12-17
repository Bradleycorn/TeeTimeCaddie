//
//  ErrorExtensions.swift
//  TeeTimeCaddie
//
//  Created by Brad Ball on 8/8/23.
//

import Foundation
import TeeTimeCaddieKit

class UnknownException: TeeTimeCaddieException {
    let title: StringResource
    let displayMessage: StringResource
    let recoverySuggestion: StringResource?

    /// Always empty: the default messages this stands in for carry no `%s` placeholders.
    ///
    /// Declared explicitly because a Kotlin interface's default property getter does *not* survive
    /// the ObjC export — `TeeTimeCaddieException.messageArgs` has a default in Kotlin, but reaches
    /// Swift as a required protocol member.
    let messageArgs: [String] = []

    let error: Error
    let logInfo: KotlinMutableDictionary<NSString, AnyObject>
    let loggableType: LoggableExceptionTypes = .interop
        
    init(error: Error,
         title: StringResource,
         displayMessage: StringResource,
         recoverySuggestion: StringResource?,
         logInfo: [String:Any] = [:]) {
                
        self.error = error
        self.title = title
        self.displayMessage = displayMessage
        self.recoverySuggestion = recoverySuggestion

        let info = KotlinMutableDictionary<NSString, AnyObject>()
        info.addEntries(from: logInfo)
        self.logInfo = info
    }

    func getLogData() -> KotlinMutableDictionary<NSString, AnyObject> {
        logInfo
    }
}

extension Error {
    func asTeeTimeCaddieException(
        defaultTitle: StringResource = GR.strings().error_default_title,
        defaultMessage: StringResource = GR.strings().error_default_message,
        defaultRecoveryMessage: StringResource? = GR.strings().error_default_recovery
    ) -> TeeTimeCaddieException {
        
        guard let ex = (self as NSError).userInfo["KotlinException"] as? TeeTimeCaddieException else {
            AppModule.shared.eventManager().logError(error: self, errorType: .interop, data: ["reason": "Error from Kotlin was not a TeeTimeCaddieException"])
            return UnknownException(error: self, title: defaultTitle,  displayMessage: defaultMessage, recoverySuggestion: defaultRecoveryMessage)
        }
        return ex
    }
}
