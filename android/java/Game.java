package org.mochipod.v3;

import android.app.*;
import android.os.*;
import android.media.*;
import android.widget.*;
import java.util.ArrayDeque;
import java.util.HashMap;

public final class Game extends Activity {
    static { System.loadLibrary("mochipod"); }
    private native int runGame(String path, boolean direct);
    private native boolean checkpoint();
    final Handler main = new Handler(Looper.getMainLooper());
    final ArrayDeque<Integer> events = new ArrayDeque<>();
    private boolean paused=true, stopped, saved, ended;
    private Thread thread;
    private Shell shell;
    private final HashMap<String,AudioTrack> tones = new HashMap<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        shell=new Shell(this);
        setContentView(shell);
    }
    @Override public synchronized void onResume() {
        super.onResume();
        paused=false; saved=false; notifyAll();
        if (thread!=null) return;
        thread=new Thread(() -> {
            int result;
            synchronized(Game.class) {
                result=runGame(getFilesDir().getAbsolutePath(),initialTouch());
                for (AudioTrack track : tones.values()) track.release();
            }
            synchronized(Game.this) { ended=true; notifyAll(); }
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                if (result==1) new AlertDialog.Builder(this).setMessage("游戏无法继续，请检查存储空间及存档。")
                    .setPositiveButton("关闭",(d,w)->finish()).setOnCancelListener(d->finish()).show();
                else finish();
            });
        },"MochiPod");
        thread.start();
    }
    @Override public synchronized void onPause() {
        shell.cancelKeys();
        paused=true; notifyAll();
        long deadline=SystemClock.uptimeMillis()+1200;
        while (!saved && !ended && SystemClock.uptimeMillis()<deadline) {
            try { wait(Math.max(1,deadline-SystemClock.uptimeMillis())); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        super.onPause();
    }
    @Override public synchronized void onDestroy() {
        stopped=true; notifyAll(); super.onDestroy();
    }
    synchronized void send(int event) {
        if (!paused && !stopped) {events.add(event); notifyAll();}
    }
    @Override public void onBackPressed() {shell.lcd.cancel();send(8);send(8|128);}

    // All native callbacks execute serially on the game thread.
    synchronized int poll(int timeout) {
        try {
            if (events.isEmpty() && !paused && !stopped) wait(Math.max(1,timeout));
            if (paused && !stopped && !saved && !events.isEmpty()) return events.remove();
            while (paused && !stopped) {
                if (!saved) {
                    if (!checkpoint()) message("存档写入失败");
                    events.clear();
                    events.add(127); // Release the wheel decoder's pending chord.
                    saved=true; notifyAll();
                }
                wait();
            }
        } catch (InterruptedException e) {stopped=true;}
        if (stopped) return 512;
        return events.isEmpty()?0:events.remove();
    }
    long wallSeconds() {return System.currentTimeMillis()/1000L;}
    void message(String msg) {runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
    private boolean initialTouch() {
        if (!getPreferences(0).contains("directTouch")) {
            try {
                android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
                saveTouch(info.firstInstallTime==info.lastUpdateTime);
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return getPreferences(0).getBoolean("directTouch",true);
    }
    void saveTouch(boolean direct) {getPreferences(0).edit().putBoolean("directTouch",direct).apply();}
    void frame(byte[] bits,int[] regions,int base) {runOnUiThread(()->shell.lcd.frame(bits,regions,base));}
    void note(int hz,int ms,int amplitude) {
        String key=hz+"/"+ms;
        AudioTrack track=tones.get(key);
        if (track==null) {
            short[] wave=new short[ms*22050/1000];
            for(int i=0;i<wave.length;i++) wave[i]=(short)(8000*Math.sin(2*Math.PI*hz*i/22050));
            track=new AudioTrack(AudioManager.STREAM_MUSIC,22050,AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,wave.length*2,AudioTrack.MODE_STATIC);
            if (track.getState()==AudioTrack.STATE_UNINITIALIZED) {track.release();return;}
            track.write(wave,0,wave.length);tones.put(key,track);
        }
        track.stop();track.reloadStaticData();track.setVolume(Math.min(1,amplitude/1600f));track.play();
    }
}
