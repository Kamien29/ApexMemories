package pl.apex.memories.vehicles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CarControllerTest {
    @Test
    public void automaticTransmissionSelectsDriveAndReverseWhileStopped() {
        CarController controller = new CarController();

        assertTrue(controller.autoGearbox);
        assertEquals(1, controller.gear);
        assertTrue(controller.toggleAutomaticDirection());
        assertTrue(controller.isReverseSelected());
        assertTrue(controller.toggleAutomaticDirection());
        assertFalse(controller.isReverseSelected());
    }

    @Test
    public void manualModeDoesNotUseAutomaticDirectionToggle() {
        CarController controller = new CarController();
        controller.setAutomatic(false);

        assertFalse(controller.autoGearbox);
        assertFalse(controller.toggleAutomaticDirection());

        controller.setAutomatic(true);
        assertTrue(controller.autoGearbox);
        assertEquals(1, controller.gear);
    }
}
