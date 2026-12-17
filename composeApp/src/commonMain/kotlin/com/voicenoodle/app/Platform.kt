package com.voicenoodle.app

/** Everything the app needs from the device. Each platform supplies one: see desktopMain. */
interface Platform {
    val sampleRate: Int

    /** Starts the speakers. [fill] is called over and over on the sound thread to fill the next stretch of sound. */
    fun startSound(fill: (FloatArray) -> Unit)

    /** Starts the microphone. Returns the rate it runs at, or null if there isn't one to open. */
    fun startMic(): Int?
    /** The next stretch of microphone sound arrives here, on the microphone's own thread. */
    var onMic: ((FloatArray, Int) -> Unit)?
    fun stopMic()

    fun load(key: String): String?
    fun save(key: String, value: String)

    /** Where to let the app use the microphone, in words. */
    val micHelp: String
}
