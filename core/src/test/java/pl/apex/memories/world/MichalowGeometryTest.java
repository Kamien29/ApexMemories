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
