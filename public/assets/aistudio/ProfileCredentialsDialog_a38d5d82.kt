package com.example.efpssmart

import android.app.Dialog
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

/**
 * Lightweight, fast popup dialog for saving and auto-filling
 * Login ID, Password, and FPSUID credentials locally on device.
 */
class ProfileCredentialsDialog(
    private val profileCredentialsManager: ProfileCredentialsManager,
    private val onAutoFillRequested: () -> Unit
) : DialogFragment() {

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

        val etLoginId = view.findViewById<EditText>(R.id.etProfileLoginId)
        val etPassword = view.findViewById<EditText>(R.id.etProfilePassword)
        val etFpsUid = view.findViewById<EditText>(R.id.etProfileFpsUid)
        val btnClose = view.findViewById<ImageView>(R.id.btnProfileDialogClose)
        val btnClear = view.findViewById<Button>(R.id.btnProfileClear)
        val btnAutoFill = view.findViewById<Button>(R.id.btnProfileAutoFill)
        val btnSave = view.findViewById<Button>(R.id.btnProfileSave)

        // Pre-fill with existing saved credentials
        etLoginId.setText(profileCredentialsManager.loginId)
        etPassword.setText(profileCredentialsManager.password)
        etFpsUid.setText(profileCredentialsManager.fpsUid)

        btnClose.setOnClickListener {
            dismiss()
        }

        btnClear.setOnClickListener {
            etLoginId.setText("")
            etPassword.setText("")
            etFpsUid.setText("")
            profileCredentialsManager.save("", "", "")
            Toast.makeText(requireContext(), getString(R.string.profile_cleared_toast), Toast.LENGTH_SHORT).show()
        }

        btnSave.setOnClickListener {
            val login = etLoginId.text.toString().trim()
            val pass = etPassword.text.toString()
            val fps = etFpsUid.text.toString().trim()

            profileCredentialsManager.save(login, pass, fps)
            Toast.makeText(requireContext(), getString(R.string.profile_saved_toast), Toast.LENGTH_SHORT).show()
            dismiss()
        }

        btnAutoFill.setOnClickListener {
            val login = etLoginId.text.toString().trim()
            val pass = etPassword.text.toString()
            val fps = etFpsUid.text.toString().trim()

            profileCredentialsManager.save(login, pass, fps)
            onAutoFillRequested()
            Toast.makeText(requireContext(), getString(R.string.profile_autofilled_toast), Toast.LENGTH_SHORT).show()
            dismiss()
        }
    }
}
