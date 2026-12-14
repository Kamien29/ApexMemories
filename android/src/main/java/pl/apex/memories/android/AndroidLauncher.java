package pl.apex.memories.android;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import pl.apex.memories.ApexGame;

/** Punkt wejścia na Androidzie. Cała gra żyje w module core (klasa ApexGame). */
public class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;   // ukrywa paski systemowe
        config.useAccelerometer = false;
        config.useCompass = false;
        config.useWakelock = true;        // ekran nie gaśnie podczas gry
        initialize(new ApexGame(), config);
    }
}
