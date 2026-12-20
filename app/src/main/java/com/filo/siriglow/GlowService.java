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
        private static final int N = 80;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] a = new float[2];
        private final float[] b = new float[2];
        private float angle = 0;
        private float phase = 0;
        private float shown = 0;
        private volatile float level = 0;
        private volatile boolean running = false;

        GlowView(android.content.Context c) {
            super(c);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setMaskFilter(new BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL));
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (getContext().checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) return;
            running = true;
            new Thread(() -> {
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
            }).start();
        }

        @Override
        protected void onDetachedFromWindow() {
            running = false;
            super.onDetachedFromWindow();
        }

        private void pointAt(float t, int w, int h, float[] out) {
            float m = 12;
            float W = w - 2 * m, H = h - 2 * m;
            float d = t * 2 * (W + H);
            if (d < W) { out[0] = m + d; out[1] = m; }
            else if (d < W + H) { out[0] = m + W; out[1] = m + d - W; }
            else if (d < 2 * W + H) { out[0] = m + W - (d - W - H); out[1] = m + H; }
            else { out[0] = m; out[1] = m + H - (d - 2 * W - H); }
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
            shown = shown * 0.7f + level * 0.3f;
            for (int i = 0; i < N; i++) {
                pointAt(i / (float) N, w, h, a);
                pointAt((i + 1) / (float) N, w, h, b);
                float wave = 0.5f + 0.5f * (float) Math.sin(phase + i * 0.5f);
                paint.setStrokeWidth(8f + 6f * wave + shown * 70f * wave);
                c.drawLine(a[0], a[1], b[0], b[1], paint);
            }
            angle = (angle + 3) % 360;
            phase += 0.25f;
            postInvalidateOnAnimation();
        }
    }
}
