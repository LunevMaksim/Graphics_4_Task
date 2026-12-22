package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objreader.ObjReaderException;
import com.cgvsu.objwriter.ObjWriter;
import com.cgvsu.render_engine.Camera;
import com.cgvsu.render_engine.MeshProcessor;
import com.cgvsu.render_engine.RenderEngine;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javax.vecmath.Vector3f;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

public class GuiController {
    @FXML private StackPane viewport;
    @FXML private Canvas canvas;
    @FXML private Label fileName, stats, status, hint;

    private Model original;
    private Model preview;
    private final Camera camera = new Camera(new Vector3f(0, 0, 100),
            new Vector3f(0, 0, 0), 1, 1, 0.01f, 100);

    @FXML
    private void initialize() {
        canvas.widthProperty().bind(viewport.widthProperty());
        canvas.heightProperty().bind(viewport.heightProperty());
        canvas.widthProperty().addListener(observable -> redraw());
        canvas.heightProperty().addListener(observable -> redraw());
    }

    private void redraw() {
        int width = (int) canvas.getWidth();
        int height = (int) canvas.getHeight();
        if (preview == null || width < 1 || height < 1) return;
        camera.setAspectRatio((float) width / height);
        RenderEngine.render(canvas.getGraphicsContext2D(), camera, preview, width, height);
    }

    private FileChooser chooser(String title) {
        FileChooser dialog = new FileChooser();
        dialog.setTitle(title);
        dialog.getExtensionFilters().add(new FileChooser.ExtensionFilter("Wavefront OBJ", "*.obj", "*.OBJ"));
        return dialog;
    }

    @FXML
    private void open() {
        File file = chooser("Открыть модель").showOpenDialog(canvas.getScene().getWindow());
        if (file == null) return;
        try {
            load(file);
        } catch (IOException | ObjReaderException e) {
            error("Не удалось открыть модель", e.getMessage());
        }
    }

    void load(File file) throws IOException {
        String text;
        try {
            text = Files.readString(file.toPath());
        } catch (java.nio.charset.MalformedInputException e) {
            text = Files.readString(file.toPath(), java.nio.charset.Charset.forName("windows-1251"));
        }
        Model model = ObjReader.read(text);
        // MeshProcessor заменяет полигоны и нормали. Сохраняем исходную модель для экспорта.
        Model display = new Model();
        display.vertices = model.vertices;
        display.textureVertices = model.textureVertices;
        display.polygons = model.polygons;
        MeshProcessor.prepareForRender(display);

        original = model;
        preview = display;
        fileName.setText(file.getName());
        stats.setText("Вершины   " + model.vertices.size() + "\nПолигоны   " + model.polygons.size()
                + "\nНормали   " + model.normals.size() + "\nТекстурные координаты   " + model.textureVertices.size());
        hint.setVisible(false);
        status.setText("Открыт файл  ·  " + file.getName());
        redraw();
    }

    @FXML
    private void saveAs() {
        if (original == null) {
            error("Нет модели", "Сначала откройте OBJ-файл.");
            return;
        }
        FileChooser dialog = chooser("Сохранить модель как");
        dialog.setInitialFileName("copy-" + fileName.getText());
        File file = dialog.showSaveDialog(canvas.getScene().getWindow());
        if (file == null) return;
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".obj")) {
            file = new File(file.getPath() + ".obj");
            if (file.exists()) {
                error("Файл уже существует", "Выберите другое имя или укажите расширение .obj.");
                return;
            }
        }
        try {
            Files.writeString(file.toPath(), ObjWriter.write(original));
            status.setText("Сохранено  ·  " + file.getName());
        } catch (IOException e) {
            error("Не удалось сохранить модель", e.getMessage());
        }
    }

    private void error(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(canvas.getScene().getWindow());
        alert.setTitle("3D Viewer");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void move(float x, float y, float z) {
        camera.movePosition(new Vector3f(x, y, z));
        redraw();
    }

    @FXML private void forward()  { move(0, 0, -0.5f); }
    @FXML private void backward() { move(0, 0, 0.5f); }
    @FXML private void left()     { move(0.5f, 0, 0); }
    @FXML private void right()    { move(-0.5f, 0, 0); }
    @FXML private void up()       { move(0, 0.5f, 0); }
    @FXML private void down()     { move(0, -0.5f, 0); }
    @FXML private void exit()     { canvas.getScene().getWindow().hide(); }
}
