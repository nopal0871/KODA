package com.koda.daw

/**
 * Bridge to the native audio engine.
 *
 * Threading: call [noteOn], [noteOff] and [allNotesOff] from ONE thread only
 * (the UI thread); the native event queue has a single producer. [start] and
 * [stop] may be called from any thread.
 */
object NativeEngine {
    init { System.loadLibrary("koda_audio") }

    external fun status(): String

    /** Opens the output stream if needed. Returns false if no audio stream could be started. */
    external fun start(): Boolean
    external fun stop()

    external fun noteOn(note: Int, velocity: Int)
    external fun noteOff(note: Int)
    external fun allNotesOff()
}
