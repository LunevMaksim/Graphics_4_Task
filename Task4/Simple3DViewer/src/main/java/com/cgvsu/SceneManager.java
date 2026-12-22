package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import com.cgvsu.render_engine.MeshProcessor;
import java.util.ArrayList;
import java.util.List;

public class SceneManager {
    public record Item(String name, Model model) {
        @Override public String toString() { return name; }
    }

    private final List<Item> items = new ArrayList<>();

    public List<Item> items() {
        return List.copyOf(items);
    }

    public void add(String name, Model model) {
        items.add(new Item(name, model));
    }

    public void remove(int index) {
        items.remove(index);
    }

    // RenderEngine очищает буфер при каждом вызове. Передаём ему всю сцену за один раз.
    public Model buildPreview() {
        Model preview = new Model();
        for (Item item : items) {
            Model model = item.model();
            int vertexOffset = preview.vertices.size();
            int textureOffset = preview.textureVertices.size();
            preview.vertices.addAll(model.vertices);
            preview.textureVertices.addAll(model.textureVertices);

            // У каждой модели своя нумерация с нуля. Сдвигаем индексы только в копии.
            for (Polygon face : model.polygons) {
                Polygon copy = new Polygon();
                for (int index : face.getVertexIndices())
                    copy.getVertexIndices().add(vertexOffset + index);
                for (int index : face.getTextureVertexIndices())
                    copy.getTextureVertexIndices().add(textureOffset + index);
                preview.polygons.add(copy);
            }
        }
        // Триангуляция и расчёт нормалей остаются в модуле рендерера.
        MeshProcessor.prepareForRender(preview);
        return preview;
    }
}
