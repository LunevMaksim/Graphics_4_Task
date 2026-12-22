package com.cgvsu.objwriter;

import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

public class ObjWriter {
    public static String write(Model model) {
        StringBuilder text = new StringBuilder();
        for (var v : model.vertices)
            text.append("v ").append(v.x).append(" ").append(v.y).append(" ").append(v.z).append("\n");
        for (var t : model.textureVertices)
            text.append("vt ").append(t.x).append(" ").append(t.y).append("\n");
        for (var n : model.normals)
            text.append("vn ").append(n.x).append(" ").append(n.y).append(" ").append(n.z).append("\n");

        for (Polygon face : model.polygons) {
            text.append("f");
            var vertices = face.getVertexIndices();
            var textures = face.getTextureVertexIndices();
            var normals = face.getNormalIndices();
            for (int i = 0; i < vertices.size(); i++) {
                text.append(" ").append(vertices.get(i) + 1);
                if (!textures.isEmpty() || !normals.isEmpty()) text.append("/");
                if (!textures.isEmpty()) text.append(textures.get(i) + 1);
                if (!normals.isEmpty()) text.append("/").append(normals.get(i) + 1);
            }
            text.append("\n");
        }
        return text.toString();
    }
}
