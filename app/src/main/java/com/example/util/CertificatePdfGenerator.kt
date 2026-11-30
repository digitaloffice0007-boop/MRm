package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.R
import com.example.model.CertificateRecord
import java.io.File
import java.io.FileOutputStream

object CertificatePdfGenerator {

    fun exportCertificatePdf(context: Context, cert: CertificateRecord): Result<String> {
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // A4 Landscape
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Background
            canvas.drawColor(Color.parseColor("#F8FAFC"))

            // Outer Emerald & Gold Border
            val outerBorder = Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = 10f
                color = Color.parseColor("#10B981")
            }
            canvas.drawRect(24f, 24f, 818f, 571f, outerBorder)

            val innerBorder = Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#F59E0B")
            }
            canvas.drawRect(38f, 38f, 804f, 557f, innerBorder)

            // Header Brand
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#059669")
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("CODELINGO ACADEMY", 421f, 95f, brandPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 38f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("CERTIFICATE OF ACHIEVEMENT", 421f, 152f, titlePaint)

            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 18f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("This certifies that", 421f, 200f, subtitlePaint)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(cert.studentName, 421f, 255f, namePaint)

            // Divider under name
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 2f
            }
            canvas.drawLine(180f, 272f, 662f, 272f, linePaint)

            canvas.drawText("has successfully completed the programming curriculum for", 421f, 315f, subtitlePaint)

            val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#10B981")
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(cert.courseTitle, 421f, 362f, coursePaint)

            // Seal Emblem
            val sealBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_certificate_seal)
            if (sealBitmap != null) {
                canvas.drawBitmap(sealBitmap, null, Rect(371, 390, 471, 490), null)
            }

            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 14f
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("Completion Date: ${cert.completionDate}", 70f, 490f, metaPaint)
            canvas.drawText("Certificate ID: ${cert.verificationCode}", 70f, 515f, metaPaint)
            canvas.drawText("Verify at: https://codelingo.app/verify/${cert.verificationCode}", 70f, 538f, metaPaint)

            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 15f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("CodeLingo Academic Board", 772f, 515f, sigPaint)

            document.finishPage(page)

            val fileName = "CodeLingo_${cert.verificationCode}.pdf"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create Downloads entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    document.writeTo(out)
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    document.writeTo(out)
                }
            }
            document.close()
            Result.success("Saved $fileName to Downloads")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
