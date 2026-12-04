package com.example.efps

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.R
import com.google.android.material.textfield.TextInputEditText

class ProfileCredentialsDialog(
    private val credentialsManager: ProfileCredentialsManager,
    private val onSaved: () -> Unit
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_profile_credentials, null)

        val etLoginId = view.findViewById<TextInputEditText>(R.id.etLoginId)
        val etPassword = view.findViewById<TextInputEditText>(R.id.etPassword)
        val etFpsUid = view.findViewById<TextInputEditText>(R.id.etFpsUid)
        val btnClear = view.findViewById<Button>(R.id.btnProfileClear)
        val btnCancel = view.findViewById<Button>(R.id.btnProfileCancel)
        val btnSave = view.findViewById<Button>(R.id.btnProfileSave)

        etLoginId.setText(credentialsManager.loginId)
        etPassword.setText(credentialsManager.password)
        etFpsUid.setText(credentialsManager.fpsUid)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .create()

        btnClear.setOnClickListener {
            credentialsManager.clearAll()
            etLoginId.setText("")
            etPassword.setText("")
            etFpsUid.setText("")
            Toast.makeText(requireContext(), "Profile details cleared", Toast.LENGTH_SHORT).show()
        }

        btnCancel.setOnClickListener {
            dismiss()
        }

        btnSave.setOnClickListener {
            val loginId = etLoginId.text?.toString().orEmpty()
            val password = etPassword.text?.toString().orEmpty()
            val fpsUid = etFpsUid.text?.toString().orEmpty()
            credentialsManager.saveAll(loginId, password, fpsUid)
            Toast.makeText(requireContext(), "Profile saved locally!", Toast.LENGTH_SHORT).show()
            onSaved()
            dismiss()
        }

        return dialog
    }
}
