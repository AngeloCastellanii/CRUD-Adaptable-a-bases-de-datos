package crud.ui;

import crud.model.ColumnInfo;
import crud.util.ValueParser;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecordDialog {
    private RecordDialog() {}

    public static Map<String, Object> showCreate(List<ColumnInfo> columns, Set<String> disabledColumns) {
        return show("Crear registro", null, columns, disabledColumns);
    }

    public static Map<String, Object> showEdit(Map<String, Object> currentRow, List<ColumnInfo> columns, Set<String> disabledColumns) {
        return show("Editar registro", currentRow, columns, disabledColumns);
    }

    private static Map<String, Object> show(String title,
                                            Map<String, Object> currentRow,
                                            List<ColumnInfo> columns,
                                            Set<String> disabledColumns) {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 20));

        Map<String, TextField> inputs = new LinkedHashMap<>();

        int r = 0;
        for (ColumnInfo col : columns) {
            String name = col.name();
            Label label = new Label(name + ":");
            TextField tf = new TextField();
            tf.setPrefColumnCount(28);

            if (currentRow != null) {
                Object v = currentRow.get(name);
                tf.setText(v == null ? "" : String.valueOf(v));
            }

            if (disabledColumns.contains(name)) {
                tf.setDisable(true);
                tf.setPromptText("(no editable)");
            } else {
                tf.setPromptText(col.typeName());
            }

            inputs.put(name, tf);
            grid.add(label, 0, r);
            grid.add(tf, 1, r);
            r++;
        }

        dialog.getDialogPane().setContent(grid);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setDisable(false);

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            for (ColumnInfo col : columns) {
                String name = col.name();
                if (disabledColumns.contains(name)) continue;
                String raw = inputs.get(name).getText();
                Object parsed = ValueParser.parse(raw, col.jdbcType());
                values.put(name, parsed);
            }
            return values;
        });

        return dialog.showAndWait().orElse(null);
    }
}

