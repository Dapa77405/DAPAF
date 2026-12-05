package com.horizon.workdeck.window

import android.annotation.SuppressLint
import android.content.Context
import android.util.Patterns
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import com.horizon.workdeck.R
import java.net.URLEncoder

class BrowserFloatingWindow(
    context: Context,
    windowManager: WindowManager,
    onWindowClosed: (String) -> Unit
) : BaseFloatingWindow(
    context = context,
    windowManager = windowManager,
    title = "Web Deck",
    bubbleIconRes = R.drawable.ic_browser,
    startAsBubble = false,
    onWindowClosed = onWindowClosed
) {
    private var stealthWebView: StealthWebView? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateContentView(container: FrameLayout): View {
        val view = LayoutInflater.from(context).inflate(R.layout.view_window_browser, container, false)

        val etUrl = view.findViewById<EditText>(R.id.etBrowserUrl)
        val btnBack = view.findViewById<ImageButton>(R.id.btnBrowserBack)
        val btnForward = view.findViewById<ImageButton>(R.id.btnBrowserForward)
        val btnRefresh = view.findViewById<ImageButton>(R.id.btnBrowserRefresh)
        val btnDesktop = view.findViewById<ImageButton>(R.id.btnBrowserDesktop)
        val progressBar = view.findViewById<ProgressBar>(R.id.browserProgressBar)
        val webContainer = view.findViewById<FrameLayout>(R.id.webViewHolder)

        val webView = StealthWebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            onPageProgressChanged = { progress ->
                progressBar.visibility = if (progress in 1..99) View.VISIBLE else View.GONE
                progressBar.progress = progress
            }
            onUrlUpdated = { url ->
                if (!etUrl.hasFocus()) {
                    etUrl.setText(url)
                }
            }
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    setFocusable(true)
                }
                false
            }
        }

        stealthWebView = webView
        webContainer.addView(webView)

        etUrl.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                setFocusable(true)
            }
            false
        }

        etUrl.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                navigateTo(etUrl.text.toString())
                setFocusable(false)
                true
            } else {
                false
            }
        }

        btnBack.setOnClickListener {
            if (webView.canGoBack()) webView.goBack()
        }

        btnForward.setOnClickListener {
            if (webView.canGoForward()) webView.goForward()
        }

        btnRefresh.setOnClickListener {
            webView.reload()
        }

        btnDesktop.setOnClickListener {
            val desktopActive = webView.toggleDesktopMode()
            val tintColor = if (desktopActive) {
                ContextCompat.getColor(context, R.color.accent_primary)
            } else {
                ContextCompat.getColor(context, R.color.icon_tint)
            }
            btnDesktop.setColorFilter(tintColor)
        }

        webView.loadUrl("https://www.google.com")
        return view
    }

    private fun navigateTo(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return

        val finalUrl = when {
            input.startsWith("http://") || input.startsWith("https://") -> input
            Patterns.WEB_URL.matcher(input).matches() -> "https://$input"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(input, "UTF-8")}"
        }
        stealthWebView?.loadUrl(finalUrl)
    }

    override fun onWindowDestroyed() {
        stealthWebView?.destroySafely()
        stealthWebView = null
    }
}
