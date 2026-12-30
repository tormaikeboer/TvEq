package com.example.tveq;
import android.app.*;
import android.content.*;
import android.media.audiofx.DynamicsProcessing;
import android.os.IBinder;
import android.widget.Toast;

public class EqService extends Service {
    static final float[] FREQ = {20,25,31.5f,40,50,63,80,100,125,160,200,250,315,400,500,630,800,
        1000,1250,1600,2000,2500,3150,4000,5000,6300,8000,10000,12500,16000,20000};
    private DynamicsProcessing dp;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("eq", "Equalizer", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "eq")
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("TV Equalizer running").build());
        try {
            DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
                true, FREQ.length, false, 0, false, 0, true).build();
            dp = new DynamicsProcessing(1000, 0, cfg); // session 0 = whole TV output
        } catch (RuntimeException e) {
            Toast.makeText(this, "This TV does not allow a system-wide equalizer", Toast.LENGTH_LONG).show();
        }
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        apply();
        return START_STICKY;
    }

    private void apply() {
        if (dp == null) return;
        SharedPreferences p = getSharedPreferences("eq", MODE_PRIVATE);
        try {
            float max = 0;
            for (int b = 0; b < FREQ.length; b++) {
                float gain = p.getInt("b" + b, 0);
                max = Math.max(max, gain);
                float upperEdge = FREQ[b] * 1.122f;
                dp.setPreEqBandAllChannelsTo(b, new DynamicsProcessing.EqBand(true, upperEdge, gain));
            }
            dp.setInputGainAllChannelsTo(-max); // headroom against distortion
            dp.setEnabled(p.getBoolean("on", true));
        } catch (RuntimeException e) {
            Toast.makeText(this, "Could not apply equalizer", Toast.LENGTH_LONG).show();
        }
    }

    @Override public void onDestroy() {
        if (dp != null) dp.release();
        super.onDestroy();
    }
}
