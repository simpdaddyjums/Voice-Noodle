package com.voicenoodle.app.platform

/**
 * The few things that differ per platform. Desktop implements them in desktopMain; an Android or
 * iOS build adds its own versions and reuses everything else.
 */
interface Microphone {
    val sampleRate: Int

    /** Names of the inputs the singer can pick, the system default first. */
    fun inputs(): List<String>

    /**
     * Starts listening on [input] (null: the default) and calls [onSamples] from a background
     * thread with blocks of samples between -1 and 1. Returns a friendly problem, or null when it works.
     */
    fun start(input: String?, onSamples: (FloatArray, Int) -> Unit): String?
    fun stop()
}

interface Speaker {
    val sampleRate: Int

    /** Starts the sound output, pulling blocks from [render] on a background thread. */
    fun start(render: (FloatArray, Int) -> Unit): String?
    fun stop()
}

/** Small key-value storage for settings. */
interface Storage {
    fun get(key: String): String?
    fun put(key: String, value: String)
}

class PlatformServices(val microphone: Microphone, val speaker: Speaker, val storage: Storage)
