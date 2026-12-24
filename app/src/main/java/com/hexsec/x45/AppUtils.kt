package com.hexsec.x45

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLang {
    private const val PREF_NAME = "x45_prefs"
    private const val KEY_ARABIC = "is_arabic"

    var isArabic: Boolean = false
        private set

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        isArabic = prefs.getBoolean(KEY_ARABIC, false)
    }

    fun toggle(context: Context): Boolean {
        isArabic = !isArabic
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ARABIC, isArabic)
            .apply()
        return isArabic
    }

    fun t(en: String, ar: String): String = if (isArabic) ar else en
}

object ReportUtils {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(
            context,
            AppLang.t("Copied to clipboard", "تم النسخ إلى الحافظة"),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun pasteFromClipboard(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                AppLang.t("Unable to open link", "تعذر فتح الرابط"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun saveReportTxt(context: Context, content: String, prefix: String) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "${prefix}_$stamp.txt"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, filename)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/X45_Reports")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore returned null")
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(content.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(
                    context,
                    AppLang.t("Saved → Downloads/X45_Reports/$filename", "تم الحفظ في التنزيلات: $filename"),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                    "X45_Reports"
                )
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, filename)
                outFile.writeText(content, Charsets.UTF_8)
                Toast.makeText(
                    context,
                    AppLang.t("Saved → ${outFile.absolutePath}", "تم الحفظ في: ${outFile.name}"),
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                AppLang.t("Save failed: ${e.message}", "فشل الحفظ: ${e.message}"),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun shareReportTxt(context: Context, content: String, prefix: String) {
        try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val dir = File(context.cacheDir, "reports")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "${prefix}_$stamp.txt")
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, content)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, AppLang.t("Share X45 Report", "مشاركة تقرير 𝕏 45"))
            )
        } catch (e: Exception) {
            Toast.makeText(
                context,
                AppLang.t("Share failed: ${e.message}", "فشلت المشاركة: ${e.message}"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
