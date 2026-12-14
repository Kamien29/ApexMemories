package pl.apex.memories.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;

import org.junit.Test;

/** Regression checks for materials used by the exterior car and the driver's cabin. */
public class ModelsTest {
    @Test
    public void glassMaterialUsesAlphaBlending() {
        Material glass = Models.glassMaterial();
        BlendingAttribute blending = (BlendingAttribute) glass.get(BlendingAttribute.Type);

        assertNotNull("Car windows must have a blending attribute", blending);
        assertEquals(GL20.GL_SRC_ALPHA, blending.sourceFunction);
        assertEquals(GL20.GL_ONE_MINUS_SRC_ALPHA, blending.destFunction);
        assertTrue("Window glass must let the outside world remain visible",
                blending.opacity > 0f && blending.opacity < 1f);
        assertEquals(Models.GLASS_OPACITY, blending.opacity, 0.0001f);
    }
}
