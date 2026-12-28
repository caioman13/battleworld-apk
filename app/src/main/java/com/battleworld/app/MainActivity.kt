package com.battleworld.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClientpackage com.battleworld.app

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.res.Configuration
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
    private lateinit var btnRotate: Button
    private var isTranslated = true
    private val siteUrl = "https://battleworld-earth.vercel.app/"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hideSystemBars()

        webView = findViewById(R.id.webView)
        btnTranslate = findViewById(R.id.btnTranslate)
        btnRotate = findViewById(R.id.btnRotate)

        updateRotateButtonLabel(resources.configuration.orientation)

        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.setInitialScale(0)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            textZoom = 100
            layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
            // Mantém o zoom da página travado para não brigar com o zoom do globo 3D
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectProportionFix()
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

        btnRotate.setOnClickListener {
            val isLandscape =
                resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hideSystemBars()
        updateRotateButtonLabel(newConfig.orientation)

        // Força o globo 3D e o layout a recalcularem a proporção sem recarregar o site
        webView.postDelayed({
            webView.evaluateJavascript("window.dispatchEvent(new Event('resize'));", null)
        }, 150)
        webView.postDelayed({
            webView.evaluateJavascript("window.dispatchEvent(new Event('resize'));", null)
        }, 450)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun updateRotateButtonLabel(orientation: Int) {
        btnRotate.text = if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            "Em pé"
        } else {
            "Deitar tela"
        }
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

    private fun injectProportionFix() {
        val js = """
            (function() {
                var styleId = '__bwProportionFix';
                if (!document.getElementById(styleId) && document.head) {
                    var s = document.createElement('style');
                    s.id = styleId;
                    s.textContent = 'html, body { -webkit-text-size-adjust: 100% !important; text-size-adjust: 100% !important; }';
                    document.head.appendChild(s);
                }
                window.dispatchEvent(new Event('resize'));
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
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
