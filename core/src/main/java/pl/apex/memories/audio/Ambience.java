package pl.apex.memories.audio;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.Disposable;

/**
 * Ciągłe tło dźwiękowe syntezowane w kodzie, w osobnym wątku i na osobnym urządzeniu audio:
 * silnik samochodu (zależny od obrotów), miasto i wiatr, deszcz, kroki i trzask drzwi.
 */
public class Ambience implements Disposable {
    private static final int BUFFER = 1024;

    /** −1 = silnik wyłączony; 0..1 = obciążenie (gaz). */
    public volatile float engine = -1f;
    /** Obroty 0..1. */
    public volatile float rpm;
    /** Poziom hałasu miasta i wiatru (0..1). */
    public volatile float outdoor;
    /** Intensywność deszczu (0..1). */
    public volatile float rain;
    public volatile float master = 1f;

    private volatile int steps;
    private volatile int doors;
    private final AudioDevice device;
    private final Thread thread;
    private volatile boolean running = true;

    public Ambience() {
        device = Gdx.audio.newAudioDevice(Synth.RATE, true);
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                loop();
            }
        }, "apex-ambience");
        thread.setDaemon(true);
        thread.start();
    }

    public void step() {
        steps++;
    }

    public void door() {
        doors++;
    }

    private void loop() {
        short[] buf = new short[BUFFER];
        Random r = new Random(5);
        float phase = 0f;
        float level = 0f;
        float lpWind = 0f;
        float lpRain = 0f;
        float lpThud = 0f;
        int thudLeft = 0;
        int thudTotal = 1;
        float thudGain = 0f;
        try {
            while (running) {
                if (steps > 0) {
                    steps = 0;
                    thudLeft = 1500;
                    thudTotal = 1500;
                    thudGain = 0.55f;
                }
                if (doors > 0) {
                    doors = 0;
                    thudLeft = 5000;
                    thudTotal = 5000;
                    thudGain = 1.0f;
                }
                float target = engine < 0f ? 0f : 0.14f + 0.12f * engine;
                float f0 = 24f + rpm * 62f;
                float wind = outdoor;
                float rn = rain;
                float m = master;
                for (int i = 0; i < BUFFER; i++) {
                    level += (target - level) * 0.0006f;
                    phase += f0 / Synth.RATE;
                    if (phase > 1f) {
                        phase -= 1f;
                    }
                    float a = (float) (2.0 * Math.PI * phase);
                    float tone = (float) (Math.sin(a) + 0.5 * Math.sin(2f * a) + 0.28 * Math.sin(3f * a + 1f))
                            * (0.82f + 0.18f * (float) Math.sin(a * 0.5f));
                    float n = r.nextFloat() * 2f - 1f;
                    lpWind += (n - lpWind) * 0.04f;
                    lpRain += (n - lpRain) * 0.45f;
                    float v = tone * level * 0.5f + lpWind * wind * 0.35f + lpRain * rn * 0.16f;
                    if (thudLeft > 0) {
                        lpThud += (n - lpThud) * 0.035f;
                        float env = thudLeft / (float) thudTotal;
                        v += lpThud * 4f * env * env * thudGain;
                        thudLeft--;
                    }
                    v *= m;
                    if (v > 1f) {
                        v = 1f;
                    } else if (v < -1f) {
                        v = -1f;
                    }
                    buf[i] = (short) (v * 12000f);
                }
                device.writeSamples(buf, 0, BUFFER);
            }
        } catch (Exception ignored) {
            // zamykanie urządzenia
        }
    }

    @Override
    public void dispose() {
        running = false;
        thread.interrupt();
        device.dispose();
    }
}
