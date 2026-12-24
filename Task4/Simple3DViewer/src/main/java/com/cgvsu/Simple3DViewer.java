package com.cgvsu;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.io.File;

public class Simple3DViewer extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("fxml/gui.fxml"));
        stage.setScene(new Scene(loader.load(), 1100, 700));
        stage.setMinWidth(780);
        stage.setMinHeight(480);
        stage.setTitle("3D Viewer");
        stage.show();
        GuiController controller = loader.getController();
        controller.addFiles(getParameters().getRaw().stream().map(File::new).toList());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
