package com.d3nver.rage

import android.app.Application
import com.d3nver.rage.data.RageDatabase

class RageApp : Application() {
    /** Opened the first time something asks for it. */
    val database: RageDatabase by lazy { RageDatabase.open(this) }
}
