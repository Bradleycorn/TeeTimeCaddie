//
//  DataExtensions.swift
//  TeeTimeCaddie
//

import Foundation
import TeeTimeCaddieKit

extension Data {
    /// This data as a Kotlin `ByteArray`, for the SDK's photo parameter.
    ///
    /// Kotlin/Native exposes no bulk initialiser, so this fills element by element. Fine for the
    /// avatar, which ``ProfilePhotoReader`` has already shrunk to a 512px JPEG: about 80 KB copies in
    /// roughly 15 ms on a debug simulator build. A full-size camera photo takes seconds, so don't
    /// hand it anything that hasn't been through a reader like that.
    ///
    /// Lives here rather than in `ImageExtensions` because importing the SDK into that file makes
    /// `ImageResource` ambiguous — moko exports a type of the same name as the asset catalog's.
    func toKotlinByteArray() -> KotlinByteArray {
        let bytes = [UInt8](self)
        return KotlinByteArray(size: Int32(bytes.count)) { index in
            KotlinByte(value: Int8(bitPattern: bytes[Int(truncating: index)]))
        }
    }
}
