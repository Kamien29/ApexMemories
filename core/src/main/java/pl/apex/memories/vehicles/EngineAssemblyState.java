package pl.apex.memories.vehicles;

/**
 * Stan montażowy silnika zapisywany w save. Liczba dokręconych mocowań jest osobna
 * dla każdej części; silnik nie uruchomi się z brakującym albo luźnym elementem krytycznym.
 */
public class EngineAssemblyState {
    public float[] condition = {0.62f, 0.58f, 0.48f, 0.52f, 0.55f, 0.60f, 0.58f, 0.50f, 0.55f, 0.42f};
    public boolean[] installed = new boolean[EngineComponent.values().length];
    public int[] fasteners = new int[EngineComponent.values().length];

    public EngineAssemblyState() {
        for (int i = 0; i < EngineComponent.values().length; i++) {
            installed[i] = true;
            fasteners[i] = EngineComponent.values()[i].fasteners;
        }
    }

    /** Naprawia brakujące lub krótsze pola ze starych zapisów bez kasowania stanu gry. */
    public void normalize() {
        int n = EngineComponent.values().length;
        if (condition == null || condition.length != n) {
            float[] old = condition;
            condition = new float[n];
            for (int i = 0; i < n; i++) condition[i] = old != null && i < old.length ? old[i] : 0.55f;
        }
        if (installed == null || installed.length != n) {
            boolean[] old = installed;
            installed = new boolean[n];
            for (int i = 0; i < n; i++) installed[i] = old != null && i < old.length ? old[i] : true;
        }
        if (fasteners == null || fasteners.length != n) {
            int[] old = fasteners;
            fasteners = new int[n];
            for (int i = 0; i < n; i++) fasteners[i] = old != null && i < old.length
                    ? old[i] : (installed[i] ? EngineComponent.values()[i].fasteners : 0);
        }
        for (int i = 0; i < n; i++) {
            fasteners[i] = Math.max(0, Math.min(EngineComponent.values()[i].fasteners, fasteners[i]));
            condition[i] = Math.max(0f, Math.min(1f, condition[i]));
        }
    }

    public boolean readyToRun() {
        normalize();
        for (int i = 0; i < EngineComponent.values().length; i++) {
            if (EngineComponent.values()[i].critical
                    && (!installed[i] || fasteners[i] < EngineComponent.values()[i].fasteners)) return false;
        }
        return true;
    }

    /** Uśredniony wpływ podzespołów na moment silnika. Brak lub luźna część mocno go ogranicza. */
    public float powerFactor() {
        normalize();
        float sum = 0f;
        for (int i = 0; i < EngineComponent.values().length; i++) {
            float fit = installed[i] && fasteners[i] == EngineComponent.values()[i].fasteners ? 1f : 0.18f;
            sum += condition[i] * fit;
        }
        return sum / EngineComponent.values().length;
    }
}
