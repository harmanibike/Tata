package com.harmanibike.voiceo3

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlin.math.ceil

/**
 * Renders a chat message containing explicit LaTeX delimiters with locally bundled KaTeX.
 * No remote scripts, fonts, network requests, or user HTML are used.
 */
@SuppressLint("SetJavaScriptEnabled")
internal class MathMessageView(
    context: Context,
    message: String,
    textColor: Int
) : WebView(context) {

    init {
        setBackgroundColor(Color.TRANSPARENT)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        settings.javaScriptEnabled = true
        settings.allowFileAccess = true
        settings.domStorageEnabled = false
        settings.setSupportZoom(false)
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                view.evaluateJavascript(
                    "(function(){return Math.max(document.body.scrollHeight,document.documentElement.scrollHeight);})()"
                ) { result ->
                    val cssPixels = result?.trim('"')?.toFloatOrNull() ?: return@evaluateJavascript
                    val targetHeight = ceil(cssPixels * resources.displayMetrics.density).toInt()
                        .coerceAtLeast((40 * resources.displayMetrics.density).toInt())
                    post {
                        layoutParams = layoutParams?.apply { height = targetHeight }
                            ?: android.widget.LinearLayout.LayoutParams(
                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                targetHeight
                            )
                        requestLayout()
                    }
                }
            }
        }
        loadDataWithBaseURL(
            "file:///android_asset/",
            buildDocument(message, textColor),
            "text/html",
            "UTF-8",
            null
        )
    }

    private fun buildDocument(message: String, textColor: Int): String {
        val color = String.format("#%06X", 0xFFFFFF and textColor)
        val content = formatMessage(message)
        return """
            <!doctype html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
            <style>
              html,body{margin:0;padding:0;background:transparent;color:$color;font-family:Roboto,"Arial",sans-serif;font-size:15px;line-height:1.35;overflow-wrap:anywhere}
              .message{width:100%;padding:1px 0;box-sizing:border-box}
              .formula{display:block;margin:0.12em 0;line-height:1.25;font-family:"Cambria Math",serif;font-size:1.04em;white-space:normal}
              strong{font-weight:700}
            </style></head>
            <body><div class="message">$content</div></body></html>
        """.trimIndent()
    }

    private fun formatMessage(message: String): String {
        val mathToken = Regex("""\$\$[\s\S]+?\$\$|\\\[[\s\S]+?\\\]|\\\([\s\S]+?\\\)|(?<!\\)\$(?!\$)[^$\n]+\$""")
        val output = StringBuilder()
        var cursor = 0
        mathToken.findAll(message).forEach { match ->
            output.append(formatPlainText(message.substring(cursor, match.range.first)))
            val expression = match.value.removePrefix("$$").removeSuffix("$$")
                .removePrefix("\\[").removeSuffix("\\]")
                .removePrefix("\\(").removeSuffix("\\)").removePrefix("$").removeSuffix("$")
            output.append("<span class=\"formula\">")
            output.append(escapeHtml(toReadableMath(expression)))
            output.append("</span>")
            cursor = match.range.last + 1
        }
        output.append(formatPlainText(message.substring(cursor)))
        return output.toString()
    }

    /** Converts common LaTeX emitted by Tata into readable Unicode without remote assets. */
    private fun toReadableMath(source: String): String {
        var value = source
        val commands = mapOf("\\pi" to "π", "\\times" to "×", "\\cdot" to "·",
            "\\div" to "÷", "\\pm" to "±", "\\neq" to "≠", "\\leq" to "≤",
            "\\geq" to "≥", "\\approx" to "≈", "\\infty" to "∞")
        commands.forEach { (latex, symbol) -> value = value.replace(latex, symbol) }
        value = Regex("""\\text\{([^{}]*)\}""").replace(value) { "${it.groupValues[1]}" }
        value = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""").replace(value) {
            "${it.groupValues[1]}⁄${it.groupValues[2]}"
        }
        value = Regex("""\\sqrt\{([^{}]+)\}""").replace(value) { "√(${it.groupValues[1]})" }
        val superscripts = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
            '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', '+' to '⁺',
            '-' to '⁻', 'n' to 'ⁿ', 'i' to 'ⁱ')
        value = Regex("""\^\{?([A-Za-z0-9+\-]+)\}?""").replace(value) { match ->
            match.groupValues[1].map { superscripts[it] ?: it }.joinToString("")
        }
        return value
            .replace("\\,", " ")
            .replace("\\ ", " ")
            // Remove stray LaTeX escape slashes that appear immediately before digits.
            // Example: \\10 / \\3 must render as 10 / 3, not \\10 / \\3.
            .replace(Regex("""\\(?=[0-9])"""), "")
            .trim()
    }

    private fun formatPlainText(value: String): String = escapeHtml(
        // Collapse empty lines so generated formula explanations stay compact.
        value.replace(Regex("""\n[ \t]*\n+"""), "\n")
    )
        .replace(Regex("""\*\*(.+?)\*\*"""), "<strong>$1</strong>")
        .replace("\n", "<br>")

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
