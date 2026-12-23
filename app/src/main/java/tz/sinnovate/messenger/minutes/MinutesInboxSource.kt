/*
 * File: MinutesInboxSource.kt
 * Purpose: IN-002 – the data-source interface for Ismail's minutes inbox.
 * What it does: load() returns the threads. appendMinute() adds a new minute and never edits an old one.
 *               closeThread() is only for Ismail: it adds a closing minute (Approved or Rejected).
 *               The live Google Sheet connection stays off until a deployment and secrets exist.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.content.Context

interface MinutesInboxSource {
    fun load(ctx: Context): MinutesInbox.Snapshot
    fun appendMinute(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot
    fun closeThread(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot
}

object MinutesInboxSources {
    // Live sheet access stays off. Sample threads are the default data source.
    const val LIVE_CONNECTION_ENABLED: Boolean = false

    fun current(): MinutesInboxSource =
        if (LIVE_CONNECTION_ENABLED && LiveMinutesSource.configured()) LiveMinutesSource
        else SampleMinutesSource
}
