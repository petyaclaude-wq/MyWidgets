package com.petya.mywidgets

import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import com.google.zxing.integration.android.IntentIntegrator
import com.google.zxing.integration.android.IntentResult
import com.journeyapps.barcodescanner.CaptureActivity

/** Camera-based QR reader. Scanned links are never opened without an explicit user tap. */
class QrScanActivity : Activity() {
    private var scanStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 7401)
        } else launchScanner()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 7401) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) launchScanner()
        else { Toast.makeText(this, "Для сканирования нужен доступ к камере", Toast.LENGTH_LONG).show(); finish() }
    }

    private fun launchScanner() {
        if (scanStarted) return
        scanStarted = true
        IntentIntegrator(this)
            .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            .setPrompt("Наведите камеру на QR-код")
            .setBeepEnabled(false)
            // Back camera + unlocked orientation lets ZXing use the device's
            // actual preview rotation and autofocus behavior across launchers/phones.
            .setCameraId(0)
            .setOrientationLocked(false)
            .setBarcodeImageEnabled(false)
            .setCaptureActivity(QrCaptureActivity::class.java)
            .initiateScan()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val result: IntentResult? = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (result == null) return
        val contents = result.contents?.trim().orEmpty()
        if (contents.isBlank()) {
            Toast.makeText(this, "Сканирование отменено", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val url = try { Uri.parse(contents) } catch (_: Exception) { null }
        val safeLink = url?.takeIf { it.scheme.equals("https", true) || it.scheme.equals("http", true) }
        val builder = AlertDialog.Builder(this)
            .setTitle("QR-код распознан")
            .setMessage(contents)
            .setNeutralButton("Скопировать") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("QR-код", contents))
                Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("Закрыть") { _, _ -> finish() }
        if (safeLink != null) {
            builder.setPositiveButton("Открыть ссылку") { _, _ ->
                try { startActivity(Intent(Intent.ACTION_VIEW, safeLink)) }
                catch (_: Exception) { Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show() }
                finish()
            }
        }
        builder.setOnCancelListener { finish() }.show()
    }
}

/** CaptureActivity is explicitly portrait so the camera UI cannot rotate sideways. */
class QrCaptureActivity : CaptureActivity()
