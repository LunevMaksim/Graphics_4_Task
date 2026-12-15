package com.cgvsu.render_engine;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

import java.util.Arrays;

public class Rasterizer {

    private int width;
    private int height;
    private float[] depthBuffer;
    private int[] colorBuffer;
    private WritableImage frameImage;

    public Rasterizer(int width, int height) {
        resize(width, height);
    }

    public void resize(int newWidth, int newHeight) {
        int safeWidth = Math.max(1, newWidth);
        int safeHeight = Math.max(1, newHeight);
        if (safeWidth == this.width && safeHeight == this.height && depthBuffer != null) {
            return;
        }
        this.width = safeWidth;
        this.height = safeHeight;
        int size = this.width * this.height;
        this.depthBuffer = new float[size];
        this.colorBuffer = new int[size];
        this.frameImage = new WritableImage(this.width, this.height);
    }

    public void clear(int argbColor) {
        Arrays.fill(depthBuffer, Float.POSITIVE_INFINITY);
        Arrays.fill(colorBuffer, argbColor);
    }

    /**
     * Растеризует треугольник с координатами в экранном пространстве (x, y) и глубиной z
     * (где меньшее z — ближе к камере после проекции).
     */
    public void drawTriangle(
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            int argbColor) {

        float area = edgeFunction(x0, y0, x1, y1, x2, y2);
        if (Math.abs(area) < 1e-6f) {
            return; // вырожденный треугольник
        }

        // Если треугольник задан по часовой стрелке — меняем порядок двух вершин,
        // чтобы барицентрические веса были неотрицательными при едином знаке area
        if (area < 0) {
            float tx = x1, ty = y1, tz = z1;
            x1 = x2; y1 = y2; z1 = z2;
            x2 = tx; y2 = ty; z2 = tz;
            area = -area;
        }

        float invArea = 1.0f / area;

        int minX = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2))));
        int maxX = Math.min(width - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        int minY = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2))));
        int maxY = Math.min(height - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));

        if (minX > maxX || minY > maxY) {
            return;
        }

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            int rowOffset = y * width;

            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float w0 = edgeFunction(x1, y1, x2, y2, px, py);
                float w1 = edgeFunction(x2, y2, x0, y0, px, py);
                float w2 = edgeFunction(x0, y0, x1, y1, px, py);

                if (w0 >= 0 && w1 >= 0 && w2 >= 0) {
                    float b0 = w0 * invArea;
                    float b1 = w1 * invArea;
                    float b2 = w2 * invArea;

                    float z = b0 * z0 + b1 * z1 + b2 * z2;
                    int idx = rowOffset + x;

                    if (z < depthBuffer[idx]) {
                        depthBuffer[idx] = z;
                        colorBuffer[idx] = argbColor;
                    }
                }
            }
        }
    }

    /**
     * Выводит готовый буфер пикселей на GraphicsContext одним вызовом.
     */
    public void flushToCanvas(GraphicsContext gc) {
        frameImage.getPixelWriter().setPixels(
                0, 0, width, height,
                PixelFormat.getIntArgbInstance(),
                colorBuffer, 0, width
        );
        gc.drawImage(frameImage, 0, 0);
    }

    private static float edgeFunction(float ax, float ay, float bx, float by, float cx, float cy) {
        return (cx - ax) * (by - ay) - (cy - ay) * (bx - ax);
    }
}