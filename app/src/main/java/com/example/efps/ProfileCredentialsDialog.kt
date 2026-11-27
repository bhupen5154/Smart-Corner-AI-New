package com.example.efps

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.R

/**
 * Lightweight, fast popup dialog for saving and auto-filling
 * Login ID, Password, and FPSUID credentials locally on device.
 */
class ProfileCredentialsDialog() : DialogFragment() {

    private var profileCredentialsManager: ProfileCredentialsManager? = null
    private var onAutoFillRequested: (() -> Unit)? = null

    constructor(
        profileCredentialsManager: ProfileCredentialsManager,
        onAutoFillRequested: () -> Unit
    ) : this() {
        this.profileCredentialsManager = profileCredentialsManager
        this.onAutoFillRequested = onAutoFillRequested
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        dialog?.window?.apply {
            requestFeature(Window.FEATURE_NO_TITLE)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        return inflater.inflate(R.layout.dialog_profile_credentials, container, false)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val manager = profileCredentialsManager ?: ProfileCredentialsManager(requireContext())

        val etLoginId = view.findViewById<EditText>(R.id.etProfileLoginId)
        val etPassword = view.findViewById<EditText>(R.id.etProfilePassword)
        val etFpsUid = view.findViewById<EditText>(R.id.etProfileFpsUid)
        val btnClose = view.findViewById<ImageView>(R.id.btnProfileDialogClose)
        val btnClear = view.findViewById<Button>(R.id.btnProfileClear)
        val btnAutoFill = view.findViewById<Button>(R.id.btnProfileAutoFill)
        val btnSave = view.findViewById<Button>(R.id.btnProfileSave)

        // Pre-fill with existing saved credentials
        etLoginId.setText(manager.loginId)
        etPassword.setText(manager.password)
        etFpsUid.setText(manager.fpsUid)

        btnClose.setOnClickListener {
            dismiss()
        }

        btnClear.setOnClickListener {
            etLoginId.setText("")
            etPassword.setText("")
            etFpsUid.setText("")
            manager.save("", "", "")
            Toast.makeText(requireContext(), getString(R.string.profile_cleared_toast), Toast.LENGTH_SHORT).show()
        }

        btnSave.setOnClickListener {
            val login = etLoginId.text.toString().trim()
            val pass = etPassword.text.toString()
            val fps = etFpsUid.text.toString().trim()

            manager.save(login, pass, fps)
            Toast.makeText(requireContext(), getString(R.string.profile_saved_toast), Toast.LENGTH_SHORT).show()
            dismiss()
        }

        btnAutoFill.setOnClickListener {
            val login = etLoginId.text.toString().trim()
            val pass = etPassword.text.toString()
            val fps = etFpsUid.text.toString().trim()

            manager.save(login, pass, fps)
            onAutoFillRequested?.invoke()
            Toast.makeText(requireContext(), getString(R.string.profile_autofilled_toast), Toast.LENGTH_SHORT).show()
            dismiss()
        }
    }
}
