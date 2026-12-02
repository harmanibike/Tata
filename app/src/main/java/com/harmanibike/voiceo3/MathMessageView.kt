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
            <link rel="stylesheet" href="katex/dist/katex.min.css">
            <style>
              html,body{margin:0;padding:0;background:transparent;color:$color;font-family:Roboto,"Arial",sans-serif;font-size:15px;line-height:1.55;overflow-wrap:anywhere}
              .message{width:100%;padding:2px 0;box-sizing:border-box}
              .katex{font-size:1.08em}
              .katex-display{max-width:100%;overflow-x:auto;overflow-y:hidden;padding:5px 0;margin:0.55em 0}
              .katex-display>.katex{white-space:nowrap}
              strong{font-weight:700}
            </style></head>
            <body><div class="message">$content</div>
            <script src="katex/dist/katex.min.js"></script>
            <script src="katex/dist/contrib/auto-render.min.js"></script>
            <script>
              renderMathInElement(document.body,{
                delimiters:[
                  {left:"$$",right:"$$",display:true},
                  {left:"\\[",right:"\\]",display:true},
                  {left:"\\(",right:"\\)",display:false},
                  {left:"$",right:"$",display:false}
                ],
                throwOnError:false,
                strict:"ignore",
                trust:false
              });
            </script></body></html>
        """.trimIndent()
    }

    private fun formatMessage(message: String): String {
        val mathToken = Regex("""\$\$[\s\S]+?\$\$|\\\[[\s\S]+?\\\]|\\\([\s\S]+?\\\)|(?<!\\)\$(?!\$)[^$\n]+\$""")
        val output = StringBuilder()
        var cursor = 0
        mathToken.findAll(message).forEach { match ->
            output.append(formatPlainText(message.substring(cursor, match.range.first)))
            output.append(escapeHtml(match.value))
            cursor = match.range.last + 1
        }
        output.append(formatPlainText(message.substring(cursor)))
        return output.toString()
    }

    private fun formatPlainText(value: String): String = escapeHtml(value)
        .replace(Regex("""\*\*(.+?)\*\*"""), "<strong>$1</strong>")
        .replace("\n", "<br>")

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
