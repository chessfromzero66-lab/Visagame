package com.my.sicachess;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

/** Every Sica screen uses the dark or light theme chosen in the menu. Dark is the default. */
public class ThemedActivity extends Activity {
    static boolean light(Context context) {
        return context.getSharedPreferences("theme", MODE_PRIVATE).getBoolean("light", false);
    }

    @Override
    protected void attachBaseContext(Context base) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (light(base) ? Configuration.UI_MODE_NIGHT_NO : Configuration.UI_MODE_NIGHT_YES);
        super.attachBaseContext(base.createConfigurationContext(config));
    }
}
