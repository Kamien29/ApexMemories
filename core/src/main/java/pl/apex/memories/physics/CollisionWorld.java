package pl.apex.memories.physics;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

/**
 * Statyczne bryły kolizyjne świata (prostopadłościany osiowe, AABB).
 * Lekkie rozwiązanie na etap 1; pełniejsza fizyka (pojazdy, części) dojdzie w kolejnych etapach.
 */
public class CollisionWorld {
    private final Array<BoundingBox> solids = new Array<BoundingBox>();
    private final Vector3 tmpHit = new Vector3();

    public BoundingBox addSolid(BoundingBox box) {
        solids.add(box);
        return box;
    }

    public void removeSolid(BoundingBox box) {
        solids.removeValue(box, true);
    }

    public Array<BoundingBox> getSolids() {
        return solids;
    }

    /** Pierwsza bryła nachodząca na zadane pudło (zetknięcie samymi ściankami się nie liczy) albo null. */
    public BoundingBox firstOverlap(BoundingBox q) {
        for (int i = 0; i < solids.size; i++) {
            BoundingBox s = solids.get(i);
            if (q.min.x < s.max.x && q.max.x > s.min.x
                    && q.min.y < s.max.y && q.max.y > s.min.y
                    && q.min.z < s.max.z && q.max.z > s.min.z) {
                return s;
            }
        }
        return null;
    }

    /** Odległość do najbliższej bryły na drodze promienia, nie więcej niż maxDist. */
    public float raycast(Ray ray, float maxDist) {
        float best = maxDist;
        for (int i = 0; i < solids.size; i++) {
            if (Intersector.intersectRayBounds(ray, solids.get(i), tmpHit)) {
                float d = tmpHit.dst(ray.origin);
                if (d < best) {
                    best = d;
                }
            }
        }
        return best;
    }
}
