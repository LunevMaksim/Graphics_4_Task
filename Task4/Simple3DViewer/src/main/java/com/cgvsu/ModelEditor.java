package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

public class ModelEditor {
    public static void removePolygon(Model model, int number) {
        checkNumber(number, model.polygons.size());
        model.polygons.remove(number - 1);
    }

    public static void removeVertex(Model model, int number) {
        checkNumber(number, model.vertices.size());
        if (model.vertices.size() == 1)
            throw new IllegalArgumentException("Для сохранения в OBJ нужна хотя бы одна вершина.");

        int index = number - 1;
        model.vertices.remove(index);
        model.polygons.removeIf(face -> face.getVertexIndices().contains(index));
        for (Polygon face : model.polygons) {
            var indices = face.getVertexIndices();
            for (int i = 0; i < indices.size(); i++) {
                int vertex = indices.get(i);
                if (vertex > index) indices.set(i, vertex - 1);
            }
        }
    }

    private static void checkNumber(int number, int count) {
        if (number < 1 || number > count)
            throw new IllegalArgumentException("Введите номер от 1 до " + count + ".");
    }
}
