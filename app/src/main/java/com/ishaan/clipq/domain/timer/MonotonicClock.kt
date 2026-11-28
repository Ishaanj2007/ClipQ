package com.ishaan.clipq.domain.timer

import android.os.SystemClock

fun interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

object AndroidMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}
