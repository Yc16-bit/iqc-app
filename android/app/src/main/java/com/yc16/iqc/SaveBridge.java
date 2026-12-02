package com.yc16.iqc;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** JS 桥：把 blob 原件写入系统下载目录（API29+ MediaStore，旧版应用外部目录） */
public class SaveBridge {
    private final Context ctx;

    SaveBridge(Context c) {
        ctx = c;
    }

    @JavascriptInterface
    public void saveBase64(String name, String b64) {
        try {
            byte[] data = Base64.decode(b64, Base64.DEFAULT);
            String msg;
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream");
                cv.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri u = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                OutputStream os = ctx.getContentResolver().openOutputStream(u);
                os.write(data);
                os.close();
                cv.clear();
                cv.put(MediaStore.Downloads.IS_PENDING, 0);
                ctx.getContentResolver().update(u, cv, null, null);
                msg = "已保存到系统下载目录：" + name;
            } else {
                File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                File f = new File(dir, name);
                FileOutputStream fo = new FileOutputStream(f);
                fo.write(data);
                fo.close();
                msg = "已保存：" + f.getAbsolutePath();
            }
            toast(msg);
        } catch (final Exception e) {
            toast("保存失败:" + e.getMessage());
        }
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