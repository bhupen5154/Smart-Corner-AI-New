package com.example.efps

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.R
import com.example.utils.RewardedAdManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial

/**
 * Mobile-friendly BottomSheet Dialog showing eFPS Auto Clicker controls matching the Chrome Extension,
 * featuring an overarching Master ON/OFF switch (Green / Red) gated by a Rewarded Video Ad per app session,
 * plus the 13 individual automated feature switches.
 */
class SmartSettingsBottomSheet() : BottomSheetDialogFragment() {

    private var smartSettingsManager: SmartSettingsManager? = null
    private var onSettingsChanged: (() -> Unit)? = null
    private var onOpenSubscription: (() -> Unit)? = null
    private var ignoreMasterSwitchChange = false

    constructor(
        smartSettingsManager: SmartSettingsManager,
        onSettingsChanged: () -> Unit,
        onOpenSubscription: (() -> Unit)? = null
    ) : this() {
        this.smartSettingsManager = smartSettingsManager
        this.onSettingsChanged = onSettingsChanged
        this.onOpenSubscription = onOpenSubscription
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_smart_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val manager = smartSettingsManager ?: SmartSettingsManager(requireContext())
        manager.syncWithSubscription(requireContext())
        val isPremium = EfpsSubscriptionManager.isEfpsPremiumActive(requireContext())
        if (!isPremium) {
            RewardedAdManager.loadAd(requireContext())
        }

        val btnClose = view.findViewById<ImageView>(R.id.btnCloseSheet)
        btnClose.setOnClickListener { dismiss() }

        // Master Switch Views
        val cardMasterSwitch = view.findViewById<MaterialCardView>(R.id.cardMasterSwitch)
        val ivMasterStatusIcon = view.findViewById<ImageView>(R.id.ivMasterStatusIcon)
        val tvMasterTitle = view.findViewById<TextView>(R.id.tvMasterTitle)
        val tvMasterSubtitle = view.findViewById<TextView>(R.id.tvMasterSubtitle)
        val swMaster = view.findViewById<SwitchMaterial>(R.id.swMaster)

        fun updateMasterUi(isEnabled: Boolean) {
            val premiumNow = EfpsSubscriptionManager.isEfpsPremiumActive(requireContext())
            if (isEnabled) {
                cardMasterSwitch.setCardBackgroundColor(Color.parseColor("#F0FDF4"))
                cardMasterSwitch.strokeColor = Color.parseColor("#16A34A")
                ivMasterStatusIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
                tvMasterTitle.text = "Auto Clicker ON"
                tvMasterTitle.setTextColor(Color.parseColor("#16A34A"))
                tvMasterSubtitle.text = if (premiumNow) {
                    "Status: PREMIUM ACTIVE • Ad-Free (6 Months)"
                } else {
                    "Status: ACTIVE (Green)"
                }
                tvMasterSubtitle.setTextColor(Color.parseColor("#15803D"))
            } else {
                cardMasterSwitch.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
                cardMasterSwitch.strokeColor = Color.parseColor("#DC2626")
                ivMasterStatusIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#DC2626"))
                tvMasterTitle.text = "Auto Clicker OFF"
                tvMasterTitle.setTextColor(Color.parseColor("#DC2626"))
                tvMasterSubtitle.text = if (premiumNow || SmartSettingsManager.isSessionRewardUnlocked) {
                    "Status: PAUSED (Red) • Tap to ON (No Ad)"
                } else {
                    "Status: PAUSED (Red) • Watch Ad to ON"
                }
                tvMasterSubtitle.setTextColor(Color.parseColor("#B91C1C"))
            }
        }

        fun setMasterSwitchSilently(checked: Boolean) {
            ignoreMasterSwitchChange = true
            swMaster.isChecked = checked
            ignoreMasterSwitchChange = false
        }

        fun showRewardedAdPopup() {
            val hostActivity = activity ?: return
            RewardedAdManager.loadAd(hostActivity)

            val dialogView = LayoutInflater.from(hostActivity)
                .inflate(R.layout.dialog_rewarded_ad_prompt, null)

            val tvStrikePrice = dialogView.findViewById<TextView>(R.id.tvStrikethroughPrice)
            tvStrikePrice?.paintFlags = tvStrikePrice?.paintFlags?.or(android.graphics.Paint.STRIKE_THRU_TEXT_FLAG) ?: 0

            val dialog = MaterialAlertDialogBuilder(hostActivity)
                .setView(dialogView)
                .setCancelable(true)
                .create()

            dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

            val btnCancel = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnRewardCancel)
            val btnWatch = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnRewardWatch)
            val btnSubscribe = dialogView.findViewById<MaterialCardView>(R.id.btnRewardSubscribe)

