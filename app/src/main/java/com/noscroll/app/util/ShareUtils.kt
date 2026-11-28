package com.noscroll.app.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.noscroll.app.data.AppGraph
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ShareUtils {

    private const val WHATSAPP = "com.whatsapp"
    private const val TAG = "NoScrollShare"
    private val main = Handler(Looper.getMainLooper())

    private fun versionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "1.0.0"

    private fun apkFile(context: Context): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val target = File(dir, "NoScroll-${versionName(context)}.apk")
        val source = File(context.applicationInfo.sourceDir)
        if (!target.exists() || target.length() != source.length()) {
            source.copyTo(target, overwrite = true)
        }
        return target
    }

    private fun zipFile(context: Context): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val target = File(dir, "NoScroll-${versionName(context)}.zip")
        val apk = apkFile(context)
        ZipOutputStream(FileOutputStream(target)).use { zip ->
            zip.putNextEntry(ZipEntry(apk.name))
            apk.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        return target
    }

    private fun uri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareApk(context: Context) {
        prepare(context) {
            val file = apkFile(context)
            val content = uri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, content)
                clipData = ClipData.newRawUri("NoScroll", content)
                putExtra(Intent.EXTRA_SUBJECT, "NoScroll")
                putExtra(Intent.EXTRA_TEXT, message(false))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            main.post {
                context.startActivity(
                    Intent.createChooser(intent, "Condividi NoScroll")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun shareZipToWhatsApp(context: Context) {
        prepare(context) {
            val file = zipFile(context)
            val content = uri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                setPackage(WHATSAPP)
                putExtra(Intent.EXTRA_STREAM, content)
                clipData = ClipData.newRawUri("NoScroll", content)
                putExtra(Intent.EXTRA_SUBJECT, "NoScroll")
                putExtra(Intent.EXTRA_TEXT, message(true))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            main.post {
                if (intent.resolveActivity(context.packageManager) == null) {
                    intent.setPackage(null)
                    context.startActivity(
                        Intent.createChooser(intent, "Condividi NoScroll")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } else {
                    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
    }

    fun shareMessage(context: Context) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NoScroll")
            putExtra(Intent.EXTRA_TEXT, message(false))
        }
        context.startActivity(
            Intent.createChooser(intent, "Condividi NoScroll")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun prepare(context: Context, action: () -> Unit) {
        Thread {
            runCatching { action() }
                .onFailure {
                    Log.e(TAG, "share failed", it)
                    main.post {
                        Toast.makeText(context, "Condivisione non disponibile", Toast.LENGTH_SHORT).show()
                    }
                }
        }.start()
    }

    private fun message(zipped: Boolean): String {
        val language = AppGraph.settings.get().language
        fun s(key: String) = Localization.tr(language, key)
        return buildString {
            appendLine(s("NoScroll — meno scroll, più tempo."))
            appendLine()
            if (zipped) {
                appendLine(s("Ti invio NoScroll in ZIP perché WhatsApp spesso blocca gli APK."))
                appendLine(s("1. Estrai lo ZIP"))
                appendLine(s("2. Installa NoScroll.apk"))
            } else {
                appendLine(s("Installa l'APK allegato."))
            }
            appendLine(s("3. Apri NoScroll"))
            appendLine(s("4. Attiva l'Accessibilità"))
            appendLine(s("5. Abilita i social in Impostazioni e scegli la modalità per ognuno."))
            appendLine()
            appendLine(s("Android 13+: se l'Accessibilità è bloccata, vai in App → NoScroll → ⋮ → Consenti impostazioni limitate."))
            appendLine(s("Nessun dato lascia il telefono. Solo Android."))
        }
    }
}
