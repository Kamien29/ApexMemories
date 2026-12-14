package pl.apex.memories.world;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MichalowGeometryTest {
    @Test
    public void windingEstateRoadSegmentsAreRecognisedAsRoad() {
        assertTrue(Michalow.ESTATE_ROADS.size() >= 20);
        for (Michalow.RoadSegment segment : Michalow.ESTATE_ROADS) {
            float x = (segment.x1 + segment.x2) * 0.5f;
            float z = (segment.z1 + segment.z2) * 0.5f;
            assertTrue("Segment midpoint must be a drivable/clear road area",
                    Michalow.onStreet(x, z, 0.25f));
        }
    }

    @Test
    public void innerRoadsNeverCutThroughApartmentFootprints() {
        for (Michalow.RoadSegment road : Michalow.ESTATE_ROADS) {
            for (int step = 0; step <= 60; step++) {
                float t = step / 60f;
                float x = road.x1 + (road.x2 - road.x1) * t;
                float z = road.z1 + (road.z2 - road.z1) * t;
                for (Michalow.Block block : Michalow.BLOCKS) {
                    float rad = block.yawDeg * (float) Math.PI / 180f;
                    float dx = x - block.x;
                    float dz = z - block.z;
                    float localX = dx * (float) Math.cos(rad) - dz * (float) Math.sin(rad);
                    float localZ = dx * (float) Math.sin(rad) + dz * (float) Math.cos(rad);
                    boolean overlaps = Math.abs(localX) < block.w / 2f + road.width / 2f
                            && Math.abs(localZ) < block.d / 2f + road.width / 2f;
                    assertFalse("Estate road crosses a slab at (" + block.x + ", " + block.z + ")",
                            overlaps);
                }
            }
        }
    }

    @Test
    public void parkingLotsArePlacedOutsideBuildingFootprints() {
        for (Michalow.ParkingLot lot : Michalow.PARKING_LOTS) {
            for (Michalow.Block block : Michalow.BLOCKS) {
                float rad = block.yawDeg * (float) Math.PI / 180f;
                float dx = lot.x - block.x;
                float dz = lot.z - block.z;
                float localX = dx * (float) Math.cos(rad) - dz * (float) Math.sin(rad);
                float localZ = dx * (float) Math.sin(rad) + dz * (float) Math.cos(rad);
                float radius = Math.max(lot.w, lot.d) / 2f;
                boolean overlaps = Math.abs(localX) < block.w / 2f + radius
                        && Math.abs(localZ) < block.d / 2f + radius;
                assertFalse("Parking bay overlaps an apartment footprint", overlaps);
            }
        }
    }

    @Test
    public void rotatedSlabFootprintIncludesItsCentre() {
        Michalow.Block rotated = null;
        for (Michalow.Block block : Michalow.BLOCKS) {
            if (Math.abs(block.yawDeg) > 0.1f) {
                rotated = block;
                break;
            }
        }
        assertTrue("The reference map contains angled slab buildings", rotated != null);
        assertTrue(Michalow.onBlock(rotated.x, rotated.z, 0f));
    }

    @Test
    public void rotatedSlabFootprintDoesNotUseUnrotatedWorldAxes() {
        Michalow.Block rotated = null;
        for (Michalow.Block block : Michalow.BLOCKS) {
            if (Math.abs(block.yawDeg) > 0.1f && block.x < 0f) {
                rotated = block;
                break;
            }
        }
        assertTrue("Expected an isolated angled building on the western side", rotated != null);

        float rad = rotated.yawDeg * (float) Math.PI / 180f;
        float localX = rotated.w / 2f + 2.5f;
        float localZ = 0f;
        float x = rotated.x + localX * (float) Math.cos(rad) + localZ * (float) Math.sin(rad);
        float z = rotated.z - localX * (float) Math.sin(rad) + localZ * (float) Math.cos(rad);

        assertFalse("Point outside the narrow side of the rotated footprint must remain walkable",
                Michalow.onBlock(x, z, 0f));
    }
}
