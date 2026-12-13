package com.d3nver.rage

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.d3nver.rage.data.RageDatabase

class RageApp : Application() {
    /** Opened the first time something asks for it. */
    val database: RageDatabase by lazy { RageDatabase.open(this) }
}

/** Lock state that survives screen rotation (it lives as long as the app process). */
object Session {
    var unlocked by mutableStateOf(false)
}
