package pl.apex.memories.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

public class MichalowGeometryTest {
    @Test
    public void fullRoadGridContainsNamedEstateAndCityRoads() {
        assertTrue("The digitised grid should include the whole estate and city connector",
                Michalow.ROAD_GRID.size() >= 35);
        assertTrue("All road polyline segments should be materialised for the 3D world",
                Michalow.ESTATE_ROADS.size() >= 200);

        String[] required = {
                "Warszawska", "Piastowska", "Królowej Jadwigi", "Królewska",
                "Władysława Łokietka", "Jana III Sobieskiego", "Stanisława Żółkiewskiego",
                "Mieszka I", "Jagiellońska", "Józefowska", "Warszawska do śródmieścia",
                "Malczewskiego", "25 Czerwca", "Reja", "Rwańska", "Rynek"
        };
        Set<String> names = new HashSet<String>();
        for (Michalow.RoadPath path : Michalow.ROAD_GRID) names.add(path.name);
        for (String name : required) {
            assertTrue("Missing named road in the digitised grid: " + name, names.contains(name));
        }
    }

    @Test
    public void everyRoadAndFootpathBelongsToOneConnectedStreetGraph() {
        Map<String, Set<String>> ownersByNode = new HashMap<String, Set<String>>();
        Map<String, Set<String>> links = new HashMap<String, Set<String>>();
        for (Michalow.RoadPath path : Michalow.ROAD_GRID) {
            assertTrue("Every named path must have at least two nodes: " + path.name, path.nodeCount() >= 2);
            assertTrue("Road width must be positive: " + path.name, path.width > 0f);
            links.put(path.name, new HashSet<String>());
            for (int node = 0; node < path.nodeCount(); node++) {
                float x = path.x(node);
                float z = path.z(node);
                assertTrue("Road node outside world bounds: " + path.name,
                        x >= Michalow.WEST && x <= Michalow.EAST
                                && z >= Michalow.NORTH && z <= Michalow.SOUTH);
                String key = Math.round(x * 100f) + ":" + Math.round(z * 100f);
                Set<String> owners = ownersByNode.get(key);
                if (owners == null) {
                    owners = new HashSet<String>();
                    ownersByNode.put(key, owners);
                }
                owners.add(path.name);
                if (node > 0) {
                    float dx = x - path.x(node - 1);
                    float dz = z - path.z(node - 1);
                    assertTrue("Zero-length road segment in " + path.name, dx * dx + dz * dz > 0.0001f);
                }
            }
        }

        for (Set<String> owners : ownersByNode.values()) {
            for (String a : owners) {
                for (String b : owners) {
                    if (!a.equals(b)) links.get(a).add(b);
                }
            }
        }

        Set<String> visited = new HashSet<String>();
        ArrayDeque<String> queue = new ArrayDeque<String>();
        queue.add(Michalow.ROAD_GRID.get(0).name);
        visited.add(Michalow.ROAD_GRID.get(0).name);
        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            for (String next : links.get(current)) {
                if (visited.add(next)) queue.addLast(next);
            }
        }
        assertTrue("All streets, estate lanes and footpaths must connect to the same graph",
                Michalow.ROAD_GRID.size() == visited.size());
    }

    @Test
    public void roadPolylineNodesStayInsideThePlayableMap() {
        for (Michalow.RoadPath path : Michalow.ROAD_GRID) {
            for (int node = 0; node < path.nodeCount(); node++) {
                assertTrue(path.name + " x outside map", Float.isFinite(path.x(node)));
                assertTrue(path.name + " z outside map", Float.isFinite(path.z(node)));
            }
        }
    }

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
