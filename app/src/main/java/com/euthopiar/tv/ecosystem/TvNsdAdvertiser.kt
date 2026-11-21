package com.euthopiar.tv.ecosystem

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log

class TvNsdAdvertiser(private val context: Context) {

    private var nsdManager: NsdManager? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null

    @Volatile
    private var isRegistered = false

    fun start(
        serviceName: String,
        port: Int,
        tvName: String,
        tvId: String,
        versionName: String
    ) {
        stop()
        runCatching {
            val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val lock = wifiMgr?.createMulticastLock("euthopiar_tv_nsd_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock

            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr

            val serviceInfo = NsdServiceInfo().apply {
                this.serviceName = serviceName.take(63).ifBlank { "Euthopiar TV" }
                this.serviceType = TV_COMPANION_NSD_SERVICE_TYPE
                this.port = port
                setAttribute("tv_name", tvName.take(64).ifBlank { "Euthopiar TV" })
                setAttribute("tv_id", tvId.take(64))
                setAttribute("v", versionName.take(32).ifBlank { "1.0.0" })
            }

            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(registeredInfo: NsdServiceInfo) {
                    isRegistered = true
                    Log.i("TvNsdAdvertiser", "Registered mDNS ${registeredInfo.serviceName} (${registeredInfo.serviceType}) on port $port")
                }

                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    isRegistered = false
                    Log.w("TvNsdAdvertiser", "NSD registration failed: errorCode=$errorCode")
                }

                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                    isRegistered = false
                }

                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    isRegistered = false
                }
            }
            registrationListener = listener
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure { err ->
            Log.w("TvNsdAdvertiser", "Could not start NSD advertiser: ${err.message}")
        }
    }

    fun stop() {
        val mgr = nsdManager
        val listener = registrationListener
        registrationListener = null
        nsdManager = null
        if (mgr != null && listener != null && isRegistered) {
            runCatching { mgr.unregisterService(listener) }
        }
        isRegistered = false
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }
}
