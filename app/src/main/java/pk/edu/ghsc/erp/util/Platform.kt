package pk.edu.ghsc.erp.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.OpenableColumns
import android.webkit.WebView
import android.webkit.WebViewClient

fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

object Platform {

    /** Opens WhatsApp via https://wa.me/{phone}?text={encodedMessage}. Returns false if nothing can handle it. */
    fun openWhatsApp(ctx: Context, phone: String, message: String): Boolean {
        val uri = Uri.parse("https://wa.me/${waPhone(phone)}?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    private val printing = ArrayList<WebView>()

    /** Renders HTML in an off-screen WebView and hands it to the Android Print Framework (Print / Save as PDF). */
    fun printHtml(ctx: Context, jobName: String, html: String): Boolean {
        val activity = ctx.findActivity() ?: return false
        return try {
            val wv = WebView(activity)
            var started = false
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    if (started) return
                    started = true
                    val pm = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    val attrs = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                    pm.print(jobName, view.createPrintDocumentAdapter(jobName), attrs)
                    printing.remove(view)
                }
            }
            printing.add(wv)
            wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun readBytes(ctx: Context, uri: Uri): ByteArray? = try {
        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    } catch (e: Exception) {
        null
    }

    fun writeText(ctx: Context, uri: Uri, text: String): Boolean = try {
        ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    } catch (e: Exception) {
        false
    }

    fun displayName(ctx: Context, uri: Uri): String {
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) return c.getString(i) ?: "file"
            }
        } catch (e: Exception) {
            // fall through
        }
        return uri.lastPathSegment ?: "file"
    }

    fun fileSizeKb(ctx: Context, uri: Uri): Int {
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.SIZE)
                if (i >= 0 && c.moveToFirst()) return (c.getLong(i) / 1024).toInt().coerceAtLeast(1)
            }
        } catch (e: Exception) {
            // fall through
        }
        return 1
    }
}
