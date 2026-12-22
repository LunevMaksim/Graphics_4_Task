package com.cgvsu;

import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objwriter.ObjWriter;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SceneManagerTest {
    private static final String TRIANGLE = "v 0 0 0\nv 1 0 0\nv 0 1 0\nvt 0 0\nf 1/1 2/1 3/1";
    private static final String QUAD = "v 0 0 0\nv 2 0 0\nv 2 2 0\nv 0 2 0\nf 1 2 3 4";
    private final SceneManager scene = new SceneManager();

    @Test void offsetsVertexAndTextureIndices() {
        scene.add("one", ObjReader.read(TRIANGLE));
        scene.add("two", ObjReader.read(TRIANGLE));
        var preview = scene.buildPreview();
        assertEquals(6, preview.vertices.size());
        assertEquals(2, preview.polygons.size());
        var second = preview.polygons.get(1);
        assertEquals(List.of(3, 4, 5), second.getVertexIndices());
        assertEquals(List.of(1, 1, 1), second.getTextureVertexIndices());
    }

    @Test void previewDoesNotChangeOriginalForExport() {
        scene.add("same.obj", ObjReader.read(TRIANGLE));
        scene.add("same.obj", ObjReader.read(QUAD));
        assertEquals(3, scene.buildPreview().polygons.size());
        var selected = scene.items().get(1).model();
        assertTrue(ObjWriter.write(selected).endsWith("f 1 2 3 4\n"));
        assertTrue(selected.normals.isEmpty());
    }

    @Test void removesOnlySelectedItemAndRebuildsIndices() {
        scene.add("one", ObjReader.read(QUAD));
        scene.add("two", ObjReader.read(TRIANGLE));
        scene.remove(0);
        assertEquals("two", scene.items().get(0).name());
        assertEquals(List.of(0, 1, 2), scene.buildPreview().polygons.get(0).getVertexIndices());
        scene.remove(0);
        assertTrue(scene.items().isEmpty());
        assertTrue(scene.buildPreview().polygons.isEmpty());
    }
}
