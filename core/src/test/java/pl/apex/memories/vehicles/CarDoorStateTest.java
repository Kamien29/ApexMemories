package pl.apex.memories.vehicles;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CarDoorStateTest {
    @Test
    public void eachDoorHasIndependentOpenState() {
        CarState car = new CarState();
        car.normalize();

        car.doorsOpen[0] = true;
        car.doorsOpen[2] = true;

        assertTrue(car.doorsOpen[0]);
        assertFalse(car.doorsOpen[1]);
        assertTrue(car.doorsOpen[2]);
        assertFalse(car.doorsOpen[3]);
    }

    @Test
    public void oldSaveWithoutDoorFieldsGetsSafeDefaults() {
        CarState car = new CarState();
        car.doorsOpen = null;
        car.doorCondition = null;
        car.normalize();

        assertFalse(car.doorsOpen[0]);
        assertFalse(car.doorsOpen[1]);
        assertTrue(car.doorCondition[0] > 0.5f);
        assertTrue(car.doorCondition[3] > 0.5f);
    }
}
