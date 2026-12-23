package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objwriter.ObjWriter;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ModelEditorTest {
    private final Model model = ObjReader.read("""
            v 0 0 0
            v 1 0 0
            v 1 1 0
            v 0 1 0
            v 0 0 1
            vt 0 0
            vt 1 0
            vt 0 1
            vn 0 0 1
            f 1 2 3 4
            f 2 3 5
            f 1/3/1 4/2/1 5/1/1
            """);

    @Test void removesOnlyRequestedPolygon() {
        ModelEditor.removePolygon(model, 1);
        assertEquals(5, model.vertices.size());
        assertEquals(2, model.polygons.size());
        assertEquals(List.of(1, 2, 4), model.polygons.get(0).getVertexIndices());
    }

    @Test void removesConnectedFacesAndKeepsTextureAndNormalIndices() {
        ModelEditor.removeVertex(model, 2);
        var saved = ObjReader.read(ObjWriter.write(model));
        assertEquals(4, saved.vertices.size());
        assertEquals(1, saved.polygons.size());
        var face = saved.polygons.get(0);
        assertEquals(List.of(0, 2, 3), face.getVertexIndices());
        assertEquals(List.of(2, 1, 0), face.getTextureVertexIndices());
        assertEquals(List.of(0, 0, 0), face.getNormalIndices());
    }

    @Test void rejectsInvalidNumbersWithoutChanges() {
        String before = ObjWriter.write(model);
        for (int number : new int[]{-1, 0, 6}) {
            assertThrows(IllegalArgumentException.class, () -> ModelEditor.removeVertex(model, number));
            assertThrows(IllegalArgumentException.class, () -> ModelEditor.removePolygon(model, number));
        }
        assertEquals(before, ObjWriter.write(model));
    }

    @Test void onlyEditsOneModelInScene() {
        SceneManager scene = new SceneManager();
        var other = ObjReader.read(ObjWriter.write(model));
        scene.add("one", model);
        scene.add("two", other);
        assertEquals(8, scene.buildPreview().polygons.size());
        ModelEditor.removeVertex(model, 5);
        assertEquals(6, scene.buildPreview().polygons.size());
        assertEquals(3, other.polygons.size());
        assertEquals(5, other.vertices.size());
    }

    @Test void keepsLastVertexForExport() {
        var point = ObjReader.read("v 1 2 3");
        assertThrows(IllegalArgumentException.class, () -> ModelEditor.removeVertex(point, 1));
        assertEquals(1, point.vertices.size());
    }
}
