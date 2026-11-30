package com.harmanibike.tata.onnxpoc

import android.app.Activity
import android.os.Bundle
import android.os.Debug
import android.os.SystemClock
import android.view.Gravity
import android.widget.ScrollView
import android.widget.TextView
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import java.io.File
import java.nio.LongBuffer
import java.util.Locale

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val message = TextView(this).apply {
            text = "Tata ONNX PoC\n\nMembandingkan profil A dan B..."
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
        }
        setContentView(ScrollView(this).apply { addView(message) })
        Thread {
            val status = runComparison()
            runOnUiThread { message.text = status }
        }.start()
    }

    private fun runComparison(): String {
        val pssStart = Debug.getPss()
        return try {
            val environment = OrtEnvironment.getEnvironment()
            val reports = listOf(
                runProfile(environment, "A — baseline h128/l2", "tata_transformer_a.onnx"),
                runProfile(environment, "B — kandidat h192/l2", "tata_transformer_b.onnx")
            )
            "Tata ONNX PoC\n\nPERBANDINGAN PROFIL A vs B\nONNX Runtime: ${environment.version}\n\n" +
                reports.joinToString("\n\n--------------------\n\n") +
                "\n\nPSS proses awal: ${pssStart / 1024} MB\nPSS akhir: ${Debug.getPss() / 1024} MB" +
                "\n\nCatatan: kedua model berbobot acak sintetis, bukan model bahasa Tata terlatih. " +
                "PSS adalah snapshot proses termasuk native, bukan peak RAM atau memori eksklusif model."
        } catch (error: Exception) {
            "Perbandingan ONNX gagal.\n\n${error.javaClass.simpleName}: ${error.message ?: "Tidak ada detail"}"
        }
    }

    private fun runProfile(environment: OrtEnvironment, label: String, assetName: String): String {
        val modelFile = File(cacheDir, assetName)
        try {
            val copyStart = SystemClock.elapsedRealtimeNanos()
            assets.open(assetName).use { input ->
                modelFile.outputStream().use { output -> input.copyTo(output) }
            }
            val copyMs = (SystemClock.elapsedRealtimeNanos() - copyStart) / 1_000_000.0
            val openStart = SystemClock.elapsedRealtimeNanos()
            TataOnnxRuntimeProbe.open(modelFile).use { probe ->
                val openMs = (SystemClock.elapsedRealtimeNanos() - openStart) / 1_000_000.0
                check(probe.inputNames == setOf("input_ids"))
                check(probe.outputNames == setOf("logits"))
                val afterSessionPss = Debug.getPss()
                val latencies = mutableListOf<String>()
                var maxPss = afterSessionPss
                for (sequence in listOf(1, 32, 64, 128)) {
                    val ids = LongArray(sequence) { (it % 4 + 4).toLong() }
                    fun infer() {
                        OnnxTensor.createTensor(
                            environment, LongBuffer.wrap(ids), longArrayOf(1, sequence.toLong())
                        ).use { tensor ->
                            probe.run(mapOf("input_ids" to tensor)).use { result ->
                                @Suppress("UNCHECKED_CAST")
                                val logits = result[0].value as Array<Array<FloatArray>>
                                check(logits.size == 1 && logits[0].size == sequence)
                                check(logits[0][0].size == 516)
                                check(logits[0][0].all { it.isFinite() })
                            }
                        }
                    }
                    repeat(3) { infer() }
                    val times = LongArray(10) {
                        val start = SystemClock.elapsedRealtimeNanos()
                        infer()
                        SystemClock.elapsedRealtimeNanos() - start
                    }.sorted()
                    maxPss = maxOf(maxPss, Debug.getPss())
                    val median = (times[4] + times[5]) / 2.0 / 1_000_000.0
                    latencies += "• 1×$sequence token: ${"%.2f".format(Locale.US, median)} ms"
                }
                return "$label\nModel: ${modelFile.length() / 1024} KB\nSalin: ${"%.2f".format(Locale.US, copyMs)} ms\nBuka sesi: ${"%.2f".format(Locale.US, openMs)} ms\nPSS setelah sesi: ${afterSessionPss / 1024} MB\nPSS snapshot tertinggi: ${maxPss / 1024} MB\n${latencies.joinToString("\n")}"
            }
        } finally {
            modelFile.delete()
        }
    }
}
