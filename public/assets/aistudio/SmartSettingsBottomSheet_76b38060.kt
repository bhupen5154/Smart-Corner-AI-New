package com.example.efpssmart

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial

/**
 * Mobile-friendly BottomSheet Dialog showing eFPS Auto Clicker controls matching the Chrome Extension,
 * featuring an overarching Master ON/OFF switch (Green / Red) and the 12 individual automated feature switches.
 */
class SmartSettingsBottomSheet(
    private val smartSettingsManager: SmartSettingsManager,
    private val onSettingsChanged: () -> Unit
) : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_smart_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnClose = view.findViewById<ImageView>(R.id.btnCloseSheet)
        btnClose.setOnClickListener { dismiss() }

        // Master Switch Views
        val cardMasterSwitch = view.findViewById<MaterialCardView>(R.id.cardMasterSwitch)
        val ivMasterStatusIcon = view.findViewById<ImageView>(R.id.ivMasterStatusIcon)
        val tvMasterTitle = view.findViewById<TextView>(R.id.tvMasterTitle)
        val tvMasterSubtitle = view.findViewById<TextView>(R.id.tvMasterSubtitle)
        val swMaster = view.findViewById<SwitchMaterial>(R.id.swMaster)

        fun updateMasterUi(isEnabled: Boolean) {
            if (isEnabled) {
                cardMasterSwitch.setCardBackgroundColor(Color.parseColor("#F0FDF4"))
                cardMasterSwitch.strokeColor = Color.parseColor("#16A34A")
                ivMasterStatusIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
                tvMasterTitle.text = "Auto Clicker ON"
                tvMasterTitle.setTextColor(Color.parseColor("#16A34A"))
                tvMasterSubtitle.text = "Status: ACTIVE (Green)"
                tvMasterSubtitle.setTextColor(Color.parseColor("#15803D"))
            } else {
                cardMasterSwitch.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
                cardMasterSwitch.strokeColor = Color.parseColor("#DC2626")
                ivMasterStatusIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#DC2626"))
                tvMasterTitle.text = "Auto Clicker OFF"
                tvMasterTitle.setTextColor(Color.parseColor("#DC2626"))
                tvMasterSubtitle.text = "Status: PAUSED (Red)"
                tvMasterSubtitle.setTextColor(Color.parseColor("#B91C1C"))
            }
        }

        swMaster.isChecked = smartSettingsManager.isMasterEnabled
        updateMasterUi(swMaster.isChecked)

        swMaster.setOnCheckedChangeListener { _, isChecked ->
            smartSettingsManager.isMasterEnabled = isChecked
            updateMasterUi(isChecked)
            onSettingsChanged()
        }

        // Setup the individual feature switches
        setupSwitch(view, R.id.swAutoMonth, SmartSettingsManager.KEY_AUTO_MONTH)
        setupSwitch(view, R.id.swAutoCardFill, SmartSettingsManager.KEY_AUTO_CARD_FILL)
        setupSwitch(view, R.id.swAutoMemberNext, SmartSettingsManager.KEY_AUTO_MEMBER_NEXT)
        setupSwitch(view, R.id.swAutoEntitlementNext, SmartSettingsManager.KEY_AUTO_ENTITLEMENT_NEXT)
        setupSwitch(view, R.id.swAutoSummaryPayment, SmartSettingsManager.KEY_AUTO_SUMMARY_PAYMENT)
        setupSwitch(view, R.id.swAutoCashBill, SmartSettingsManager.KEY_AUTO_CASH_BILL)
        setupSwitch(view, R.id.swAutoConsentTick, SmartSettingsManager.KEY_AUTO_CONSENT_TICK)
        setupSwitch(view, R.id.swAutoMantraDevice, SmartSettingsManager.KEY_AUTO_MANTRA_DEVICE)
        setupSwitch(view, R.id.swAutoFirstBillRow, SmartSettingsManager.KEY_AUTO_FIRST_BILL_ROW)
        setupSwitch(view, R.id.swAutoSearchAgainOnPrint, SmartSettingsManager.KEY_AUTO_SEARCH_AGAIN_ON_PRINT)
        setupSwitch(view, R.id.swAutoRefresh5Min, SmartSettingsManager.KEY_AUTO_REFRESH_5MIN)
        setupSwitch(view, R.id.swAutoSameMemberOnStateScheme, SmartSettingsManager.KEY_AUTO_SAME_MEMBER_ON_STATE_SCHEME)
        setupSwitch(view, R.id.swAntiFreeze, SmartSettingsManager.KEY_ANTI_FREEZE)
    }

    private fun setupSwitch(parent: View, switchId: Int, key: String) {
        val switchView = parent.findViewById<SwitchMaterial>(switchId) ?: return
        switchView.isChecked = smartSettingsManager.getBoolean(key, true)
        switchView.setOnCheckedChangeListener { _, isChecked ->
            smartSettingsManager.setBoolean(key, isChecked)
            onSettingsChanged()
        }
    }
}
