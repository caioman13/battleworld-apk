package com.battleworld.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var btnTranslate: Button
    private var isTranslated = true
    private val siteUrl = "https://battleworld-earth.vercel.app/"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        webView = findViewById(R.id.webView)
        btnTranslate = findViewById(R.id.btnTranslate)

        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (isTranslated) {
                    injectGoogleTranslate()
                }
            }
        }
        webView.webChromeClient = WebChromeClient()

        setTranslateCookie(isTranslated)
        webView.loadUrl(siteUrl)

        btnTranslate.setOnClickListener {
            isTranslated = !isTranslated
            if (isTranslated) {
                btnTranslate.text = "Ver em EN"
                setTranslateCookie(true)
                injectGoogleTranslate()
            } else {
                btnTranslate.text = "Traduzir PT"
                setTranslateCookie(false)
                webView.reload()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun setTranslateCookie(enabled: Boolean) {
        val cookieManager = CookieManager.getInstance()
        if (enabled) {
            cookieManager.setCookie(siteUrl, "googtrans=/en/pt; path=/")
        } else {
            cookieManager.setCookie(siteUrl, "googtrans=; Max-Age=0; path=/")
            cookieManager.setCookie(siteUrl, "googtrans=/en/en; path=/")
        }
        cookieManager.flush()
    }

    private fun injectGoogleTranslate() {
        val js = """
            (function() {
                if (!document.body || window.__bwTranslateLoaded) return;
                window.__bwTranslateLoaded = true;

                document.cookie = 'googtrans=/en/pt; path=/';

                var style = document.createElement('style');
                style.textContent =
                    '.goog-te-banner-frame, .VIpgJd-ZVi9od-ORHb-OEVmcd, .skiptranslate iframe { display: none !important; }' +
                    'body { top: 0px !important; }' +
                    '#goog-gt-tt, .goog-te-balloon-frame { display: none !important; }';
                document.head.appendChild(style);

                var div = document.createElement('div');
                div.id = 'google_translate_element';
                div.style.cssText = 'position:fixed;bottom:0;left:0;width:1px;height:1px;overflow:hidden;opacity:0;pointer-events:none;';
                document.body.appendChild(div);

                window.googleTranslateElementInit = function() {
                    new google.translate.TranslateElement({
                        pageLanguage: 'en',
                        includedLanguages: 'pt',
                        autoDisplay: false
                    }, 'google_translate_element');
                };

                var script = document.createElement('script');
                script.src = 'https://translate.google.com/translate_a/element.js?cb=googleTranslateElementInit';
                script.async = true;
                document.head.appendChild(script);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }
}
