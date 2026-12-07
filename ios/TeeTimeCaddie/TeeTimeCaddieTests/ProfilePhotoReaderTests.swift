//
//  ProfilePhotoReaderTests.swift
//  TeeTimeCaddieTests
//

import ImageIO
import UniformTypeIdentifiers
import XCTest
@testable import TeeTimeCaddie

final class ProfilePhotoReaderTests: XCTestCase {

    private let reader = ProfilePhotoReader(maxDimension: 512, jpegQuality: 0.85)

    /// A 12 MP photo of noise, which compresses badly, so the file is well over the SDK's 5 MB cap.
    func testALargePhotoBecomesASmallJPEG() async throws {
        let original = try encode(noiseImage(width: 4000, height: 3000), as: .jpeg, quality: 1)
        XCTAssertGreaterThan(original.count, 5 * 1024 * 1024, "the test photo should exceed the cap")

        let result = await reader.read(original)
        let jpeg = try XCTUnwrap(result)

        XCTAssertTrue(jpeg.starts(with: [0xFF, 0xD8, 0xFF]), "output should be a JPEG")
        XCTAssertEqual(try pixelSize(of: jpeg).width, 512)
        XCTAssertEqual(try pixelSize(of: jpeg).height, 384, "aspect ratio should be kept")
        XCTAssertLessThan(jpeg.count, 1024 * 1024)
    }

    func testAPortraitPhotoIsScaledByItsLongestSide() async throws {
        let original = try encode(noiseImage(width: 1500, height: 3000), as: .png)

        let result = await reader.read(original)
        let jpeg = try XCTUnwrap(result)

        XCTAssertEqual(try pixelSize(of: jpeg).width, 256)
        XCTAssertEqual(try pixelSize(of: jpeg).height, 512)
    }

    /// Photos from the camera are stored sideways with an EXIF orientation; the output is upright.
    func testTheOrientationIsApplied() async throws {
        let original = try encode(
            noiseImage(width: 400, height: 200),
            as: .jpeg,
            properties: [kCGImagePropertyOrientation: CGImagePropertyOrientation.right.rawValue]
        )

        let result = await reader.read(original)
        let jpeg = try XCTUnwrap(result)

        XCTAssertEqual(try pixelSize(of: jpeg).width, 200)
        XCTAssertEqual(try pixelSize(of: jpeg).height, 400)
    }

    func testASmallPhotoIsNotScaledUp() async throws {
        let original = try encode(noiseImage(width: 120, height: 80), as: .png)

        let result = await reader.read(original)
        let jpeg = try XCTUnwrap(result)

        XCTAssertTrue(jpeg.starts(with: [0xFF, 0xD8, 0xFF]), "output should be a JPEG")
        XCTAssertEqual(try pixelSize(of: jpeg).width, 120)
        XCTAssertEqual(try pixelSize(of: jpeg).height, 80)
    }

    func testBytesThatAreNotAnImageReadAsNil() async {
        let result = await reader.read(Data("not a photo".utf8))
        XCTAssertNil(result)
    }

    // MARK: - Helpers

    private func noiseImage(width: Int, height: Int) throws -> CGImage {
        var pixels = [UInt8](repeating: 0, count: width * height * 4)
        pixels.withUnsafeMutableBytes { arc4random_buf($0.baseAddress, $0.count) }
        let context = try XCTUnwrap(CGContext(
            data: &pixels,
            width: width,
            height: height,
            bitsPerComponent: 8,
            bytesPerRow: width * 4,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue
        ))
        return try XCTUnwrap(context.makeImage())
    }

    private func encode(
        _ image: CGImage,
        as type: UTType,
        quality: Double = 0.9,
        properties: [CFString: Any] = [:]
    ) throws -> Data {
        let output = NSMutableData()
        let destination = try XCTUnwrap(
            CGImageDestinationCreateWithData(output, type.identifier as CFString, 1, nil)
        )
        var options = properties
        options[kCGImageDestinationLossyCompressionQuality] = quality
        CGImageDestinationAddImage(destination, image, options as CFDictionary)
        XCTAssertTrue(CGImageDestinationFinalize(destination))
        return output as Data
    }

    private func pixelSize(of data: Data) throws -> (width: Int, height: Int) {
        let source = try XCTUnwrap(CGImageSourceCreateWithData(data as CFData, nil))
        let properties = try XCTUnwrap(
            CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any]
        )
        return (
            try XCTUnwrap(properties[kCGImagePropertyPixelWidth] as? Int),
            try XCTUnwrap(properties[kCGImagePropertyPixelHeight] as? Int)
        )
    }
}
