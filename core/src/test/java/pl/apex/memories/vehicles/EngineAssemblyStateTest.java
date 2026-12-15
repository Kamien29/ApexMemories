package pl.apex.memories.vehicles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EngineAssemblyStateTest {
    @Test
    public void completeFactoryAssemblyIsReadyToRun() {
        EngineAssemblyState assembly = new EngineAssemblyState();

        assertTrue(assembly.readyToRun());
        assertTrue(assembly.powerFactor() > 0.4f);
    }

    @Test
    public void missingCriticalPartBlocksEngineStart() {
        EngineAssemblyState assembly = new EngineAssemblyState();
        int sparkPlugs = EngineComponent.SPARK_PLUGS.ordinal();

        assembly.installed[sparkPlugs] = false;
        assembly.fasteners[sparkPlugs] = 0;

        assertFalse(assembly.readyToRun());
    }

    @Test
    public void everyFastenerMustBeTightenedForCriticalPart() {
        EngineAssemblyState assembly = new EngineAssemblyState();
        int timingBelt = EngineComponent.TIMING_BELT.ordinal();

        assembly.fasteners[timingBelt]--;

        assertFalse(assembly.readyToRun());
        assembly.fasteners[timingBelt]++;

        assertTrue(assembly.readyToRun());
    }

    @Test
    public void wornNonCriticalPartReducesPowerWithoutBlockingStart() {
        EngineAssemblyState assembly = new EngineAssemblyState();
        int filter = EngineComponent.AIR_FILTER.ordinal();
        float before = assembly.powerFactor();

        assembly.condition[filter] = 0.05f;

        assertTrue(assembly.readyToRun());
        assertTrue(assembly.powerFactor() < before);
    }

    @Test
    public void normalizeRepairsMissingSaveArraysAndClampsFasteners() {
        EngineAssemblyState assembly = new EngineAssemblyState();
        assembly.installed = null;
        assembly.condition = null;
        assembly.fasteners = new int[] {999};

        assembly.normalize();

        assertEquals(EngineComponent.values().length, assembly.fasteners.length);
        assertEquals(EngineComponent.AIR_FILTER.fasteners, assembly.fasteners[0]);
        assertTrue(assembly.readyToRun());
    }
}
