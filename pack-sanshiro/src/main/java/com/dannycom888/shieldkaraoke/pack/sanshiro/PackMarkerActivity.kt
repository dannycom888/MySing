package com.dannycom888.shieldkaraoke.pack.sanshiro

import android.app.Activity
import android.os.Bundle

/**
 * The pack's marker activity: it exists only so the main
 * app's discovery query (the DANCER_PACK intent action) can
 * resolve this package. It is never meant to be seen — if
 * anything ever launches it, it finishes immediately.
 */
class PackMarkerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
    }
}
