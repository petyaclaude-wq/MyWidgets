package com.petya.mywidgets
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

/** Google Code Scanner через Google Play services; QR-ссылки не открываются автоматически. */
class QrScanActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);startGoogleScanner()}
    private fun startGoogleScanner(){
        if(isFinishing||isDestroyed)return
        val options=GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        GmsBarcodeScanning.getClient(this,options).startScan()
            .addOnSuccessListener{barcode->
                val value=barcode.rawValue?.trim()
                if(value.isNullOrBlank()){Toast.makeText(this,"QR-код не содержит текста",Toast.LENGTH_SHORT).show();finish()}
                else showResult(value)
            }.addOnCanceledListener{finish()}.addOnFailureListener{showScannerError()}
    }
    private fun showScannerError(){
        if(isFinishing||isDestroyed)return
        AlertDialog.Builder(this).setTitle("Сканер недоступен")
            .setMessage("Google Code Scanner не удалось запустить. Проверь, что Google Play services обновлены и доступны на устройстве, затем попробуй ещё раз.")
            .setPositiveButton("Повторить"){_,_->startGoogleScanner()}
            .setNegativeButton("Закрыть"){_,_->finish()}.setOnCancelListener{finish()}.show()
    }
    private fun showResult(contents:String){
        if(isFinishing||isDestroyed)return
        val parsed=try{Uri.parse(contents)}catch(_:Exception){null}
        val safeLink=parsed?.takeIf{
            (it.scheme.equals("https",true)||it.scheme.equals("http",true)) &&
                !it.host.isNullOrBlank()
        }
        val dialog=AlertDialog.Builder(this).setTitle("QR-код распознан").setMessage(contents)
            .setNeutralButton("Скопировать"){_,_->
                val clipboard=getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("QR-код",contents))
                Toast.makeText(this,"Скопировано",Toast.LENGTH_SHORT).show();finish()
            }.setNegativeButton("Закрыть"){_,_->finish()}
        if(safeLink!=null){
            val host = try {
                java.net.IDN.toASCII(safeLink.host.orEmpty(), java.net.IDN.USE_STD3_ASCII_RULES)
            } catch (_: Exception) { safeLink.host.orEmpty() }
            val insecureHttp = safeLink.scheme.equals("http", true)
            val openLink = {
                try{startActivity(Intent(Intent.ACTION_VIEW,safeLink))}
                catch(_:Exception){Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show()}
                finish()
            }
            if(insecureHttp){
                dialog.setPositiveButton("Проверить ссылку"){_,_->
                    AlertDialog.Builder(this)
                        .setTitle("Сайт без HTTPS")
                        .setMessage("Адрес: $host\n\nСоединение HTTP не шифруется. Данные могут быть перехвачены или изменены. Открывай ссылку только если доверяешь этому сайту.")
                        .setPositiveButton("Открыть сайт"){_,_->openLink()}
                        .setNegativeButton("Отмена",null)
                        .show()
                }
            }else{
                dialog.setPositiveButton("Открыть ссылку"){_,_->openLink()}
            }
        }
        dialog.setOnCancelListener{finish()}.show()
    }
}
