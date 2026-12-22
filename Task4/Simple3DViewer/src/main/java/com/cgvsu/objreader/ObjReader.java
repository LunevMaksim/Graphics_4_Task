package com.cgvsu.objreader;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ObjReader {
    public static Model read(String text) {
        Model model = new Model();
        List<Integer> faceLines = new ArrayList<>();
        int line = 0;
        for (String raw : text.replaceFirst("^\uFEFF", "").lines().toList()) {
            line++;
            String row = raw.split("#", 2)[0].trim();
            if (row.isEmpty()) continue;
            List<String> words = Arrays.asList(row.split("\\s+"));
            List<String> values = words.subList(1, words.size());
            switch (words.get(0)) {
                case "v" -> model.vertices.add(parseVertex(values, line));
                case "vn" -> model.normals.add(parseVertex(values, line));
                case "vt" -> {
                    if (values.size() < 2 || values.size() > 3)
                        throw new ObjReaderException("Ожидались координаты текстуры.", line);
                    if (values.size() == 3) number(values.get(2), line);
                    model.textureVertices.add(new Vector2f(number(values.get(0), line), number(values.get(1), line)));
                }
                case "f" -> {
                    model.polygons.add(face(values, model, line));
                    faceLines.add(line);
                }
            }
        }
        if (model.vertices.isEmpty()) throw new ObjReaderException("В файле нет вершин.", Math.max(1, line));
        // В LoadingTest.obj грань задана раньше вершин. Проверяем ссылки после чтения.
        for (int i = 0; i < model.polygons.size(); i++) {
            Polygon p = model.polygons.get(i);
            check(p.getVertexIndices(), model.vertices.size(), faceLines.get(i));
            check(p.getTextureVertexIndices(), model.textureVertices.size(), faceLines.get(i));
            check(p.getNormalIndices(), model.normals.size(), faceLines.get(i));
        }
        return model;
    }

    private static void check(List<Integer> indices, int size, int line) {
        for (int index : indices)
            if (index >= size) throw new ObjReaderException("Нет элемента с номером " + (index + 1), line);
    }

    static Vector3f parseVertex(List<String> values, int line) {
        if (values.size() != 3) throw new ObjReaderException("Ожидались три координаты.", line);
        return new Vector3f(number(values.get(0), line), number(values.get(1), line), number(values.get(2), line));
    }

    private static float number(String value, int line) {
        try {
            float n = Float.parseFloat(value);
            if (Float.isFinite(n)) return n;
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Некорректное число: " + value, line);
        }
        throw new ObjReaderException("Координата должна быть конечной.", line);
    }

    private static Polygon face(List<String> values, Model model, int line) {
        if (values.size() < 3) throw new ObjReaderException("Полигону нужны минимум три вершины.", line);
        Polygon polygon = new Polygon();
        for (String value : values) {
            // В OBJ встречаются четыре записи: v, v/t, v//n и v/t/n.
            String[] parts = value.split("/", -1);
            if (parts.length > 3 || parts[parts.length - 1].isEmpty())
                throw new ObjReaderException("Неверная запись грани: " + value, line);
            polygon.getVertexIndices().add(index(parts[0], model.vertices.size(), line));
            if (parts.length >= 2 && !parts[1].isEmpty())
                polygon.getTextureVertexIndices().add(index(parts[1], model.textureVertices.size(), line));
            if (parts.length == 3)
                polygon.getNormalIndices().add(index(parts[2], model.normals.size(), line));
        }
        int textures = polygon.getTextureVertexIndices().size();
        int normals = polygon.getNormalIndices().size();
        if ((textures != 0 && textures != values.size()) || (normals != 0 && normals != values.size()))
            throw new ObjReaderException("У вершин одной грани разные форматы.", line);
        return polygon;
    }

    private static int index(String value, int size, int line) {
        try {
            int n = Integer.parseInt(value);
            // Положительный индекс начинается с 1, отрицательный отсчитывается с конца.
            if (n > 0) return n - 1;
            if (n < 0 && n >= -size) return size + n;
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Ожидался целый индекс: " + value, line);
        }
        throw new ObjReaderException("Индекс за пределами списка: " + value, line);
    }
}
