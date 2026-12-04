package com.example.efps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import com.example.R

class MantraRDServiceManager(
    private val context: Context,
    private val onStatusChanged: (Status, String) -> Unit
) {

    enum class Status {
        CHECKING,
        READY,
        NOT_FOUND
    }

    companion object {
        const val PKG_MANTRA_MFS110 = "com.mantra.mfs110.rdservice"
        private val MANTRA_PACKAGES = listOf(
            PKG_MANTRA_MFS110,
            "com.mantra.mfs110.clientmanagement",
            "com.mantra.rdservice",
            "com.mantra.clientmanagement",
            "com.mantra.mis100v2.rdservice"
        )
    }

    private var receiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
                action == UsbManager.ACTION_USB_DEVICE_DETACHED
            ) {
                refreshStatus()
            }
        }
    }

    fun initStatus() {
        registerUsbReceiver()
        refreshStatus()
    }

    fun refreshStatus() {
        onStatusChanged(Status.CHECKING, context.getString(R.string.rd_status_checking))
        val installedPkg = getInstalledMantraPackage()
        if (installedPkg == null) {
            onStatusChanged(Status.NOT_FOUND, context.getString(R.string.rd_status_not_found))
            return
        }

        val usbConnected = hasMantraOrUsbDeviceAttached()
        val label = if (usbConnected) {
            "Mantra MFS110 READY (USB)"
        } else {
            context.getString(R.string.rd_status_ready)
        }
        onStatusChanged(Status.READY, label)
    }

    fun getInstalledMantraPackage(): String? {
        val pm = context.packageManager
        for (pkg in MANTRA_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0)
                return pkg
            } catch (_: Exception) {
            }
        }
        val infoIntent = Intent("in.gov.uidai.rdservice.fp.INFO")
        val resolved = pm.queryIntentActivities(infoIntent, 65536)
        if (resolved.isNotEmpty()) {
            for (r in resolved) {
                if (r.activityInfo.packageName.lowercase().contains("mantra")) {
                    return r.activityInfo.packageName
                }
            }
            return resolved[0].activityInfo.packageName
        }
        return null
    }

    fun buildMantraIntent(action: String): Intent {
        val intent = Intent(action)
        val list = context.packageManager.queryIntentActivities(intent, 65536)
        if (list.isNotEmpty()) {
            for (info in list) {
                val pkg = info.activityInfo.packageName
                if (PKG_MANTRA_MFS110 == pkg) {
                    intent.setPackage(pkg)
                    return intent
                }
            }
            for (info in list) {
                val pkg = info.activityInfo.packageName
                if (pkg.lowercase().contains("mantra")) {
                    intent.setPackage(pkg)
                    return intent
                }
            }
            try {
                intent.setPackage(list[0].activityInfo.packageName)
            } catch (_: Exception) {
            }
        }
        return intent
    }

    private fun hasMantraOrUsbDeviceAttached(): Boolean {
        return try {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return false
            val devices: Map<String, UsbDevice> = usbManager.deviceList
            devices.isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun registerUsbReceiver() {
        if (receiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(usbReceiver, filter)
            }
            receiverRegistered = true
        } catch (_: Exception) {
        }
    }

    fun onDestroy() {
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(usbReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
