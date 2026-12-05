package com.indie.morrobaykayak;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final String TARGET_URL = "https://gomce62.github.io/indies-morro-bay-kayak-forecast/";

    private WebView webView;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#020617"));
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

        initTextToSpeech();
        webView.addJavascriptInterface(new AndroidTtsBridge(), "AndroidTTS");

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectTvEnhancements(view);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame()) {
                    showOfflineFallback(view);
                }
            }
        });

        setContentView(webView);
        webView.loadUrl(TARGET_URL);
    }

    private void initTextToSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int res = tts.setLanguage(Locale.US);
                ttsReady = (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        dispatchTtsEvent("start", utteranceId, 0);
                    }

                    @Override
                    public void onRangeStart(String utteranceId, int start, int end, int frame) {
                        dispatchTtsEvent("boundary", utteranceId, start);
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        dispatchTtsEvent("end", utteranceId, 0);
                    }

                    @Override
                    public void onError(String utteranceId) {
                        dispatchTtsEvent("error", utteranceId, 0);
                    }
                });
            }
        });
    }

    private void dispatchTtsEvent(String type, String utteranceId, int charIndex) {
        final String js = String.format(
                Locale.US,
                "window.__androidTtsCallback && window.__androidTtsCallback(%s, %s, %d);",
                quoteJs(type),
                quoteJs(utteranceId),
                charIndex
        );
        mainHandler.post(() -> {
            if (webView != null) {
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private static String quoteJs(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private class AndroidTtsBridge {
        @JavascriptInterface
        public boolean isReady() {
            return ttsReady;
        }

        @JavascriptInterface
        public void speak(String text, float rate, float pitch, String utteranceId) {
            if (tts == null || !ttsReady || text == null) {
                dispatchTtsEvent("error", utteranceId, 0);
                return;
            }
            mainHandler.post(() -> {
                tts.setSpeechRate(Math.max(0.5f, Math.min(2.0f, rate)));
                tts.setPitch(Math.max(0.5f, Math.min(2.0f, pitch)));
                Bundle params = new Bundle();
                params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId);
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId);
            });
        }

        @JavascriptInterface
        public void stop() {
            if (tts != null) {
                mainHandler.post(() -> tts.stop());
            }
        }
    }

    private void injectTvEnhancements(WebView view) {
        String js = "(function(){"
                + "if(window.__indieTvInjected)return;window.__indieTvInjected=true;"
                + "document.addEventListener('focusin',function(e){"
                + "  if(e.target&&typeof e.target.scrollIntoView==='function'){"
                + "    try{e.target.scrollIntoView({behavior:'smooth',block:'nearest',inline:'nearest'});}catch(_){}"
                + "  }"
                + "},true);"
                + "if(!('speechSynthesis' in window)&&window.AndroidTTS){"
                + "  var activeUtterance=null;"
                + "  var listeners={voiceschanged:[]};"
                + "  window.SpeechSynthesisUtterance=function(text){"
                + "    this.text=text||'';this.rate=1;this.pitch=1;this.voice=null;"
                + "    this.onstart=null;this.onboundary=null;this.onend=null;this.onerror=null;"
                + "  };"
                + "  window.__androidTtsCallback=function(type,id,charIndex){"
                + "    if(!activeUtterance||activeUtterance.__id!==id)return;"
                + "    if(type==='start'&&activeUtterance.onstart)activeUtterance.onstart({});"
                + "    else if(type==='boundary'&&activeUtterance.onboundary)activeUtterance.onboundary({name:'word',charIndex:charIndex});"
                + "    else if(type==='end'){var u=activeUtterance;activeUtterance=null;if(u.onend)u.onend({});}"
                + "    else if(type==='error'){var u2=activeUtterance;activeUtterance=null;if(u2.onerror)u2.onerror({});}"
                + "  };"
                + "  window.speechSynthesis={"
                + "    getVoices:function(){return [{name:'Android TV Voice',lang:'en-US',default:true,localService:true,voiceURI:'android-tts'}];},"
                + "    addEventListener:function(ev,fn){if(listeners[ev])listeners[ev].push(fn);},"
                + "    removeEventListener:function(ev,fn){if(listeners[ev])listeners[ev]=listeners[ev].filter(function(f){return f!==fn;});},"
                + "    cancel:function(){activeUtterance=null;window.AndroidTTS.stop();},"
                + "    speak:function(u){"
                + "      if(!u)return;"
                + "      u.__id='utt_'+Date.now()+'_'+Math.random().toString(36).slice(2,7);"
                + "      activeUtterance=u;"
                + "      window.AndroidTTS.speak(String(u.text||''),Number(u.rate||1),Number(u.pitch||1),u.__id);"
                + "    }"
                + "  };"
                + "}"
                + "var __lastScrolledSpan=null;"
                + "function __attachCaptionAutoScroll(){"
                + "  var p=document.querySelector('indie-presenter');"
                + "  if(!p||!p.shadowRoot)return false;"
                + "  var box=p.shadowRoot.querySelector('.indie-captions');"
                + "  if(!box||box.__tvScrollAttached)return !!box;"
                + "  box.__tvScrollAttached=true;"
                + "  box.style.setProperty('scroll-behavior','auto','important');"
                + "  box.style.setProperty('max-height','46px','important');"
                + "  box.style.setProperty('height','46px','important');"
                + "  box.style.setProperty('margin','0','important');"
                + "  box.style.setProperty('flex','1','important');"
                + "  box.style.setProperty('min-width','0','important');"
                + "  box.style.setProperty('padding','6px 12px','important');"
                + "  box.style.setProperty('font-size','13px','important');"
                + "  box.style.setProperty('line-height','1.35','important');"
                + "  if(!p.shadowRoot.getElementById('indie-tv-cap-style')){"
                + "    var st=document.createElement('style');"
                + "    st.id='indie-tv-cap-style';"
                + "    st.textContent='.indie-tv-cap-btn{width:34px;height:21px;border-radius:6px;border:1px solid #334155;background:#0f172a;color:#2dd4bf;font-size:10px;line-height:1;display:flex;align-items:center;justify-content:center;cursor:pointer;padding:0;}.indie-tv-cap-btn:focus,.indie-tv-cap-btn:focus-visible{outline:none;background:#134e4a;color:#ffffff;box-shadow:0 0 0 3px rgba(45,212,191,0.92),0 0 14px rgba(45,212,191,0.4);}';"
                + "    p.shadowRoot.appendChild(st);"
                + "  }"
                + "  if(box.parentNode&&!box.parentNode.classList.contains('indie-tv-cap-row')){"
                + "    var row=document.createElement('div');"
                + "    row.className='indie-tv-cap-row';"
                + "    row.style.cssText='display:flex;align-items:stretch;gap:6px;margin:8px 14px 0 14px;';"
                + "    box.parentNode.insertBefore(row,box);"
                + "    row.appendChild(box);"
                + "    var btns=document.createElement('div');"
                + "    btns.style.cssText='display:flex;flex-direction:column;gap:4px;flex-shrink:0;';"
                + "    var upBtn=document.createElement('button');"
                + "    upBtn.type='button';upBtn.className='indie-tv-cap-btn';upBtn.id='indie-tv-scroll-up';upBtn.setAttribute('aria-label','Scroll script up');upBtn.innerHTML='&#9650;';"
                + "    upBtn.onclick=function(){box.scrollTop=Math.max(0,box.scrollTop-32);};"
                + "    var dnBtn=document.createElement('button');"
                + "    dnBtn.type='button';dnBtn.className='indie-tv-cap-btn';dnBtn.id='indie-tv-scroll-down';dnBtn.setAttribute('aria-label','Scroll script down');dnBtn.innerHTML='&#9660;';"
                + "    dnBtn.onclick=function(){box.scrollTop=Math.min(Math.max(0,box.scrollHeight-box.clientHeight),box.scrollTop+32);};"
                + "    btns.appendChild(upBtn);btns.appendChild(dnBtn);row.appendChild(btns);"
                + "  }"
                + "  var stage=p.shadowRoot.querySelector('.indie-stage');"
                + "  if(stage){"
                + "    stage.style.setProperty('aspect-ratio','auto','important');"
                + "    stage.style.setProperty('min-height','180px','important');"
                + "    stage.style.setProperty('max-height','520px','important');"
                + "    stage.style.setProperty('height','calc(100vh - 185px)','important');"
                + "  }"
                + "  var modal=document.getElementById('indie-modal');"
                + "  if(modal){modal.style.setProperty('padding','6px','important');}"
                + "  var aside=document.querySelector('#indie-modal aside');"
                + "  if(aside){aside.style.setProperty('max-height','calc(100vh - 12px)','important');}"
                + "  var playBtn=document.getElementById('indie-play-btn');"
                + "  if(playBtn&&playBtn.parentElement){playBtn.parentElement.style.setProperty('padding','8px 14px','important');}"
                + "  var eqBar=document.querySelector('#indie-eq');if(eqBar&&eqBar.parentElement){eqBar.parentElement.style.top='calc(100vh - 218px)';}"
                + "  var obs=new MutationObserver(function(){"
                + "    var active=box.querySelector('.indie-word.active');"
                + "    if(!active||active===__lastScrolledSpan)return;"
                + "    __lastScrolledSpan=active;"
                + "    var bRect=box.getBoundingClientRect();"
                + "    var sRect=active.getBoundingClientRect();"
                + "    if(bRect.height<=0)return;"
                + "    var relTop=sRect.top-bRect.top+box.scrollTop;"
                + "    var target=relTop-(box.clientHeight/2)+(sRect.height/2);"
                + "    box.scrollTop=Math.max(0,target);"
                + "  });"
                + "  obs.observe(box,{subtree:true,attributes:true,attributeFilter:['class'],childList:true});"
                + "  return true;"
                + "}"
                + "if(!__attachCaptionAutoScroll()){"
                + "  var __capTimer=setInterval(function(){if(__attachCaptionAutoScroll())clearInterval(__capTimer);},400);"
                + "}"
                + "document.addEventListener('keydown',function(e){"
                + "  var el=document.activeElement;"
                + "  if(!el||el.tagName!=='INPUT'||el.type!=='range')return;"
                + "  if(e.key!=='ArrowUp'&&e.key!=='ArrowDown')return;"
                + "  e.preventDefault();e.stopPropagation();"
                + "  var dir=e.key==='ArrowUp'?-1:1;"
                + "  var all=Array.prototype.slice.call(document.querySelectorAll('button,a[href],select,input,textarea,[tabindex]:not([tabindex=\"-1\"])'));"
                + "  var vis=all.filter(function(n){return !n.disabled&&n.offsetParent!==null&&n.getBoundingClientRect().height>0;});"
                + "  var r=el.getBoundingClientRect();"
                + "  var cx=r.left+r.width/2,cy=r.top+r.height/2;"
                + "  var best=null,bestScore=1e9;"
                + "  for(var i=0;i<vis.length;i++){"
                + "    var n=vis[i];if(n===el)continue;"
                + "    var nr=n.getBoundingClientRect();"
                + "    var nx=nr.left+nr.width/2,ny=nr.top+nr.height/2;"
                + "    var dy=(ny-cy)*dir;"
                + "    if(dy<=6)continue;"
                + "    var score=dy+Math.abs(nx-cx)*1.8;"
                + "    if(score<bestScore){bestScore=score;best=n;}"
                + "  }"
                + "  if(!best){"
                + "    var idx=vis.indexOf(el);"
                + "    if(idx!==-1){best=vis[(idx+dir+vis.length)%vis.length];}"
                + "  }"
                + "  if(best){best.focus();}"
                + "},true);"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    private void showOfflineFallback(WebView view) {
        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<style>"
                + "body{margin:0;background:#020617;color:#f8fafc;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;text-align:center;}"
                + ".card{background:#0f172a;border:1px solid #334155;border-radius:16px;padding:36px 48px;max-width:520px;}"
                + "h1{color:#2dd4bf;margin:0 0 12px;font-size:24px;}"
                + "p{color:#94a3b8;margin:0 0 24px;font-size:16px;line-height:1.5;}"
                + "button{background:#14b8a6;color:#020617;border:none;border-radius:10px;padding:12px 28px;font-size:16px;font-weight:700;cursor:pointer;}"
                + "button:focus{outline:none;box-shadow:0 0 0 4px rgba(45,212,191,0.85);}"
                + "</style></head><body>"
                + "<div class='card'>"
                + "<h1>Indie's Morro Bay Kayak Forecast</h1>"
                + "<p>Unable to reach the live forecast right now. Please check your TV's internet connection and try again.</p>"
                + "<button autofocus onclick=\"location.href='" + TARGET_URL + "'\">Retry Connection</button>"
                + "</div></body></html>";
        view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_BACK) {
                webView.evaluateJavascript(
                        "(function(){"
                                + "var m=document.getElementById('indie-modal');"
                                + "if(m&&!m.classList.contains('hidden')){window.closeIndieBriefing&&window.closeIndieBriefing();return 'closed';}"
                                + "var s=document.getElementById('sim-panel');"
                                + "if(s&&!s.classList.contains('hidden')){window.toggleSimulatorPanel&&window.toggleSimulatorPanel(false);return 'closed';}"
                                + "return 'none';"
                                + "})();",
                        result -> {
                            if ("\"closed\"".equals(result)) {
                                return;
                            }
                            if (webView.canGoBack()) {
                                webView.goBack();
                            } else {
                                finish();
                            }
                        }
                );
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY) {
                webView.evaluateJavascript(
                        "window.openIndieBriefing && window.openIndieBriefing(true);",
                        null
                );
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_STOP) {
                webView.evaluateJavascript(
                        "window.stopIndieForecast && window.stopIndieForecast();",
                        null
                );
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            );
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
