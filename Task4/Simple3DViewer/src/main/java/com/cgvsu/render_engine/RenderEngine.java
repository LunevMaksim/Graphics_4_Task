package com.cgvsu.render_engine;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import javafx.scene.canvas.GraphicsContext;

import javax.vecmath.Matrix4f;
import javax.vecmath.Point2f;
import java.util.List;

import static com.cgvsu.render_engine.GraphicConveyor.*;

public class RenderEngine {

    private static final int BACKGROUND_ARGB = 0xFF1E2229;
    private static final int DEFAULT_FILL_ARGB = 0xFF6BA4FF;

    private static Rasterizer rasterizer;

    public static void render(
            final GraphicsContext graphicsContext,
            final Camera camera,
            final Model mesh,
            final int width,
            final int height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        if (rasterizer == null) {
            rasterizer = new Rasterizer(width, height);
        } else {
            rasterizer.resize(width, height);
        }

        rasterizer.clear(BACKGROUND_ARGB);

        if (mesh == null || mesh.polygons == null || mesh.vertices == null) {
            rasterizer.flushToCanvas(graphicsContext);
            return;
        }

        Matrix4f modelMatrix = rotateScaleTranslate();
        Matrix4f viewMatrix = camera.getViewMatrix();
        Matrix4f projectionMatrix = camera.getProjectionMatrix();

        Matrix4f mvp = new Matrix4f(modelMatrix);
        mvp.mul(viewMatrix);
        mvp.mul(projectionMatrix);

        javax.vecmath.Vector3f tmpVec = new javax.vecmath.Vector3f();

        List<Polygon> polygons = mesh.polygons;
        for (int i = 0; i < polygons.size(); i++) {
            List<Integer> vIdx = polygons.get(i).getVertexIndices();
            if (vIdx.size() < 3) {
                continue;
            }

            Vector3f m0 = mesh.vertices.get(vIdx.get(0));
            Vector3f m1 = mesh.vertices.get(vIdx.get(1));
            Vector3f m2 = mesh.vertices.get(vIdx.get(2));

            tmpVec.set(m0.x, m0.y, m0.z);
            javax.vecmath.Vector3f p0 = multiplyMatrix4ByVector3(mvp, tmpVec);
            Point2f s0 = vertexToPoint(p0, width, height);

            tmpVec.set(m1.x, m1.y, m1.z);
            javax.vecmath.Vector3f p1 = multiplyMatrix4ByVector3(mvp, tmpVec);
            Point2f s1 = vertexToPoint(p1, width, height);

            tmpVec.set(m2.x, m2.y, m2.z);
            javax.vecmath.Vector3f p2 = multiplyMatrix4ByVector3(mvp, tmpVec);
            Point2f s2 = vertexToPoint(p2, width, height);

            rasterizer.drawTriangle(
                    s0.x, s0.y, p0.z,
                    s1.x, s1.y, p1.z,
                    s2.x, s2.y, p2.z,
                    DEFAULT_FILL_ARGB
            );
        }

        rasterizer.flushToCanvas(graphicsContext);
    }
}