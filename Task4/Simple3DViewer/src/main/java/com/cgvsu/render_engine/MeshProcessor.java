package com.cgvsu.render_engine;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.util.ArrayList;
import java.util.List;

public class MeshProcessor {

    private static final float EPS = 1e-7f;

    /**
     * Подготавливает модель к отрисовке:
     * 1) разбивает полигоны на треугольники;
     * 2) заново вычисляет вершинные нормали (игнорируя старые из файла).
     */
    public static void prepareForRender(Model model) {
        if (model == null || model.polygons == null || model.polygons.isEmpty()) {
            return;
        }
        triangulate(model);
        recalculateVertexNormals(model);
    }

    /**
     * Триангуляция полигонов веерным способом: (0, i, i+1).
     * Переносит индексы вершин, текстурных координат (если они есть) и очищает старые нормали.
     */
    public static void triangulate(Model model) {
        ArrayList<Polygon> triangulatedPolygons = new ArrayList<>();

        for (Polygon polygon : model.polygons) {
            ArrayList<Integer> vIdx = polygon.getVertexIndices();
            ArrayList<Integer> vtIdx = polygon.getTextureVertexIndices();
            int count = vIdx.size();

            if (count < 3) {
                continue;
            }

            boolean hasTex = vtIdx != null && vtIdx.size() == count;

            for (int i = 1; i < count - 1; i++) {
                Polygon tri = new Polygon();

                ArrayList<Integer> triV = new ArrayList<>(3);
                triV.add(vIdx.get(0));
                triV.add(vIdx.get(i));
                triV.add(vIdx.get(i + 1));
                tri.setVertexIndices(triV);

                if (hasTex) {
                    ArrayList<Integer> triVt = new ArrayList<>(3);
                    triVt.add(vtIdx.get(0));
                    triVt.add(vtIdx.get(i));
                    triVt.add(vtIdx.get(i + 1));
                    tri.setTextureVertexIndices(triVt);
                }

                // Нормали пересчитаем заново после триангуляции
                triangulatedPolygons.add(tri);
            }
        }

        model.polygons = triangulatedPolygons;
    }

    /**
     * Пересчитывает сглаженные нормали в вершинах:
     * - для каждого треугольника находит нормаль плоскости;
     * - суммирует её в каждой из трёх вершин треугольника;
     * - нормализует итоговые векторы в model.normals и записывает индексы в полигоны.
     */
    public static void recalculateVertexNormals(Model model) {
        int vertexCount = model.vertices.size();
        if (vertexCount == 0) {
            return;
        }

        float[] accX = new float[vertexCount];
        float[] accY = new float[vertexCount];
        float[] accZ = new float[vertexCount];

        for (Polygon polygon : model.polygons) {
            ArrayList<Integer> vIdx = polygon.getVertexIndices();
            if (vIdx.size() < 3) {
                continue;
            }

            int i0 = vIdx.get(0);
            int i1 = vIdx.get(1);
            int i2 = vIdx.get(2);

            Vector3f p0 = model.vertices.get(i0);
            Vector3f p1 = model.vertices.get(i1);
            Vector3f p2 = model.vertices.get(i2);

            // u = p1 - p0, v = p2 - p0
            float ux = p1.x - p0.x;
            float uy = p1.y - p0.y;
            float uz = p1.z - p0.z;

            float vx = p2.x - p0.x;
            float vy = p2.y - p0.y;
            float vz = p2.z - p0.z;

            // n = u x v (вклад треугольника пропорционален его площади, что хорошо сглаживает сетку)
            float nx = uy * vz - uz * vy;
            float ny = uz * vx - ux * vz;
            float nz = ux * vy - uy * vx;

            accX[i0] += nx; accY[i0] += ny; accZ[i0] += nz;
            accX[i1] += nx; accY[i1] += ny; accZ[i1] += nz;
            accX[i2] += nx; accY[i2] += ny; accZ[i2] += nz;
        }

        ArrayList<Vector3f> newNormals = new ArrayList<>(vertexCount);
        for (int i = 0; i < vertexCount; i++) {
            float lenSq = accX[i] * accX[i] + accY[i] * accY[i] + accZ[i] * accZ[i];
            if (lenSq > EPS * EPS) {
                float invLen = (float) (1.0 / Math.sqrt(lenSq));
                newNormals.add(new Vector3f(accX[i] * invLen, accY[i] * invLen, accZ[i] * invLen));
            } else {
                // Защита от вырожденных/изолированных вершин, чтобы не получить NaN
                newNormals.add(new Vector3f(0f, 1f, 0f));
            }
        }

        model.normals = newNormals;

        // Привязываем индексы нормалей к каждому треугольнику (совпадают с индексами вершин)
        for (Polygon polygon : model.polygons) {
            ArrayList<Integer> vIdx = polygon.getVertexIndices();
            ArrayList<Integer> nIdx = new ArrayList<>(vIdx.size());
            for (int idx : vIdx) {
                nIdx.add(idx);
            }
            polygon.setNormalIndices(nIdx);
        }
    }

    /**
     * Вспомогательный метод для вычисления нормали отдельного треугольника (пригодится для flat-освещения).
     */
    public static Vector3f computeTriangleNormal(Vector3f p0, Vector3f p1, Vector3f p2) {
        float ux = p1.x - p0.x;
        float uy = p1.y - p0.y;
        float uz = p1.z - p0.z;

        float vx = p2.x - p0.x;
        float vy = p2.y - p0.y;
        float vz = p2.z - p0.z;

        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;

        float lenSq = nx * nx + ny * ny + nz * nz;
        if (lenSq <= EPS * EPS) {
            return new Vector3f(0f, 1f, 0f);
        }
        float invLen = (float) (1.0 / Math.sqrt(lenSq));
        return new Vector3f(nx * invLen, ny * invLen, nz * invLen);
    }

    // Приватный конструктор для утилитного класса
    private MeshProcessor() {
    }
}