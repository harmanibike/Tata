package com.harmanibike.voiceo3

import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.DashPathEffect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagram belajar yang digambar langsung dengan Canvas. Tidak membutuhkan internet,
 * model AI, atau aset gambar eksternal.
 */
internal class VisualLearningDialog(private val context: Context, private val store: KnowledgeStore) {
    private data class Diagram(
        val title: String,
        val formula: String,
        val explanation: String,
        val shape: Shape
    )
    private enum class Shape { TRIANGLE, SQUARE, RECTANGLE, CIRCLE, CUBE, CUBOID }

    private val diagrams = listOf(
        Diagram("Segitiga", "L = ½ × alas × tinggi", "Alas adalah sisi bawah segitiga. Tinggi adalah garis tegak lurus dari alas menuju titik puncak.", Shape.TRIANGLE),
        Diagram("Persegi", "L = sisi × sisi", "Persegi memiliki empat sisi sama panjang dan empat sudut siku-siku.", Shape.SQUARE),
        Diagram("Persegi panjang", "L = panjang × lebar", "Panjang adalah sisi mendatar yang lebih panjang; lebar adalah sisi tegaknya.", Shape.RECTANGLE),
        Diagram("Lingkaran", "L = π × r²", "r adalah jari-jari, yaitu jarak dari titik pusat ke tepi lingkaran.", Shape.CIRCLE),
        Diagram("Kubus", "V = sisi × sisi × sisi", "Kubus memiliki enam sisi berbentuk persegi dengan ukuran sama.", Shape.CUBE),
        Diagram("Balok", "V = panjang × lebar × tinggi", "Balok memiliki tiga ukuran utama: panjang, lebar, dan tinggi.", Shape.CUBOID)
    )

