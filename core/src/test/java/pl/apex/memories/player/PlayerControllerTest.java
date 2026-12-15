package pl.apex.memories.player;

import static org.junit.Assert.assertTrue;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.math.collision.BoundingBox;

import org.junit.BeforeClass;
import org.junit.Test;

import pl.apex.memories.physics.CollisionWorld;

public class PlayerControllerTest {
    @BeforeClass
    public static void loadLibGdxNatives() {
        GdxNativesLoader.load();
    }

    private CollisionWorld floorWorld() {
        CollisionWorld world = new CollisionWorld();
        world.addSolid(new BoundingBox(new Vector3(-5f, -0.2f, -5f), new Vector3(5f, 0f, 5f)));
        return world;
    }

    @Test
    public void playerCanClimbAStandardLowStairRiser() {
        CollisionWorld world = floorWorld();
        world.addSolid(new BoundingBox(new Vector3(-0.5f, 0f, -0.2f),
                new Vector3(0.5f, 0.18f, 0.2f)));
        PlayerController player = new PlayerController(world, 0f, 0.3f, 0f);

        player.update(0.1f, 0f, 1f, 0f, 0f, 1f);

        assertTrue("The player should end on top of the 18 cm step", player.getPosition().y >= 0.179f);
    }

    @Test
    public void playerCanClimbTwoAdjacentStairRisers() {
        CollisionWorld world = floorWorld();
        world.addSolid(new BoundingBox(new Vector3(-0.5f, 0f, -0.2f),
                new Vector3(0.5f, 0.18f, 0.2f)));
        world.addSolid(new BoundingBox(new Vector3(-0.5f, 0f, -0.56f),
                new Vector3(0.5f, 0.36f, -0.2f)));
        PlayerController player = new PlayerController(world, 0f, 0.3f, 0f);

        player.update(0.1f, 0f, 1f, 0f, 0f, 1f);
        player.update(0.1f, 0f, 1f, 0f, 0f, 1f);

        assertTrue("The player should climb both adjacent risers", player.getPosition().y >= 0.359f);
    }

    @Test
    public void playerCannotStepThroughAHighWall() {
        CollisionWorld world = floorWorld();
        world.addSolid(new BoundingBox(new Vector3(-0.5f, 0f, -0.2f),
                new Vector3(0.5f, 1.0f, 0.2f)));
        PlayerController player = new PlayerController(world, 0f, 0.3f, 0f);

        player.update(0.1f, 0f, 1f, 0f, 0f, 1f);

        assertTrue("A one-metre wall must still block horizontal movement", player.getPosition().z > 0.45f);
        assertTrue("The wall must not launch the player upward", player.getPosition().y < 0.03f);
    }
}
