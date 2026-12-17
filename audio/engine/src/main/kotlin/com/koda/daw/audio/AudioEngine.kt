package com.koda.daw.audio

interface AudioEngine {
    fun initialize(): Boolean
    fun start()
    fun stop()
    fun release()
}
