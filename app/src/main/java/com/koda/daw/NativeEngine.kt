package com.koda.daw

object NativeEngine {
    init { System.loadLibrary("koda_audio") }
    external fun status(): String
}
