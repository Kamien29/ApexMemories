package pl.apex.memories.audio;

import java.util.concurrent.LinkedBlockingQueue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.Disposable;

/** Odtwarza wygenerowane próbki w osobnym wątku (writeSamples blokuje, więc nie w pętli gry). */
public class AudioOut implements Disposable {
    private final AudioDevice device;
    private final LinkedBlockingQueue<short[]> queue = new LinkedBlockingQueue<short[]>();
    private final Thread thread;
    private volatile boolean running = true;

    public AudioOut() {
        device = Gdx.audio.newAudioDevice(Synth.RATE, true);
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    while (running) {
                        short[] pcm = queue.take();
                        device.writeSamples(pcm, 0, pcm.length);
                    }
                } catch (InterruptedException ignored) {
                    // zamykanie
                }
            }
        }, "apex-audio");
        thread.setDaemon(true);
        thread.start();
    }

    /** Kolejny dźwięk zastępuje czekające w kolejce (nie nakładają się). */
    public void play(short[] pcm) {
        queue.clear();
        queue.offer(pcm);
    }

    @Override
    public void dispose() {
        running = false;
        thread.interrupt();
        device.dispose();
    }
}
