//
//  PreviewLinkStubs.c
//  TeeTimeCaddie
//
//  Placeholder definitions that let Xcode previews link TeeTimeCaddieKit.
//
//  The GitLive Firebase cinterops inside TeeTimeCaddieKit reference symbols that the Swift Package
//  Manager builds of Firebase never define: each module's `<Module>VersionNumber` and
//  `<Module>VersionString` (from CocoaPods-style umbrella headers), plus `FIRRecaptchaGetToken`.
//  A normal build dead-strips the Kotlin code that references them, so the app links without them.
//  Previews run in Xcode's JIT executor, which links the static framework's object in full with no
//  dead stripping. An unresolved reference there stops the whole Kotlin framework from loading,
//  and every preview that touches it crashes.
//
//  Every definition is weak, so a real definition wins if Firebase ever provides one. Nothing calls
//  these: in a real build the code that references them is stripped.
//
//  Adding a GitLive Firebase module can add a missing pair. Check the preview simulator's log for
//  "XOJIT Link Error: Symbols not found" and add what it lists:
//    xcrun simctl --set ~/Library/Developer/Xcode/UserData/Previews/Simulator\ Devices \
//      spawn <udid> log show --last 30m --predicate 'process == "PreviewShell"'
//

#if DEBUG

#define TTC_PREVIEW_STUB __attribute__((weak, visibility("default"), used))

#define TTC_FIREBASE_VERSION_STUBS(module) \
    TTC_PREVIEW_STUB double module##VersionNumber = 0; \
    TTC_PREVIEW_STUB const unsigned char module##VersionString[] = "";

TTC_FIREBASE_VERSION_STUBS(FirebaseCore)
TTC_FIREBASE_VERSION_STUBS(FirebaseAuth)
TTC_FIREBASE_VERSION_STUBS(FirebaseFirestore)
TTC_FIREBASE_VERSION_STUBS(FirebaseStorage)
TTC_FIREBASE_VERSION_STUBS(FirebaseCrashlytics)
TTC_FIREBASE_VERSION_STUBS(FirebasePerformance)
TTC_FIREBASE_VERSION_STUBS(FirebaseRemoteConfig)

TTC_PREVIEW_STUB void FIRRecaptchaGetToken(void) {}

#endif
