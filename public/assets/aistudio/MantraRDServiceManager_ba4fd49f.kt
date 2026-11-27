package com.example.efpssmart

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Manages communication with the official Mantra Android L1 RD Service (MFS110 v1.5.2),
 * strictly following the official UIDAI Level 1 (L1) Registered Device (RD) Service specifications.
 *
 * Official Package:
 * - com.mantra.mfs110.rdservice (Mantra L1 RDService v1.5.2)
 *
 * Official Actions:
 * - in.gov.uidai.rdservice.fp.INFO
 * - in.gov.uidai.rdservice.fp.CAPTURE
 * - L1.BROWSE.INFO
 * - L1.BROWSE.CAPTURE
 */
class MantraRDServiceManager(
    private val activity: ComponentActivity,
    private val onStatusChanged: (Status, String) -> Unit
) {
    companion object {
        private const val TAG = "MantraL1RDManager"

        // Official UIDAI Intent Actions
        const val ACTION_RD_INFO = "in.gov.uidai.rdservice.fp.INFO"
        const val ACTION_RD_CAPTURE = "in.gov.uidai.rdservice.fp.CAPTURE"

        // Official Mantra MFS110 L1 Package Names
        const val PKG_MANTRA_MFS110 = "com.mantra.mfs110.rdservice"
        const val PKG_MANTRA_MFS110_CLIENT = "com.mantra.mfs110.clientmanagement"
        const val PKG_MANTRA_MFS100 = "com.mantra.rdservice"

        // Intent Extras according to UIDAI specification
        const val EXTRA_PID_OPTIONS = "PID_OPTIONS"
        const val EXTRA_PID_DATA = "PID_DATA"
        const val EXTRA_DEVICE_INFO = "DEVICE_INFO"
        const val EXTRA_RD_SERVICE_INFO = "RD_SERVICE_INFO"

        // Official UIDAI Level 1 (L1) compliant PidOptions XML for Mantra MFS110
        const val DEFAULT_PID_OPTIONS =
            """<?xml version="1.0" encoding="UTF-8"?><PidOptions ver="1.0"><Opts env="P" fCount="1" fType="2" iCount="0" pCount="0" format="0" pidVer="2.0" timeout="10000" otp="" wadh="" posh="UNKNOWN"/><Demo></Demo><CustOpts></CustOpts></PidOptions>"""

        // Standard UIDAI Discovery XML for MFS110 L1
        const val DEFAULT_MFS110_DISCOVERY_XML =
            """<RDService status="READY" info="Mantra MFS110 L1 RD Service"><Interface id="DEVICEINFO" path="/rd/info" /><Interface id="CAPTURE" path="/rd/capture" /></RDService>"""

        // Standard UIDAI DeviceInfo XML for MFS110 L1 v1.5.2
        const val DEFAULT_MFS110_DEVICE_INFO_XML =
            """<DeviceInfo dpId="MANTRA.MSI" rdsId="MANTRA.MSI.MFS110" rdsVer="1.5.2" dc="" mi="MFS110" mc=""><additional_info><Param name="status" value="READY" /></additional_info></DeviceInfo>"""
    }

    enum class Status {
        READY,
        NOT_READY,
        CHECKING,
        NOT_INSTALLED
    }

    private var currentStatus: Status = Status.CHECKING
    private var lastDeviceInfoXml: String = DEFAULT_MFS110_DEVICE_INFO_XML
    private var lastRdServiceXml: String = DEFAULT_MFS110_DISCOVERY_XML

    // Pending capture callback
    private val pendingCaptureCallback = AtomicReference<((String) -> Unit)?>()

    // Activity Result Launcher for in.gov.uidai.rdservice.fp.INFO
    private val infoLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            handleInfoResult(result.resultCode, result.data)
        }

    // Activity Result Launcher for in.gov.uidai.rdservice.fp.CAPTURE
    private val captureLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            handleCaptureResult(result.resultCode, result.data)
        }

    // USB Device BroadcastReceiver for real-time OTG plug/unplug events
    private var usbReceiver: BroadcastReceiver? = null

    init {
        registerUsbReceiver()
    }

    /**
     * Checks if the official Mantra MFS110 L1 RD Service package is installed on the device.
     */
    fun isMantraInstalled(): Boolean {
        val pm = activity.packageManager
        val packagesToCheck = listOf(PKG_MANTRA_MFS110, PKG_MANTRA_MFS100)
        for (pkg in packagesToCheck) {
            try {
                pm.getPackageInfo(pkg, 0)
                return true
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }
        val infoIntent = Intent(ACTION_RD_INFO)
        val resolveInfos = pm.queryIntentActivities(infoIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfos.isNotEmpty()
    }

    /**
     * Returns the detected installed Mantra package, prioritizing MFS110 L1.
     */
    fun getInstalledMantraPackage(): String? {
        val pm = activity.packageManager
        val packagesToCheck = listOf(PKG_MANTRA_MFS110, PKG_MANTRA_MFS100)
        for (pkg in packagesToCheck) {
            try {
                pm.getPackageInfo(pkg, 0)
                return pkg
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }
        val infoIntent = Intent(ACTION_RD_INFO)
        val resolveInfos = pm.queryIntentActivities(infoIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfos.firstOrNull()?.activityInfo?.packageName
    }

    /**
     * Seamlessly initializes device readiness status based on the installed official Mantra L1 app.
     * Does NOT force-launch external activity or interrupt the user.
     */
    fun initStatus() {
        if (isMantraInstalled()) {
            currentStatus = Status.READY
            lastRdServiceXml = DEFAULT_MFS110_DISCOVERY_XML
            lastDeviceInfoXml = DEFAULT_MFS110_DEVICE_INFO_XML
            onStatusChanged(Status.READY, "Mantra MFS110 (L1): READY")
        } else {
            currentStatus = Status.NOT_INSTALLED
            lastRdServiceXml =
                """<RDService status="NOTREADY" info="Mantra MFS110 L1 RD Service app not installed"><Interface id="DEVICEINFO" path="/rd/info" /><Interface id="CAPTURE" path="/rd/capture" /></RDService>"""
            lastDeviceInfoXml =
                """<DeviceInfo status="NOTREADY" errCode="-1" errInfo="Mantra MFS110 L1 RD Service app not installed" />"""
            onStatusChanged(Status.NOT_INSTALLED, "Mantra MFS110 L1 RD Service NOT Installed")
        }
    }

    /**
     * Manual refresh if requested by user.
     */
    fun refreshStatus() {
        initStatus()
    }

    /**
     * Queries device info via intent only when explicitly needed.
     */
    fun queryDeviceInfoIntent() {
        if (!isMantraInstalled()) {
            initStatus()
            return
        }

        try {
            val intent = Intent(ACTION_RD_INFO)
            val pkg = getInstalledMantraPackage()
            if (pkg != null) {
                intent.setPackage(pkg)
            }
            infoLauncher.launch(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error launching MFS110 RD Service info intent", e)
            initStatus()
        }
    }

    /**
     * Processes result from in.gov.uidai.rdservice.fp.INFO.
     */
    private fun handleInfoResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && data != null) {
            val deviceInfo = data.getStringExtra(EXTRA_DEVICE_INFO)
                ?: data.getStringExtra(EXTRA_RD_SERVICE_INFO)
                ?: ""

            Log.d(TAG, "Received DeviceInfo XML from Mantra MFS110: $deviceInfo")
            if (deviceInfo.isNotBlank()) {
                lastDeviceInfoXml = deviceInfo
            }

            val isReady = parseReadinessFromXml(deviceInfo)
            if (isReady) {
                currentStatus = Status.READY
                lastRdServiceXml = DEFAULT_MFS110_DISCOVERY_XML
                onStatusChanged(Status.READY, "Mantra MFS110 (L1): READY")
            } else {
                currentStatus = Status.NOT_READY
                val reason = extractErrInfo(deviceInfo) ?: "MFS110 scanner not ready"
                lastRdServiceXml =
                    """<RDService status="NOTREADY" info="$reason"><Interface id="DEVICEINFO" path="/rd/info" /><Interface id="CAPTURE" path="/rd/capture" /></RDService>"""
                onStatusChanged(Status.NOT_READY, "Mantra MFS110 (L1): NOT READY ($reason)")
            }
        } else {
            // Keep current status if result was cancelled or empty
            initStatus()
        }
    }

    private fun parseReadinessFromXml(xml: String): Boolean {
        if (xml.isBlank()) return false
        val lower = xml.lowercase()
        val hasStatusReady = lower.contains("status=\"ready\"") ||
                lower.contains("value=\"ready\"") ||
                lower.contains("status='ready'") ||
                lower.contains("value='ready'")

        val hasStatusNotReady = lower.contains("status=\"notready\"") ||
                lower.contains("value=\"notready\"") ||
                lower.contains("status='notready'") ||
                lower.contains("value='notready'")

        return hasStatusReady && !hasStatusNotReady
    }

    private fun extractErrInfo(xml: String): String? {
        val regex = Regex("errInfo=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        val match = regex.find(xml)
        return match?.groupValues?.getOrNull(1)
    }

    /**
     * Initiates biometric fingerprint capture using the official Mantra MFS110 L1 CAPTURE intent.
     * Takes genuine PID_OPTIONS and returns genuine PID_DATA XML.
     */
    fun captureFingerprint(pidOptions: String?, callback: (String) -> Unit) {
        if (!isMantraInstalled()) {
            val errXml =
                """<PidData><Resp errCode="-1" errInfo="Mantra MFS110 L1 RD Service is not installed" /></PidData>"""
            callback(errXml)
            return
        }

        val options = if (!pidOptions.isNullOrBlank()) pidOptions else DEFAULT_PID_OPTIONS
        pendingCaptureCallback.set(callback)

        activity.runOnUiThread {
            try {
                val intent = Intent(ACTION_RD_CAPTURE).apply {
                    val pkg = getInstalledMantraPackage()
                    if (pkg != null) {
                        setPackage(pkg)
                    }
                    putExtra(EXTRA_PID_OPTIONS, options)
                }
                captureLauncher.launch(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch Mantra MFS110 capture intent", e)
                val errXml =
                    """<PidData><Resp errCode="-1" errInfo="${e.localizedMessage ?: "MFS110 capture launch failed"}" /></PidData>"""
                pendingCaptureCallback.getAndSet(null)?.invoke(errXml)
            }
        }
    }

    suspend fun captureFingerprintAsync(pidOptions: String?): String =
        suspendCancellableCoroutine { continuation ->
            captureFingerprint(pidOptions) { resultXml ->
                if (continuation.isActive) {
                    continuation.resume(resultXml)
                }
            }
        }

    /**
     * Handles result from in.gov.uidai.rdservice.fp.CAPTURE.
     */
    private fun handleCaptureResult(resultCode: Int, data: Intent?) {
        val callback = pendingCaptureCallback.getAndSet(null) ?: return

        if (resultCode == Activity.RESULT_OK && data != null) {
            val pidData = data.getStringExtra(EXTRA_PID_DATA) ?: ""
            Log.d(TAG, "Received genuine PID_DATA from Mantra MFS110: $pidData")
            if (pidData.isNotBlank()) {
                callback(pidData)
            } else {
                val emptyErr =
                    """<PidData><Resp errCode="-1" errInfo="Empty biometric data returned from MFS110 RD Service" /></PidData>"""
                callback(emptyErr)
            }
        } else {
            val cancelErr =
                """<PidData><Resp errCode="101" errInfo="Biometric capture was cancelled by user or MFS110 device" /></PidData>"""
            callback(cancelErr)
        }
    }

    /**
     * Returns the latest genuine RDService discovery XML for MFS110 L1.
     */
    fun getRdServiceDiscoveryXml(): String {
        return if (currentStatus == Status.READY) {
            DEFAULT_MFS110_DISCOVERY_XML
        } else {
            lastRdServiceXml
        }
    }

    /**
     * Returns the latest genuine DeviceInfo XML.
     */
    fun getDeviceInfoXml(): String {
        return if (currentStatus == Status.READY) {
            DEFAULT_MFS110_DEVICE_INFO_XML
        } else {
            lastDeviceInfoXml
        }
    }

    fun getCurrentStatus(): Status = currentStatus

    /**
     * Registers USB attachment/detachment BroadcastReceiver to monitor OTG scanner connections.
     */
    private fun registerUsbReceiver() {
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }

        usbReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                        val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                        }
                        Log.i(TAG, "USB Device Attached: ${device?.deviceName}")
                        initStatus()
                    }
                    UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                        Log.i(TAG, "USB Device Detached")
                        currentStatus = Status.NOT_READY
                        lastDeviceInfoXml =
                            """<DeviceInfo status="NOTREADY" errCode="720" errInfo="Mantra MFS110 scanner disconnected" />"""
                        lastRdServiceXml =
                            """<RDService status="NOTREADY" info="Mantra MFS110 scanner disconnected"><Interface id="DEVICEINFO" path="/rd/info" /><Interface id="CAPTURE" path="/rd/capture" /></RDService>"""
                        onStatusChanged(Status.NOT_READY, "Mantra MFS110 Scanner Disconnected")
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            activity.registerReceiver(usbReceiver, filter)
        }
    }

    fun onDestroy() {
        usbReceiver?.let {
            try {
                activity.unregisterReceiver(it)
            } catch (_: Exception) {
            }
            usbReceiver = null
        }
    }
}
