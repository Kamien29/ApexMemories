package pl.apex.memories.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CrimeSystemTest {
    @Test
    public void detectionChanceStaysWithinConfiguredBounds() {
        assertEquals(0.14f, CrimeSystem.detectionChance(-1f), 0.0001f);
        assertEquals(0.62f, CrimeSystem.detectionChance(1f), 0.0001f);
    }

    @Test
    public void repeatedTheftIncreasesTheChanceOfDetection() {
        float firstAttempt = CrimeSystem.detectionChance(0f);
        float afterSeveralThefts = CrimeSystem.detectionChance(0.66f);

        assertTrue(afterSeveralThefts > firstAttempt);
    }
}