    fun show() {
        val saved = store.getVisualDiagrams()
        val labels = buildList {
            if (saved.isNotEmpty()) add("Gambar tersimpan di database (${saved.size})")
            addAll(diagrams.map { it.title })
        }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("Tata Visual Learning")
            .setItems(labels) { _, index ->
                if (saved.isNotEmpty() && index == 0) showSavedDiagrams(saved)
                else {
                    val shapeIndex = index - if (saved.isNotEmpty()) 1 else 0
                    diagrams.getOrNull(shapeIndex)?.let { showPreview(it) }
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showSavedDiagrams(records: List<VisualDiagramRecord>) {
        if (records.isEmpty()) {
            Toast.makeText(context, "Belum ada gambar tersimpan di database.", Toast.LENGTH_SHORT).show()
            show()
            return
        }
        val labels = records.map { "${it.title}  •  ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date(it.createdAt))}" }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("Galeri database Tata")
            .setItems(labels) { _, index -> records.getOrNull(index)?.let { showSavedDiagram(it) } }
            .setNegativeButton("Kembali") { _, _ -> show() }
            .show()
    }

    private fun showSavedDiagram(record: VisualDiagramRecord) {
        val bytes = store.getVisualDiagramImage(record.id)
        if (bytes == null) {
            Toast.makeText(context, "Data gambar tidak ditemukan.", Toast.LENGTH_SHORT).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val image = ImageView(context).apply {
            setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        panel.addView(image, LinearLayout.LayoutParams(-1, dp(280)))
        panel.addView(TextView(context).apply {
            text = "Rumus: ${record.formula}\n\n${record.explanation}"
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(8), 0, dp(4))
        })
        AlertDialog.Builder(context)
            .setTitle(record.title)
            .setView(ScrollView(context).apply { addView(panel) })
            .setPositiveButton("Hapus dari database") { _, _ ->
                AlertDialog.Builder(context)
                    .setTitle("Hapus gambar?")
                    .setMessage("Gambar ini akan dihapus dari database lokal Tata. File PNG di galeri perangkat tidak ikut dihapus.")
                    .setPositiveButton("Hapus") { _, _ ->
                        store.deleteVisualDiagram(record.id)
                        Toast.makeText(context, "Gambar dihapus dari database Tata.", Toast.LENGTH_SHORT).show()
                        showSavedDiagrams(store.getVisualDiagrams())
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
            .setNegativeButton("Kembali") { _, _ -> showSavedDiagrams(store.getVisualDiagrams()) }
            .show()
    }

    private fun showPreview(diagram: Diagram) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val drawing = DiagramCanvas(context, diagram.shape)
        panel.addView(drawing, LinearLayout.LayoutParams(-1, dp(250)))
        val formula = TextView(context).apply {
            text = "Rumus: ${diagram.formula}"
            textSize = 17f
            setTextColor(Color.rgb(25, 65, 120))
            setPadding(0, dp(10), 0, dp(6))
        }
        panel.addView(formula)
        val explanation = TextView(context).apply {
            text = diagram.explanation
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }
        panel.addView(explanation)
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle("Sketsa ${diagram.title}")
            .setView(scroll)
            .setPositiveButton("Simpan ke database") { _, _ -> saveToDatabase(panel, diagram) }
            .setNeutralButton("Ekspor PNG") { _, _ -> savePng(panel, diagram.title) }
            .setNegativeButton("Kembali") { _, _ -> show() }
            .show()
    }

    private fun saveToDatabase(view: View, diagram: Diagram) {
        runCatching {
            val bitmap = renderBitmap(view)
            val output = java.io.ByteArrayOutputStream()
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Gagal membuat gambar PNG." }
            bitmap.recycle()
            store.saveVisualDiagram(
                diagram.title, diagram.shape.name, diagram.formula, diagram.explanation, output.toByteArray()
            )
        }.onSuccess {
            Toast.makeText(context, "Gambar berhasil disimpan ke database lokal Tata.", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Gagal menyimpan ke database: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderBitmap(view: View): Bitmap {
        val width = (view.width.takeIf { it > 0 } ?: dp(640)).coerceAtLeast(dp(320))
        val height = (view.height.takeIf { it > 0 } ?: dp(500)).coerceAtLeast(dp(250))
        if (view.width <= 0 || view.height <= 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST)
            )
            view.layout(0, 0, width, view.measuredHeight.coerceAtLeast(dp(250)))
        }
        val bitmap = Bitmap.createBitmap(width, (view.height.takeIf { it > 0 } ?: height), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun savePng(view: View, title: String) {
        val bitmap = renderBitmap(view)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Tata_${title.replace(' ', '_')}_$stamp.png"
        runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tata AI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Media penyimpanan tidak tersedia.")
                resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    ?: error("Gagal membuka file PNG.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val directory = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: error("Folder penyimpanan aplikasi tidak tersedia.")
                val folder = File(directory, "Tata AI").apply { mkdirs() }
                FileOutputStream(File(folder, fileName)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            Toast.makeText(context, if (Build.VERSION.SDK_INT >= 29) "PNG tersimpan di Pictures/Tata AI." else "PNG tersimpan di folder Pictures/Tata AI milik aplikasi.", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Gagal menyimpan PNG: ${it.message}", Toast.LENGTH_LONG).show()
        }
        bitmap.recycle()
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    private class DiagramCanvas(context: Context, private val shape: Shape) : View(context) {
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 92, 160)
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 238, 252)
            style = Paint.Style.FILL
        }
        private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 45, 60)
            textSize = 15f * resources.displayMetrics.density
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        private val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 90, 55)
            style = Paint.Style.STROKE
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(9f, 7f), 0f)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.WHITE)
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w * .5f
            val top = h * .16f
            when (shape) {
                Shape.TRIANGLE -> drawTriangle(canvas, cx, top, w, h)
                Shape.SQUARE -> drawRectangle(canvas, w * .25f, h * .22f, w * .72f, h * .78f, "sisi")
                Shape.RECTANGLE -> drawRectangle(canvas, w * .18f, h * .28f, w * .80f, h * .72f, "panjang", "lebar")
                Shape.CIRCLE -> drawCircle(canvas, cx, h * .48f, minOf(w, h) * .30f)
                Shape.CUBE -> drawSolid(canvas, cx, h * .48f, w * .24f, true)
                Shape.CUBOID -> drawSolid(canvas, cx, h * .48f, w * .25f, false)
            }
        }

        private fun drawTriangle(c: Canvas, cx: Float, top: Float, w: Float, h: Float) {
            val left = w * .22f
            val right = w * .78f
            val bottom = h * .78f
            val apexX = cx + w * .05f
            val path = Path().apply {
                moveTo(left, bottom); lineTo(apexX, top); lineTo(right, bottom); close()
            }
            c.drawPath(path, fill)
            c.drawPath(path, line)
            c.drawLine(left, bottom + 15f, right, bottom + 15f, line)
            c.drawText("alas", cx - 16f, bottom + 38f, text)
            c.drawLine(apexX, top + 8f, apexX, bottom, guide)
            c.drawText("tinggi", apexX + 9f, (top + bottom) / 2f, text)
            c.drawText("puncak", apexX + 10f, top - 7f, text)
        }

        private fun drawRectangle(c: Canvas, l: Float, t: Float, r: Float, b: Float, horizontal: String, vertical: String = "") {
            c.drawRect(l, t, r, b, fill)
            c.drawRect(l, t, r, b, line)
            c.drawText(horizontal, (l + r) / 2f - 30f, b + 28f, text)
            if (vertical.isNotBlank()) c.drawText(vertical, r + 8f, (t + b) / 2f, text)
            else c.drawText("sisi", r + 8f, (t + b) / 2f, text)
        }

        private fun drawCircle(c: Canvas, cx: Float, cy: Float, radius: Float) {
            c.drawCircle(cx, cy, radius, fill)
            c.drawCircle(cx, cy, radius, line)
            c.drawCircle(cx, cy, 5f, line)
            c.drawLine(cx, cy, cx + radius, cy, guide)
            c.drawText("pusat", cx - 20f, cy - 12f, text)
            c.drawText("jari-jari (r)", cx + radius * .28f, cy - 12f, text)
        }

        private fun drawSolid(c: Canvas, cx: Float, cy: Float, size: Float, cube: Boolean) {
            val halfW = size
            val halfH = size * if (cube) 1f else .68f
            val dx = size * .48f
            val dy = size * -.32f
            val l = cx - halfW
            val r = cx + halfW
            val t = cy - halfH
            val b = cy + halfH
            val path = Path().apply {
                moveTo(l, t); lineTo(r, t); lineTo(r, b); lineTo(l, b); close()
                moveTo(l, t); lineTo(l + dx, t + dy); lineTo(r + dx, t + dy); lineTo(r, t)
                moveTo(r, t); lineTo(r + dx, t + dy); lineTo(r + dx, b + dy); lineTo(r, b)
            }
            c.drawPath(path, fill)
            c.drawPath(path, line)
            c.drawText(if (cube) "sisi" else "panjang", cx - 30f, b + 28f, text)
            c.drawText(if (cube) "sisi" else "tinggi", r + dx + 7f, cy, text)
            c.drawText(if (cube) "sisi" else "lebar", cx + dx, t + dy - 8f, text)
        }
    }
}
