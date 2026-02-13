package crud.ui;

import crud.model.ColumnInfo;
import crud.util.ValueParser;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dialogo modal para crear o editar un registro.
 * Genera campos de forma dinamica segun las columnas de la tabla.
 */
public final class RecordDialog {
    private RecordDialog() {}

    /**
     * Muestra dialogo para crear un nuevo registro.
     * @param columns Lista de columnas de la tabla
     * @param disabledColumns Columnas que no se pueden editar (ej: auto-increment)
     * @return Map con valores ingresados o null si cancelo
     */
    public static Map<String, Object> showCreate(List<ColumnInfo> columns, Set<String> disabledColumns) {
        return show("Crear registro", null, columns, disabledColumns);
    }

    /**
     * Muestra dialogo para editar un registro existente.
     * @param currentRow Valores actuales del registro
     * @param columns Lista de columnas de la tabla
     * @param disabledColumns Columnas que no se pueden editar (ej: PK, auto-increment)
     * @return Map con valores modificados o null si cancelo
     */
    public static Map<String, Object> showEdit(Map<String, Object> currentRow, List<ColumnInfo> columns, Set<String> disabledColumns) {
        return show("Editar registro", currentRow, columns, disabledColumns);
    }

    /**
     * Metodo privado que construye el dialogo comun para crear y editar.
     */
    private static Map<String, Object> show(String title,
                                            Map<String, Object> currentRow,
                                            List<ColumnInfo> columns,
                                            Set<String> disabledColumns) {
        // 1. Crear dialogo modal con botones OK y CANCEL
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // 2. Crear grid para los campos del formulario
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 20));

        // 3. Mapa para guardar los TextField por nombre de columna
        Map<String, TextField> inputs = new LinkedHashMap<>();

        // 4. Crear un campo por cada columna de la tabla
        int r = 0;
        for (ColumnInfo col : columns) {
            String name = col.name();
            Label label = new Label(name + ":");
            TextField tf = new TextField();
            tf.setPrefColumnCount(28);

            // 5. Si es edicion, llenar con valores actuales
            if (currentRow != null) {
                Object v = currentRow.get(name);
                tf.setText(v == null ? "" : String.valueOf(v));
            }

            // 6. Deshabilitar columnas que no se pueden editar
            if (disabledColumns.contains(name)) {
                tf.setDisable(true);
                tf.setPromptText("(no editable)");
            } else {
                tf.setPromptText(col.typeName()); // Mostrar tipo como hint
            }

            inputs.put(name, tf);
            grid.add(label, 0, r);
            grid.add(tf, 1, r);
            r++;
        }

        dialog.getDialogPane().setContent(grid);

        // 7. Habilitar boton OK
        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setDisable(false);

        // 8. Convertir resultado cuando el usuario presiona OK
        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            
            // 9. Recopilar valores de todos los campos editables
            Map<String, Object> values = new LinkedHashMap<>();
            for (ColumnInfo col : columns) {
                String name = col.name();
                if (disabledColumns.contains(name)) continue; // Saltar columnas deshabilitadas
                
                String raw = inputs.get(name).getText();
                Object parsed;
                if (isEmpty(raw) && col.jdbcType() == java.sql.Types.TIMESTAMP_WITH_TIMEZONE) {
                    parsed = OffsetDateTime.now();
                } else if (isEmpty(raw) && col.jdbcType() == java.sql.Types.TIMESTAMP) {
                    parsed = LocalDateTime.now();
                } else {
                    // 10. Parsear el texto al tipo correcto segun JDBC
                    parsed = ValueParser.parse(raw, col.jdbcType());
                }
                values.put(name, parsed);
            }
            return values;
        });

        // 11. Mostrar dialogo y esperar respuesta
        return dialog.showAndWait().orElse(null);
    }

    private static boolean isEmpty(String raw) {
        return raw == null || raw.trim().isEmpty();
    }
}

