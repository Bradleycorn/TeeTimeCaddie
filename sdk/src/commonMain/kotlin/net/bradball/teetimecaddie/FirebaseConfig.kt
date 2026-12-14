package net.bradball.teetimecaddie

// The host (IP address) debug builds use to reach the Firebase emulator suite. EMULATOR works for
// an Android emulator or iOS simulator on the machine running the suite. A physical device needs
// the LAN address of that machine instead: pick or add a FirebaseDebugHost entry locally.
internal val FirebaseConfig.debugHost: FirebaseDebugHost
    get() = FirebaseDebugHost.EMULATOR

// When using an emulator on the same computer that firebase is running on, the
// IP to use is different between android and ios, so this is an expect/actual.
// See the android/ios source set for the actual value.
internal expect object FirebaseConfig {
    val emulatorHost: String
}

// The list of host IP addresses that could be used, mapped to
// various networks.
internal enum class FirebaseDebugHost(val ip: String) {
    EMULATOR(FirebaseConfig.emulatorHost),
    HOME_WIFI("192.168.86.42"),
    ORB("192.168.91.34"),
    CD_GUEST("172.16.38.12"),
}

internal val FirebaseConfig.authDebugPort: Int get() = 9099
internal val FirebaseConfig.firestoreDebugPort: Int get() = 9399
internal val FirebaseConfig.storageDebugPort: Int get() = 9199

