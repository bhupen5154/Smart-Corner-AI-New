package com.example.efps

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.webkit.WebView
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial

class PrintPreviewDialog(
    private val htmlContent: String,
    private val smartSettingsManager: SmartSettingsManager
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val activity = requireActivity()
        val dialogView = activity.layoutInflater.inflate(R.layout.dialog_print_preview, null)

        val webViewPreview = dialogView.findViewById<WebView>(R.id.webViewPreview)
        val btnClose = dialogView.findViewById<ImageView>(R.id.btnClosePreview)
        val swAuto = dialogView.findViewById<SwitchMaterial>(R.id.swAutoPrintPreview)
        val btnSavePdf = dialogView.findViewById<MaterialButton>(R.id.btnSavePdf)
        val btnActionPrint = dialogView.findViewById<MaterialButton>(R.id.btnActionPrint)

        val dialog = MaterialAlertDialogBuilder(activity)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // Setup switch 10 state
        swAuto.isChecked = smartSettingsManager.getBoolean(SmartSettingsManager.KEY_AUTO_SEARCH_AGAIN_ON_PRINT, true)
        swAuto.setOnCheckedChangeListener { _, isChecked ->
            smartSettingsManager.setBoolean(SmartSettingsManager.KEY_AUTO_SEARCH_AGAIN_ON_PRINT, isChecked)
        }

        btnClose.setOnClickListener { dialog.dismiss() }

        // Configure preview WebView with A4 formatting
        val settings = webViewPreview.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true

        val a4Html = """
            <html>
            <head>
            <style>
                @page { size: A4 portrait; margin: 15mm; }
                body {
                    width: 210mm;
                    min-height: 297mm;
                    margin: 0 auto;
                    padding: 15mm;
                    background: #ffffff;
                    color: #000000;
                    font-family: Arial, sans-serif;
                    box-sizing: border-box;
                }
                table { width: 100% !important; border-collapse: collapse; }
                th, td { border: 1px solid #ccc; padding: 6px; font-size: 12pt; }
            </style>
            </head>
            <body>
            $htmlContent
            </body>
            </html>
        """.trimIndent()

        webViewPreview.loadDataWithBaseURL(null, a4Html, "text/html", "utf-8", null)

        btnSavePdf.setOnClickListener {
            Toast.makeText(activity, "Saving Bill as A4 PDF...", Toast.LENGTH_SHORT).show()
            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
            val printAdapter = webViewPreview.createPrintDocumentAdapter("eFPS_Bill_A4")
            printManager?.print("eFPS_Bill_A4", printAdapter, android.print.PrintAttributes.Builder().setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4).build())
            dialog.dismiss()
        }

        btnActionPrint.setOnClickListener {
            Toast.makeText(activity, "Print - Coming Soon", Toast.LENGTH_SHORT).show()
        }

        return dialog
    }
}
