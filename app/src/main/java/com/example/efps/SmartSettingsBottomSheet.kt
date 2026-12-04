package com.example.efps

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.example.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial

class SmartSettingsBottomSheet() : BottomSheetDialogFragment() {

    private var smartSettingsManager: SmartSettingsManager? = null
    private var onSettingsChanged: (() -> Unit)? = null

    constructor(
        smartSettingsManager: SmartSettingsManager,
        onSettingsChanged: () -> Unit
    ) : this() {
        this.smartSettingsManager = smartSettingsManager
        this.onSettingsChanged = onSettingsChanged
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

        val btnClose = view.findViewById<ImageView>(R.id.btnCloseSheet)
        btnClose.setOnClickListener { dismiss() }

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
                tvMasterSubtitle.text = "Status: PAUSED (Red) • Tap to ON"
                tvMasterSubtitle.setTextColor(Color.parseColor("#B91C1C"))
            }
        }

        swMaster.isChecked = manager.isMasterEnabled
        updateMasterUi(manager.isMasterEnabled)

        cardMasterSwitch.setOnClickListener {
            swMaster.toggle()
        }

        swMaster.setOnCheckedChangeListener { _, isChecked ->
            manager.isMasterEnabled = isChecked
            updateMasterUi(isChecked)
            onSettingsChanged?.invoke()
        }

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
