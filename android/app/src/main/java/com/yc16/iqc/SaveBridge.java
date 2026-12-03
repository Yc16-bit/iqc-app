package com.yc16.iqc;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** JS 桥：保存原件到系统下载目录；openBase64 保存后调起系统阅读器 */
public class SaveBridge {
    private final Context ctx;

    SaveBridge(Context c) {
        ctx = c;
    }

    @JavascriptInterface
    public void saveBase64(String name, String b64) {
        try {
            save(name, Base64.decode(b64, Base64.DEFAULT));
            toast("已保存到系统下载目录：" + name);
        } catch (final Exception e) {
            toast("保存失败:" + e.getMessage());
        }
    }

    @JavascriptInterface
    public void openBase64(String name, String b64) {
        try {
            Uri u = save(name, Base64.decode(b64, Base64.DEFAULT));
            Intent it = new Intent(Intent.ACTION_VIEW);
            it.setDataAndType(u, mimeOf(name));
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                ctx.startActivity(it);
            } catch (ActivityNotFoundException e) {
                toast("已存到下载目录，无可用阅读器，请安装 WPS 后打开：" + name);
            }
        } catch (final Exception e) {
            toast("打开失败:" + e.getMessage());
        }
    }

    @JavascriptInterface
    public void vibrate() {
        // 按钮轻触震动，原生手感；无需运行时权限（VIBRATE 为普通权限）
        try {
            Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(12);
            }
        } catch (Exception ignored) {}
    }

    private Uri save(String name, byte[] data) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
            cv.put(MediaStore.Downloads.MIME_TYPE, mimeOf(name));
            cv.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri u = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            OutputStream os = ctx.getContentResolver().openOutputStream(u);
            os.write(data);
            os.close();
            cv.clear();
            cv.put(MediaStore.Downloads.IS_PENDING, 0);
            ctx.getContentResolver().update(u, cv, null, null);
            return u;
        } else {
            File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            File f = new File(dir, name);
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(data);
            fo.close();
            return Uri.fromFile(f);
        }
    }

    private String mimeOf(String name) {
        String n = name == null ? "" : name.toLowerCase();
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".xls")) return "application/vnd.ms-excel";
        if (n.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (n.endsWith(".doc")) return "application/msword";
        if (n.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (n.endsWith(".ppt")) return "application/vnd.ms-powerpoint";
        if (n.endsWith(".pptx")) return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        if (n.endsWith(".txt") || n.endsWith(".csv") || n.endsWith(".json")) return "text/plain";
        return "*/*";
    }

    private void toast(final String m) {
        ((Activity) ctx).runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(ctx, m, Toast.LENGTH_LONG).show();
            }
        });
    }
}