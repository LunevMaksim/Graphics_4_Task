package com.cgvsu.objreader;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ObjReaderTest {
    private static final String POINTS = "v 0 0 0\nv 1 0 0\nv 0 1 0\n";

    @Test void readsCoordinates() {
        var vertex = ObjReader.parseVertex(List.of("1.01", "1.02", "1.03"), 5);
        assertEquals(1.01f, vertex.x);
        assertEquals(1.02f, vertex.y);
        assertEquals(1.03f, vertex.z);
    }

    @Test void rejectsBadCoordinates() {
        for (String row : List.of("v a b c", "v 1 2", "v 1 2 3 4", "v NaN 0 0", "vt x y", "# пусто"))
            assertThrows(ObjReaderException.class, () -> ObjReader.read(row), row);
    }

    @Test void handlesCommentsAndRelativeIndices() {
        var model = ObjReader.read(POINTS + "  f   -3 -2 -1 # грань");
        assertEquals(List.of(0, 1, 2), model.polygons.get(0).getVertexIndices());
    }

    @Test void acceptsFaceBeforeVertices() {
        var model = ObjReader.read("f 1 2 3\n" + POINTS);
        assertEquals(1, model.polygons.size());
    }

    @Test void reportsLineOfInvalidFace() {
        for (String face : List.of("1 2", "0 2 3", "1 2 4", "1 2 -4", "1/ 2 3", "1//1 2 3", "1/1 2 3")) {
            var error = assertThrows(ObjReaderException.class, () -> ObjReader.read(POINTS + "f " + face));
            assertTrue(error.getMessage().contains("Строка 4"));
        }
    }
}
