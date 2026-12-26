package dev.danielkindl.ocho.core

/**
 * Source of session time, injected rather than called statically.
 *
 * Exists so the timer engines stay deterministic under test: a fake [Clock] lets a
 * test advance an hour instantly and assert on exact interval boundaries, which is
 * the only practical way to verify drift-free timing. It also keeps `domain/` free
 * of `android.*`, since `android.os.SystemClock` lives behind this interface.
 */
fun interface Clock {
    /** Milliseconds since an arbitrary fixed point. Only differences mean anything. */
    fun elapsedRealtimeMillis(): Long
}

/**
 * The real clock. Bound in `AppModule`; tests substitute their own [Clock].
 *
 * Reads time since boot, not the wall clock. The device can move the wall clock at any
 * moment, for a network time correction or a manual change, and a session anchored to
 * it would skip intervals or stall by the size of that move.
 */
class SystemClock : Clock {
    override fun elapsedRealtimeMillis(): Long = android.os.SystemClock.elapsedRealtime()
}
