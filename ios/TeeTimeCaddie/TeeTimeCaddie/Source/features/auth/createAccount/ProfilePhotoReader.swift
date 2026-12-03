//
//  ProfilePhotoReader.swift
//  TeeTimeCaddie
//

import Foundation
import ImageIO
import UniformTypeIdentifiers

/// Turns a photo the person picked into JPEG bytes small enough to upload. The twin of Android's
/// `ProfilePhotoReader`.
///
/// Exists so image decoding stays out of the ViewModel and out of the KMP SDK: the SDK's
/// `completeSignUp` takes bytes, deliberately knowing nothing about how a platform produces them.
///
/// `PhotosPicker` hands back the original file — often a multi-megabyte HEIC thousands of pixels
/// square — for an image the app only ever draws at 88pt. Downscaling here keeps that off the wire
/// and out of storage, and makes the stored `avatar.jpg` a real JPEG.
nonisolated struct ProfilePhotoReader: Sendable {

    /// Reads `data` and returns it as a downscaled JPEG, or nil if it could not be read.
    ///
    /// Nil rather than a thrown error: a photo is optional, so a picture that won't decode should
    /// cost the person their photo, not their sign-up.
    ///
    /// Runs off the main actor; decoding a full-size camera photo is too slow for it.
    @concurrent
    func read(_ data: Data) async -> Data? {
        guard let image = decodeDownsampled(data) else { return nil }
        return encodeJPEG(image)
    }

    /// Decodes `data` with its longest side at most ``maxDimension``, never larger than the source.
    ///
    /// The thumbnail is decoded straight to the target size, so the full image is never held in
    /// memory. The transform option applies the photo's EXIF orientation, so a portrait photo comes
    /// out upright and the JPEG needs no orientation tag.
    private func decodeDownsampled(_ data: Data) -> CGImage? {
        let sourceOptions = [kCGImageSourceShouldCache: false] as CFDictionary
        guard let source = CGImageSourceCreateWithData(data as CFData, sourceOptions),
              CGImageSourceGetCount(source) > 0 else { return nil }

        // The thumbnail options would scale a small image *up* to the maximum, so cap the target at
        // the source's own size.
        let longestSide = Self.longestSide(of: source) ?? Self.maxDimension
        let thumbnailOptions = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceShouldCacheImmediately: true,
            kCGImageSourceThumbnailMaxPixelSize: min(longestSide, Self.maxDimension),
        ] as CFDictionary
        return CGImageSourceCreateThumbnailAtIndex(source, 0, thumbnailOptions)
    }

    private func encodeJPEG(_ image: CGImage) -> Data? {
        guard let output = CFDataCreateMutable(nil, 0),
              let destination = CGImageDestinationCreateWithData(
                  output, UTType.jpeg.identifier as CFString, 1, nil
              ) else { return nil }

        let options = [kCGImageDestinationLossyCompressionQuality: Self.jpegQuality] as CFDictionary
        CGImageDestinationAddImage(destination, image, options)
        guard CGImageDestinationFinalize(destination) else { return nil }
        return output as Data
    }

    private static func longestSide(of source: CGImageSource) -> Int? {
        guard let properties = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any],
              let width = properties[kCGImagePropertyPixelWidth] as? Int,
              let height = properties[kCGImagePropertyPixelHeight] as? Int else { return nil }
        return max(width, height)
    }

    /// Comfortably more than the 88pt the avatar is ever drawn at, even at 3x.
    ///
    /// Must match `MAX_DIMENSION` in Android's `ProfilePhotoReader`, so an avatar is the same size
    /// whichever platform uploaded it.
    static let maxDimension = 512

    /// Must match `JPEG_QUALITY` (85) in Android's `ProfilePhotoReader`, on ImageIO's 0–1 scale.
    static let jpegQuality = 0.85
}
