package com.example.mvpv1.capture

import com.example.mvpv1.engine.api.ScamEngine

/**
 * Narrow host contract implemented by the Application class to supply capture dependencies
 * without coupling the capture box to concrete engines or downstream boxes.
 */
interface CaptureHost {
    val scamEngine: ScamEngine
    val alertSink: AlertSink

    fun onListenerConnected() {}
    fun onListenerDisconnected() {}
    fun onTargetMessageObserved(appPackage: String) {}
}
