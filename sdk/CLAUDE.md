# CLAUDE.md

Guidance for the KMP SDK (`sdk/`). Project-wide rules, including platform parity and string
resources, live in the root `CLAUDE.md`.

## Structure

### `:sdk` Module
Found in the `sdk/` folder, this module provides the `TeeTimeCaddieSdk` class, which
operates as a singleton and serves as the entry point to the shared KMP business logic. It
provides instances of the classes that make up the public API of the shared KMP SDK.


### Public (Exported) Modules
The publicly exported modules make up the public API of the Shared KMP SDK. They can be divided
into two categories.

#### Core Modules
These modules provide core and/or shared functionality and data structures that are used
across multiple features. They include:

- **`:sdk:core:models`** - Found in the `sdk/core/models` folder this module contains all of the Data
  models that are used by the applications. Prefer to put data models here instead of in feature
  modules, as data models are often used across features.

When you define a new model, also define a corresponding `preview*` object that applications
can use in tests and previews. If the model is often used in a list, also create a `preview*List`
object.

For example:
```kotlin
data class Course(
    val id: String,
    val name: String
)

val previewCourse = Course(
    id = "persimmon ridge",
    name = "Persimmon Ridge"
)

val previewCourseList = listOf(
    previewCourse,
    Course(id = "pebble beach", name = "Pebble Beach"),
    Course(id = "valhalla", name = "Valhalla")
)
```

In addition, if a model contains properties whose types are other models, you can leverage existing
preview variables. For example:

```kotlin

data class SomeContainer(
    val id: String,
    val course: Course
)

val previewSomeContainer = SomeContainer(
    id = "previewcontainer",
    course = previewCourse
)
```

- **`:sdk:core:extensions`** - Found in the `sdk/core/extensions` folder, this module provides convenience
  utility extension methods and properties on common and primitive types used across both the shared KMP SDK as well
  as the apps. Check here when writing code for methods and properties that can be used to make code
  shorter and easier to read and maintain.
- **`:sdk:core:analytics`** - Provides a single, shared abstraction layer for logging Analytics Events,
  Performance Traces, and Errors to any provider.

#### Feature Modules
These modules use a Repository Pattern to abstract data access and contain most business logic.
Modules are defined for each major app feature/section, as sub-modules under `:sdk:features`:

- **`:sdk:features:auth`** - Signing in and out, and creating accounts.
- **`:sdk:features:games`** - Publishing games, reading them back, choosing who to invite, and answering
  invitations.
- **`:sdk:features:players`** - Player profiles.

These modules consume the other public and private core modules and use them to execute business
logic and provide data to the applications.

Feature modules also define the extension methods that convert between "private" storage models
(`*Document`) and the public data models in `:sdk:core:models`. They follow a standard pattern:

- `.toModel(): SomeDataModel` - an extension on a storage model that converts it to a data model.
- `.toDocument(): SomeDocument` - an extension on a data model that converts it to a document for
  storage.

Keep these mappers `internal`. `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so
a document type in a public signature would drag storage types across the iOS framework boundary.

**Where extensions go.** In a feature module, every extension on a data model goes in one file named
for that model, `<Model>Extensions.kt`, together with the storage mappers that produce that model. For
example, the games module's `extensions/GameExtensions.kt` holds the extensions on `Game` and
`GameDocument.toModel()`. Don't put an extension in a file near where it is used.

- If an extension is simple, generic and reusable, make it a property on the model instead, like
  `Game.firstTeeTime`.
- Extensions on common and primitive types go in `:sdk:core:extensions`.
- The exception is a function that builds a UI-state type from a model, such as
  `Game.toDetailsUiState()`. It stays beside the UI-state type it builds.

### Private Modules
The KMP SDK also includes a set of "private" modules, which are modules that are consumed by
other modules in the KMP SDK but who's classes, methods, and properties are NOT exposed to client
applications. They include:

#### Storage
The `:sdk:core:storage` module (found in the `sdk/core/storage` folder) contains classes, objects,
and data structures for persisting application data in the cloud.

**Firestore** - Structured data is stored in Firebase Firestore. `Document` classes (for example
`PlayerDocument` and `GameDocument`) model Firestore documents, and storage types (for example
`PlayerStorage` and `GameStorage`) provide an API for CRUD operations on them. `GameStorage` is an
interface, so `GamesRepository` can be tested against an in-memory fake.

**Cloud Storage** - Player avatars are stored in Firebase Cloud Storage, through `PlayerPhotoStorage`.

## Dependency Injection

The modules that make up the shared KMP SDK use a "do-it-yourself" dependency injection system.
Gradle modules contain a `*Module` class (for example, `StorageModule` in the
`:sdk:core:storage` module) that is responsible for creating and providing instances of classes
defined in the module. The `TeeTimeCaddieSdk` creates and uses instances of the `*Module` classes
to obtain instances and expose them to the consuming android and ios applications.