            btnCancel.setOnClickListener {
                dialog.dismiss()
            }

            btnWatch.setOnClickListener {
                dialog.dismiss()
                RewardedAdManager.showAd(hostActivity) {
                    hostActivity.runOnUiThread {
                        manager.unlockSessionAndEnable()
                        onSettingsChanged?.invoke()
                        if (isAdded && view != null) {
                            setMasterSwitchSilently(true)
                            updateMasterUi(true)
                        }
                        Toast.makeText(
                            hostActivity,
                            "Auto Clicker ON! / ऑटो क्लिकर चालू हो गया!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            btnSubscribe.setOnClickListener {
                dialog.dismiss()
                dismissAllowingStateLoss()
                val subCallback = onOpenSubscription
                if (subCallback != null) {
                    subCallback.invoke()
                } else if (hostActivity is EfpsSmartActivity) {
                    hostActivity.showEfpsSubscriptionDialog()
                }
            }

            dialog.show()
        }

        setMasterSwitchSilently(manager.isMasterEnabled)
        updateMasterUi(manager.isMasterEnabled)

        cardMasterSwitch.setOnClickListener {
            if (!manager.isMasterEnabled && !manager.isEffectivelyUnlocked(requireContext())) {
                showRewardedAdPopup()
            } else {
                swMaster.toggle()
            }
        }

        swMaster.setOnCheckedChangeListener { _, isChecked ->
            if (ignoreMasterSwitchChange) return@setOnCheckedChangeListener

            if (isChecked && !manager.isEffectivelyUnlocked(requireContext())) {
                // Keep OFF until user watches the Rewarded Video Ad
                setMasterSwitchSilently(false)
                updateMasterUi(false)
                showRewardedAdPopup()
                return@setOnCheckedChangeListener
            }

            SmartSettingsManager.userManuallyPausedInSession = !isChecked
            manager.isMasterEnabled = isChecked
            updateMasterUi(isChecked)
            onSettingsChanged?.invoke()
        }

        // Setup the individual feature switches
        setupSwitch(view, manager, R.id.swAutoMonth, SmartSettingsManager.KEY_AUTO_MONTH)
        setupSwitch(view, manager, R.id.swAutoCardFill, SmartSettingsManager.KEY_AUTO_CARD_FILL)
        setupSwitch(view, manager, R.id.swAutoMemberNext, SmartSettingsManager.KEY_AUTO_MEMBER_NEXT)
        setupSwitch(view, manager, R.id.swAutoEntitlementNext, SmartSettingsManager.KEY_AUTO_ENTITLEMENT_NEXT)
        setupSwitch(view, manager, R.id.swAutoSummaryPayment, SmartSettingsManager.KEY_AUTO_SUMMARY_PAYMENT)
        setupSwitch(view, manager, R.id.swAutoCashBill, SmartSettingsManager.KEY_AUTO_CASH_BILL)
        setupSwitch(view, manager, R.id.swAutoConsentTick, SmartSettingsManager.KEY_AUTO_CONSENT_TICK)
        setupSwitch(view, manager, R.id.swAutoMantraDevice, SmartSettingsManager.KEY_AUTO_MANTRA_DEVICE)
        setupSwitch(view, manager, R.id.swAutoFirstBillRow, SmartSettingsManager.KEY_AUTO_FIRST_BILL_ROW)
        setupSwitch(view, manager, R.id.swAutoSearchAgainOnPrint, SmartSettingsManager.KEY_AUTO_SEARCH_AGAIN_ON_PRINT)
        setupSwitch(view, manager, R.id.swAutoRefresh5Min, SmartSettingsManager.KEY_AUTO_REFRESH_5MIN)
        setupSwitch(view, manager, R.id.swAutoSameMemberOnStateScheme, SmartSettingsManager.KEY_AUTO_SAME_MEMBER_ON_STATE_SCHEME)
        setupSwitch(view, manager, R.id.swAntiFreeze, SmartSettingsManager.KEY_ANTI_FREEZE)
    }

    private fun setupSwitch(
        parent: View,
        manager: SmartSettingsManager,
        switchId: Int,
        key: String
    ) {
        val switchView = parent.findViewById<SwitchMaterial>(switchId) ?: return
        switchView.isChecked = manager.getBoolean(key, true)
        switchView.setOnCheckedChangeListener { _, isChecked ->
            manager.setBoolean(key, isChecked)
            onSettingsChanged?.invoke()
        }
    }
}
