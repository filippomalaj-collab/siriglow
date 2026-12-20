package com.filo.siriglow;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.IBinder;
import android.view.View;
import android.view.WindowManager;

public class GlowService extends Service {
    private WindowManager wm;
    private View glow;

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel("glow", "Glow", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "glow")
                .setContentTitle("Siri Glow attivo")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(1, n);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        glow = new GlowView(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                -1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        p.setFitInsetsTypes(0);
        wm.addView(glow, p);
    }

    @Override
    public void onDestroy() {
        if (glow != null) wm.removeView(glow);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }

    static class GlowView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float angle = 0;
        private float level = 0;
        private volatile boolean running = false;
        private Thread micThread;

        GlowView(android.content.Context c) {
            super(c);
            paint.setStyle(Paint.Style.STROKE);
            paint.setMaskFilter(new BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL));
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (getContext().checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) return;
            running = true;
            micThread = new Thread(() -> {
                int size = AudioRecord.getMinBufferSize(16000,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                AudioRecord rec = new AudioRecord(MediaRecorder.AudioSource.MIC, 16000,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size);
                if (rec.getState() != AudioRecord.STATE_INITIALIZED) return;
                short[] buf = new short[size];
                rec.startRecording();
                while (running) {
                    int n = rec.read(buf, 0, buf.length);
                    if (n <= 0) continue;
                    double sum = 0;
                    for (int i = 0; i < n; i++) sum += buf[i] * buf[i];
                    double rms = Math.sqrt(sum / n);
                    level = (float) Math.min(1.0, rms / 6000.0);
                }
                rec.stop();
                rec.release();
            });
            micThread.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            running = false;
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            SweepGradient g = new SweepGradient(w / 2f, h / 2f,
                    new int[]{Color.WHITE, Color.GRAY, Color.BLACK, Color.GRAY,
                            Color.WHITE, Color.GRAY, Color.WHITE}, null);
            Matrix m = new Matrix();
            m.setRotate(angle, w / 2f, h / 2f);
            g.setLocalMatrix(m);
            paint.setShader(g);
            paint.setStrokeWidth(20f + level * 70f);
            c.drawRoundRect(12, 12, w - 12, h - 12, 60, 60, paint);
            angle = (angle + 3) % 360;
            postInvalidateOnAnimation();
        }
    }
}
