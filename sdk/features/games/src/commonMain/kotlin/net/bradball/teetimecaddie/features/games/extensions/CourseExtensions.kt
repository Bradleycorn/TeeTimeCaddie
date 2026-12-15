package net.bradball.teetimecaddie.features.games.extensions

import net.bradbal.teetimecaddie.core.storage.documents.CourseDocument
import net.bradball.teetimecaddie.core.extensions.cleanName
import net.bradball.teetimecaddie.core.models.Course

// `internal` on purpose: `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so a
// document type in any public signature would drag storage types across the iOS framework boundary.

internal fun CourseDocument.toModel(): Course = Course(id = nameKey, name = name)

/**
 * The key two course names must share to count as the same course.
 *
 * Case-insensitive, and blind to leading, trailing and repeated spaces, so "pebble beach",
 * " Pebble  Beach " and "PEBBLE BEACH" all name one course. Also the course's document id, which
 * cannot contain `/`, so a slash becomes a dash.
 */
internal fun courseKey(name: String): String = name.cleanName().lowercase().replace('/', '-')
