package crud;

import crud.ui.ConnectionView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        // 1. Crear la pantalla inicial de conexion
        var root = new ConnectionView(stage);
        
        // 2. Crear la escena con tamano inicial de 980x560
        var scene = new Scene(root, 980, 560);
        
        // 3. Cargar la hoja de estilos CSS (aunque este vacia por ahora)
        scene.getStylesheets().add(getClass().getResource("/app.css").toExternalForm());

        // 4. Configurar titulo y tamanos minimos de la ventana
        stage.setTitle("CRUD Grafico (JavaFX + PostgreSQL)");
        stage.setMinWidth(900);
        stage.setMinHeight(520);
        
        // 5. Asignar la escena a la ventana y mostrarla
        stage.setScene(scene);
        stage.show();
    }

    // 6. Metodo main: punto de entrada de la aplicacion
    public static void main(String[] args) {
        launch(args);
    }
}

