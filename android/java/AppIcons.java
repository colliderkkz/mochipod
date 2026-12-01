package org.mochipod.v3;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.ArrayList;

final class AppIcons {
    static final String[] keys={"cream","strawberry","mint","blueberry","lemon","sea","silver","midnight","peach"};
    static final String[] names={"奶油麻薯","草莓牛奶","薄荷苏打","蓝莓奶霜","柠檬布丁","海盐汽水","经典银","午夜蓝","蜜桃果冻"};
    private final Game game;
    private final SharedPreferences preferences;
    private final PackageManager pm;

    AppIcons(Game game) {
        this.game=game;
        preferences=game.getPreferences(0);
        pm=game.getPackageManager();
    }
    int selected() {
        String key=preferences.getString("appIcon",keys[0]);
        for(int i=0;i<keys.length;i++) if(keys[i].equals(key))return i;
        return 0;
    }
    private ComponentName alias(int i) {
        String suffix=i==0?"Game":"Icon_"+keys[i];
        return new ComponentName(game,game.getPackageName()+"."+suffix);
    }
    private boolean enabled(int i) {
        int state=pm.getComponentEnabledSetting(alias(i));
        return state==PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (state==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i==0);
    }

    // The preference doubles as a recovery record if a pre-33 launcher
    // interrupts the enable/disable pair. The destination is enabled first.
    void apply(int index) {
        if(selected()!=index && !preferences.edit().putString("appIcon",keys[index]).commit())
            throw new IllegalStateException("Icon preference write failed");
        ArrayList<Integer> changes=new ArrayList<>();
        if(!enabled(index)) changes.add(index);
        for(int i=0;i<keys.length;i++) if(i!=index && enabled(i))changes.add(i);
        if(changes.isEmpty()) return;
        if(Build.VERSION.SDK_INT>=33) {
            ArrayList<PackageManager.ComponentEnabledSetting> batch=new ArrayList<>();
            for(int i:changes) batch.add(new PackageManager.ComponentEnabledSetting(alias(i),
                    state(i==index),PackageManager.DONT_KILL_APP));
            pm.setComponentEnabledSettings(batch);
        } else {
            for(int i:changes) pm.setComponentEnabledSetting(alias(i),state(i==index),PackageManager.DONT_KILL_APP);
        }
    }
    private static int state(boolean enabled) {
        return enabled?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
    }
}
