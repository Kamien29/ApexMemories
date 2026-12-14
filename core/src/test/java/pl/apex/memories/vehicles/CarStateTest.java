package pl.apex.memories.vehicles;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

public class CarStateTest {
    @Test
    public void invalidDistanceDoesNotChangeWearOrMileage() {
        CarState car = new CarState();
        float km = car.km;
        float oilKm = car.oilKm;
        float oil = car.oil;
        float[] condition = car.cond.clone();

        assertNull(car.wear(-5f, new Random(1)));
        assertNull(car.wear(0f, new Random(1)));
        assertNull(car.wear(Float.NaN, new Random(1)));
        assertNull(car.wear(Float.POSITIVE_INFINITY, new Random(1)));
        assertNull(car.wear(Float.NEGATIVE_INFINITY, new Random(1)));

        assertEquals(km, car.km, 0f);
        assertEquals(oilKm, car.oilKm, 0f);
        assertEquals(oil, car.oil, 0f);
        assertArrayEquals(condition, car.cond, 0f);
    }

    @Test
    public void positiveDistanceAdvancesMileageAndWearsParts() {
        CarState car = new CarState();
        float initialKm = car.km;
        float initialOilKm = car.oilKm;
        float initialOil = car.oil;
        float[] initialCondition = car.cond.clone();

        assertNull(car.wear(1f, new Random(7)));

        assertEquals(initialKm + 1f, car.km, 0.0001f);
        assertEquals(initialOilKm + 1f, car.oilKm, 0.0001f);
        assertEquals(initialOil - 0.00011f, car.oil, 0.000001f);
        for (CarPart part : CarPart.values()) {
            int index = part.ordinal();
            assertTrue("Condition must not increase for " + part, car.cond[index] <= initialCondition[index]);
            assertTrue("Condition must not become negative for " + part, car.cond[index] >= 0f);
        }
    }

    @Test
    public void effectiveConditionAccountsForHiddenAssemblyFault() {
        CarState car = new CarState();
        int body = CarPart.BODY.ordinal();
        car.cond[body] = 0.8f;
        car.hidden[body] = 0.25f;

        assertEquals(0.6f, car.eff(CarPart.BODY), 0.0001f);

        car.hidden[body] = 2f;
        assertEquals(0f, car.eff(CarPart.BODY), 0f);
    }
}
