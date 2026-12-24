package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objreader.ObjReaderException;
import com.cgvsu.objwriter.ObjWriter;
import com.cgvsu.render_engine.Camera;
import javafx.scene.control.ListView;
import com.cgvsu.render_engine.RenderEngine;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javax.vecmath.Vector3f;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.List;
import javafx.scene.input.TransferMode;

public class GuiController {
    @FXML private Button removeButton, saveButton;
    @FXML private StackPane viewport;
    @FXML private Canvas canvas;
    @FXML private Label stats, status, hint, sceneStats;
    @FXML private ListView<SceneManager.Item> modelList;

    private final SceneManager scene = new SceneManager();
    private Model preview;
    private final Camera camera = new Camera(new Vector3f(0, 0, 100),
            new Vector3f(0, 0, 0), 1, 1, 0.01f, 100);

    @FXML
    private void initialize() {
        removeButton.disableProperty().bind(modelList.getSelectionModel().selectedItemProperty().isNull());
        saveButton.disableProperty().bind(removeButton.disableProperty());
        modelList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> showStats(current));
        viewport.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        });
        viewport.setOnDragDropped(event -> {
            var files = List.copyOf(event.getDragboard().getFiles());
            event.setDropCompleted(!files.isEmpty());
            event.consume();
            if (!files.isEmpty()) javafx.application.Platform.runLater(() -> addFiles(files));
        });
        canvas.widthProperty().bind(viewport.widthProperty());
        canvas.heightProperty().bind(viewport.heightProperty());
        canvas.widthProperty().addListener(observable -> redraw());
        canvas.heightProperty().addListener(observable -> redraw());
    }

    private void updatePreview() {
        preview = scene.buildPreview();
        sceneStats.setText("Модели   " + modelList.getItems().size()
                + "\nТреугольники   " + preview.polygons.size());
        redraw();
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
        var files = chooser("Добавить модели").showOpenMultipleDialog(canvas.getScene().getWindow());
        if (files != null) addFiles(files);
    }

    void addFiles(List<File> files) {
        int before = modelList.getItems().size();
        for (File file : files) {
            if (!file.isFile() || !file.getName().toLowerCase(Locale.ROOT).endsWith(".obj")) {
                error("Неверный формат", "Выберите файл OBJ вместо " + file.getName());
                continue;
            }
            try {
                scene.add(file.getName(), readModel(file));
            } catch (IOException | ObjReaderException e) {
                error("Не удалось открыть " + file.getName(), e.getMessage());
            }
        }
        int count = scene.items().size();
        if (count > before) refreshScene(count - 1);
    }

    private Model readModel(File file) throws IOException {
        String text;
        try {
            text = Files.readString(file.toPath());
        } catch (java.nio.charset.MalformedInputException e) {
            text = Files.readString(file.toPath(), java.nio.charset.Charset.forName("windows-1251"));
        }
        return ObjReader.read(text);
    }

    private void refreshScene(int index) {
        modelList.getItems().setAll(scene.items());
        if (index >= 0) {
            modelList.getSelectionModel().select(index);
            modelList.scrollTo(index);
        } else {
            showStats(null);
        }
        hint.setVisible(index < 0);
        updatePreview();
    }

    @FXML
    private void removeModel() {
        int index = modelList.getSelectionModel().getSelectedIndex();
        if (index < 0) return;
        scene.remove(index);
        refreshScene(Math.min(index, scene.items().size() - 1));
    }

    private void showStats(SceneManager.Item item) {
        if (item == null) {
            stats.setText("Нет данных");
            status.setText("Выберите или добавьте модель");
            return;
        }
        Model model = item.model();
        status.setText("На сцене: " + modelList.getItems().size() + "   ·   Выбрано: " + item.name());
        stats.setText("Вершины   " + model.vertices.size() + "\nПолигоны   " + model.polygons.size()
                + "\nНормали   " + model.normals.size() + "\nТекстурные координаты   " + model.textureVertices.size());
    }

    @FXML
    private void removeVertex() {
        editModel(true);
    }

    @FXML
    private void removePolygon() {
        editModel(false);
    }

    private void editModel(boolean vertex) {
        var selected = modelList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Нет активной модели", "Выберите модель в списке сцены.");
            return;
        }
        Model model = selected.model();
        int count = vertex ? model.vertices.size() : model.polygons.size();
        if (count == 0) {
            error("Удаление невозможно", "В модели нет полигонов.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(canvas.getScene().getWindow());
        dialog.setTitle(vertex ? "Удалить вершину" : "Удалить полигон");
        dialog.setHeaderText(selected.name() + (vertex
                ? "\nСвязанные полигоны тоже будут удалены."
                : "\nНомер по порядку граней в модели до триангуляции."));
        dialog.setContentText("Номер от 1 до " + count + ":");
        var input = dialog.showAndWait();
        if (input.isEmpty()) return;

        int before = model.polygons.size();
        try {
            int number = Integer.parseInt(input.get().trim());
            if (vertex) ModelEditor.removeVertex(model, number);
            else ModelEditor.removePolygon(model, number);
        } catch (NumberFormatException e) {
            error("Неверный номер", "Введите целое число от 1 до " + count + ".");
            return;
        } catch (IllegalArgumentException e) {
            error("Удаление невозможно", e.getMessage());
            return;
        }
        updatePreview();
        showStats(selected);
        status.setText(selected.name() + (vertex ? " · Вершина удалена" : "")
                + " · Удалено полигонов: " + (before - model.polygons.size()));
    }

    @FXML
    private void saveAs() {
        var selected = modelList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Нет модели", "Выберите модель в списке сцены.");
            return;
        }
        FileChooser dialog = chooser("Сохранить модель как");
        dialog.setInitialFileName("copy-" + selected.name());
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
            Files.writeString(file.toPath(), ObjWriter.write(selected.model()));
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
