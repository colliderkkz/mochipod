package org.mochipod.v3;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Keep launcher aliases out of the game task. Some launchers finish an
 * activity whose alias is disabled even when DONT_KILL_APP is requested. */
public final class LauncherEntry extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        startActivity(new Intent(this,PetActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }
}
