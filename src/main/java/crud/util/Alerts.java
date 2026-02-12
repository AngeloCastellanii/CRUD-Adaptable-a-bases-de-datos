package crud.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;

// Utilidades para mostrar alertas al usuario (errores, informacion, confirmaciones)
public final class Alerts {
    private Alerts() {}

    // Muestra un dialogo de error con titulo, encabezado y mensaje de excepcion
    public static void error(String title, String header, Throwable ex) {
        // 1. Crear alerta de tipo ERROR
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        
        // 2. Mostrar mensaje de la excepcion (o nombre de la clase si no hay mensaje)
        alert.setContentText(ex == null ? null : safeMessage(ex));
        alert.showAndWait();
    }

    // Muestra un dialogo de informacion con titulo, encabezado y contenido
    public static void info(String title, String header, String content) {
        // 1. Crear alerta de tipo INFORMACION
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Muestra un dialogo de confirmacion (Si/No) y devuelve true si el usuario acepta
    public static boolean confirm(String title, String header, String content) {
        // 1. Crear alerta de tipo CONFIRMACION con botones OK y CANCEL
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, content, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(header);
        
        // 2. Esperar respuesta del usuario y devolver true si presiono OK
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }

    // Extrae un mensaje seguro de una excepcion (evita null o vacio)
    private static String safeMessage(Throwable ex) {
        String msg = ex.getMessage();
        // Si no hay mensaje, devolver el nombre de la clase de la excepcion
        if (msg == null || msg.isBlank()) return ex.getClass().getSimpleName();
        return msg;
    }
}

