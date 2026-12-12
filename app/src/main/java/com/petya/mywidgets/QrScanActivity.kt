package com.petya.mywidgets

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.barcode.Barcode
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * QR scanner fully embedded in My Widgets.
 * CameraX supplies the camera stream and bundled ML Kit decodes QR codes on-device.
 * Scanned links are never opened without an explicit user tap.
 */
class QrScanActivity : ComponentActivity() {

    private lateinit var previewView: PreviewView
    private var cameraController: LifecycleCameraController? = null
    private var barcodeScanner: BarcodeScanner? = null
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val scanHandled = AtomicBoolean(false)
    private var permissionRequestPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScannerUi()

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionRequestPending = true
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
        } else {
            startScanner()
        }
    }

    private fun buildScannerUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))
        root.addView(ScanGuideView(this), FrameLayout.LayoutParams(-1, -1))

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xDD000000.toInt(), 0x66000000)
            )
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { finish() }
        }
        header.addView(back, LinearLayout.LayoutParams(dp(42), dp(48)))
        header.addView(TextView(this).apply {
            text = "Сканер QR"
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            setPadding(dp(8), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(18), dp(22), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(0xDD000000.toInt(), 0x66000000)
            )
        }
        footer.addView(TextView(this).apply {
            text = "Наведите рамку на QR-код"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        footer.addView(TextView(this).apply {
            text = "Сканирование происходит прямо в My Widgets"
            textSize = 12f
            setTextColor(0xFFD1D5DB.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        })
        root.addView(footer, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)
    }

    private fun startScanner() {
        if (isFinishing || cameraController != null) return

        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = BarcodeScanning.getClient(options)
        barcodeScanner = scanner

        val controller = LifecycleCameraController(this).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
        controller.setImageAnalysisAnalyzer(
            analysisExecutor,
            ImageAnalysis.Analyzer { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage == null || scanHandled.get()) {
                    imageProxy.close()
                    return@Analyzer
                }

                val image = try {
                    InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                } catch (_: Exception) {
                    imageProxy.close()
                    return@Analyzer
                }

                scanner.process(image)
                    .addOnSuccessListener { codes ->
                        val value = codes.firstOrNull {
                            it.format == Barcode.FORMAT_QR_CODE && !it.rawValue.isNullOrBlank()
                        }?.rawValue?.trim()

                        if (!value.isNullOrBlank() && scanHandled.compareAndSet(false, true)) {
                            runOnUiThread {
                                controller.clearImageAnalysisAnalyzer()
                                showResult(value)
                            }
                        }
                    }
                    .addOnFailureListener {
                        // Transient frame-analysis errors should not stop the camera stream.
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            }
        }

        cameraController = controller
        try {
            previewView.controller = controller
            controller.bindToLifecycle(this)
        } catch (_: Exception) {
            controller.clearImageAnalysisAnalyzer()
            Toast.makeText(this, "Не удалось запустить камеру. Проверь разрешение на камеру.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun showResult(contents: String) {
        val parsed = try { Uri.parse(contents) } catch (_: Exception) { null }
        val safeLink = parsed?.takeIf {
            it.scheme.equals("https", true) || it.scheme.equals("http", true)
        }

        val dialog = AlertDialog.Builder(this)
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
            dialog.setPositiveButton("Открыть ссылку") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, safeLink))
                } catch (_: Exception) {
                    Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
                }
                finish()
            }
        }
        dialog.setOnCancelListener { finish() }.show()
    }

    @Deprecated("Deprecated in Android")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_CAMERA || !permissionRequestPending) return
        permissionRequestPending = false
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startScanner()
        } else {
            Toast.makeText(this, "Для сканирования нужен доступ к камере", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onDestroy() {
        cameraController?.clearImageAnalysisAnalyzer()
        previewView.controller = null
        barcodeScanner?.close()
        analysisExecutor.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val REQUEST_CAMERA = 7401
    }
}

/** Four corner guides leave the QR itself unobstructed. */
private class ScanGuideView(context: android.content.Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = minOf(width * .72f, 290f * density)
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        val arm = side * .17f
        val radius = 22f * density
        val r = RectF(left, top, left + side, top + side)

        // Each corner is drawn as two separate strokes for a clear scanning window.
        canvas.drawLine(r.left, r.top + radius, r.left, r.top + arm, paint)
        canvas.drawLine(r.left, r.top, r.left + arm, r.top, paint)
        canvas.drawLine(r.right - arm, r.top, r.right, r.top, paint)
        canvas.drawLine(r.right, r.top, r.right, r.top + arm, paint)
        canvas.drawLine(r.left, r.bottom - arm, r.left, r.bottom, paint)
        canvas.drawLine(r.left, r.bottom, r.left + arm, r.bottom, paint)
        canvas.drawLine(r.right - arm, r.bottom, r.right, r.bottom, paint)
        canvas.drawLine(r.right, r.bottom - arm, r.right, r.bottom, paint)
    }
}
