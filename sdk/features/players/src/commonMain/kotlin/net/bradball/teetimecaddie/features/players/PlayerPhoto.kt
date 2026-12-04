package net.bradball.teetimecaddie.features.players

/**
 * The shape of a player's stored avatar, so it is the same whichever platform uploaded it.
 *
 * Each platform decodes and encodes the photo itself; these values are what it produces.
 */
object PlayerPhoto {
    /** The longest side of a stored avatar, in pixels. A smaller photo is not scaled up. */
    const val MAX_DIMENSION = 512

    /** The JPEG quality of a stored avatar, from 0 to 100. */
    const val JPEG_QUALITY = 85
}
