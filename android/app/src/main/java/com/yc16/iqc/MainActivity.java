package com.yc16.iqc;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * 混合壳：有 Chrome 走 TWA 全屏；无 Chrome（国行 ColorOS 等）回退内置 WebView，避免闪退。
 */
public class MainActivity extends Activity {
    private static final String URL = "https://yc16-bit.github.io/iqc-app/";
    private WebView wv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // 浅色状态栏 + 深色图标，与 ColorOS 皮肤一体
        if (Build.VERSION.SDK_INT >= 23) {
            getWindow().setStatusBarColor(Color.parseColor("#f5f8fd"));
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } else {
            getWindow().setStatusBarColor(Color.parseColor("#0e2a47"));
        }
        if (hasChrome()) {
            try {
                startActivity(new Intent(this, com.google.androidbrowserhelper.trusted.LauncherActivity.class));
                finish();
                return;
            } catch (Throwable t) {
                // fall through to WebView
            }
        }
        wv = new WebView(this);
        setContentView(wv);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        // 原生手感：禁双指缩放/回弹/长按选择
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        wv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        wv.setLongClickable(false);
        wv.setOnLongClickListener(v -> true);
        wv.setHapticFeedbackEnabled(true);
        wv.addJavascriptInterface(new SaveBridge(this), "AndroidSave");
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String u) {
                v.evaluateJavascript(INJECT, null);
            }
        });
        wv.setWebChromeClient(new WebChromeClient());
        wv.loadUrl(URL);
    }

    private boolean hasChrome() {
        String[] pkgs = {"com.android.chrome", "com.chrome.beta", "com.chrome.dev"};
        for (String p : pkgs) {
            try {
                getPackageManager().getPackageInfo(p, 0);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    @Override
    public void onBackPressed() {
        if (wv != null && wv.canGoBack()) {
            wv.goBack();
        } else {
            super.onBackPressed();
        }
    }

    /** blob 下载/新标签打开 在 WebView 内不可用，桥接到原生保存 */
    private static final String INJECT =
        "(function(){" +
        "if(window.__iqcBridge)return;window.__iqcBridge=true;" +
        "function saveBlobUrl(u,name){" +
        "fetch(u).then(function(r){return r.blob();}).then(function(b){" +
        "var fr=new FileReader();fr.onload=function(){AndroidSave.saveBase64(name||'IQC文档.pdf',fr.result.split(',')[1]);};" +
        "fr.readAsDataURL(b);}).catch(function(e){alert('保存失败:'+e);});}" +
        "document.addEventListener('click',function(e){" +
        "var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;" +
        "if(a&&a.href&&a.href.indexOf('blob:')===0){e.preventDefault();e.stopPropagation();saveBlobUrl(a.href,a.download);}" +
        "},true);" +
        "var wo=window.open;" +
        "window.open=function(u){" +
        "if(typeof u==='string'&&u.indexOf('blob:')===0){" +
        "var h=document.querySelector('#modal h3');saveBlobUrl(u,h?h.textContent:'IQC文档.pdf');return null;}" +
        "return wo?wo.apply(window,arguments):null;};" +
        "window.dl=async function(path,fname){" +
        "try{if(window.modal)modal('正在加载 '+fname+' …');" +
        "var b=await rawBlob(path);var fr=new FileReader();" +
        "fr.onload=function(){if(window.closeModal)closeModal();AndroidSave.openBase64(fname,fr.result.split(',')[1]);};" +
        "fr.readAsDataURL(b);}catch(e){if(window.closeModal)closeModal();alert('打开失败:'+e.message);}};" +
        "})();";
}