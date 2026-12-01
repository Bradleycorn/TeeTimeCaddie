package net.bradball.teetimecaddie.features.players

import dev.icerock.moko.resources.StringResource
import net.bradball.teetimecaddie.core.models.GR

/**
 * The ways saving or reading a player profile can fail.
 *
 * Separate from `AuthErrors` on purpose: a phone number that is already registered is a profile
 * constraint, not an authentication failure, and callers handle the two differently.
 *
 * @property inlineMessage A short message about a single input, set only for errors caused by
 *   one: the phone number, for [INVALID_PHONE] and [PHONE_IN_USE]. Null for the rest.
 */
enum class PlayerErrors(
    val title: StringResource,
    val message: StringResource,
    val recovery: StringResource? = null,
    val inlineMessage: StringResource? = null
) {
    PHONE_IN_USE(
        PR.strings.player_error_phone_in_use_title,
        PR.strings.player_error_phone_in_use_message,
        PR.strings.player_error_phone_in_use_recovery,
        PR.strings.player_error_phone_in_use_inline
    ),

    INVALID_PHONE(
        PR.strings.player_error_title,
        PR.strings.player_error_invalid_phone_message,
        inlineMessage = PR.strings.player_error_invalid_phone_inline
    ),

    NO_NAME(
        PR.strings.player_error_title,
        PR.strings.player_error_no_name_message
    ),

    /** The document write failed. Retryable — the auth account survives. */
    SAVE_FAILED(
        PR.strings.player_error_save_failed_title,
        PR.strings.player_error_save_failed_message,
        PR.strings.player_error_save_failed_recovery
    ),

    /** A profile read or lookup failed. Nothing was written, so a retry is clean. */
    LOAD_FAILED(
        PR.strings.player_error_load_failed_title,
        PR.strings.player_error_load_failed_message,
        PR.strings.player_error_load_failed_recovery
    ),

    /** The avatar upload failed. Side-effect free: nothing was written, so a retry is clean. */
    PHOTO_UPLOAD_FAILED(
        PR.strings.player_error_photo_upload_failed_title,
        PR.strings.player_error_photo_upload_failed_message,
        PR.strings.player_error_photo_upload_failed_recovery
    ),

    UNKNOWN(
        GR.strings.error_default_title,
        GR.strings.error_default_message,
        GR.strings.error_default_recovery
    );

    companion object {
        val default = UNKNOWN
    }
}
