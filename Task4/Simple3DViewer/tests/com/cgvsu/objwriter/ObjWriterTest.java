package com.cgvsu.objwriter;

import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ObjWriterTest {
    @Test void preservesAllFourFaceFormats() {
        String data = "v 0 0 0\nv 1 0 0\nv 0 1 0\nvt 0.5 0.5\nvn 0 0 1\n";
        for (String face : new String[]{"1 2 3", "1/1 2/1 3/1", "1//1 2//1 3//1", "1/1/1 2/1/1 3/1/1"}) {
            var model = ObjReader.read(data + "f " + face);
            String saved = ObjWriter.write(model);
            assertTrue(saved.endsWith("f " + face + "\n"));
            assertEquals(saved, ObjWriter.write(ObjReader.read(saved)));
        }
    }
}
