package crud.ui;

import crud.db.DbConfig;
import crud.model.ColumnInfo;
import crud.util.Alerts;
import crud.util.SqlUtil;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

import java.sql.*;
import java.util.*;

public class CrudView extends BorderPane {
    private final Stage stage;
    private final Connection conn;
    private final DbConfig cfg;

    private final Label dbLabel = new Label();
    private final Label tableLabel = new Label();
    private final TextField searchField = new TextField();
    private final Button refreshBtn = new Button("Refrescar");
    private final Button createBtn = new Button("Crear");
    private final Button backBtn = new Button("Cambiar conexión");

    private final TableView<Map<String, Object>> tableView = new TableView<>();
    private final ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();

    private List<ColumnInfo> columns = List.of();
    private List<String> primaryKeys = List.of();

    public CrudView(Stage stage, Connection conn, DbConfig cfg) {
        this.stage = stage;
        this.conn = conn;
        this.cfg = cfg;
        build();
        loadMetadata();
        refresh();
    }

    private void build() {
        dbLabel.setText("Base de datos: " + cfg.database());
        tableLabel.setText("Tabla: " + cfg.table());
        dbLabel.setStyle("-fx-font-weight: bold;");
        tableLabel.setStyle("-fx-font-weight: bold;");

        searchField.setPromptText("Búsqueda rápida (contiene)");
        searchField.textProperty().addListener((obs, oldV, newV) -> refresh());

        refreshBtn.setOnAction(e -> refresh());
        createBtn.setOnAction(e -> onCreate());
        backBtn.setOnAction(e -> onBack());

        HBox left = new HBox(12, dbLabel, tableLabel);
        left.setAlignment(Pos.CENTER_LEFT);

        HBox right = new HBox(10, searchField, refreshBtn, createBtn, backBtn);
        right.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setMaxWidth(260);

        HBox top = new HBox(12, left, right);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(12));

        tableView.setItems(rows);
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        setTop(top);
        setCenter(tableView);
        setPadding(new Insets(10));
    }

    private void onBack() {
        try {
            conn.close();
        } catch (Exception ignored) {}
        stage.getScene().setRoot(new ConnectionView(stage));
    }

    private void loadMetadata() {
        try {
            String schema = null;
            String table = cfg.table().trim();
            if (table.contains(".")) {
                String[] parts = table.split("\\.");
                if (parts.length == 2) {
                    schema = parts[0].replace("\"", "").trim();
                    table = parts[1].replace("\"", "").trim();
                }
            } else {
                table = table.replace("\"", "").trim();
            }

            DatabaseMetaData md = conn.getMetaData();

            // columnas
            List<ColumnInfo> cols = new ArrayList<>();
            try (ResultSet rs = md.getColumns(null, schema, table, null)) {
                while (rs.next()) {
                    String name = rs.getString("COLUMN_NAME");
                    int jdbcType = rs.getInt("DATA_TYPE");
                    String typeName = rs.getString("TYPE_NAME");
                    boolean nullable = "YES".equalsIgnoreCase(rs.getString("IS_NULLABLE"));
                    boolean autoInc = "YES".equalsIgnoreCase(rs.getString("IS_AUTOINCREMENT"));
                    cols.add(new ColumnInfo(name, jdbcType, typeName, nullable, autoInc));
                }
            }
            this.columns = cols;

            // primary keys
            LinkedHashSet<String> pk = new LinkedHashSet<>();
            try (ResultSet rs = md.getPrimaryKeys(null, schema, table)) {
                while (rs.next()) {
                    pk.add(rs.getString("COLUMN_NAME"));
                }
            }
            this.primaryKeys = pk.stream().toList();

            buildColumns();
        } catch (Exception ex) {
            Alerts.error("Error", "No se pudo leer metadata de la tabla", ex);
        }
    }

    private void buildColumns() {
        tableView.getColumns().clear();

        for (ColumnInfo col : columns) {
            TableColumn<Map<String, Object>, Object> tc = new TableColumn<>(col.name());
            tc.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().get(col.name())));
            tableView.getColumns().add(tc);
        }

        TableColumn<Map<String, Object>, Void> actions = new TableColumn<>("Acciones");
        actions.setMinWidth(140);
        actions.setMaxWidth(180);
        actions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("✎");
            private final Button del = new Button("X");
            private final HBox box = new HBox(8, edit, del);

            {
                box.setAlignment(Pos.CENTER);
                edit.setOnAction(e -> {
                    Map<String, Object> row = getTableView().getItems().get(getIndex());
                    onEdit(row);
                });
                del.setOnAction(e -> {
                    Map<String, Object> row = getTableView().getItems().get(getIndex());
                    onDelete(row);
                });
                edit.setTooltip(new Tooltip("Editar"));
                del.setTooltip(new Tooltip("Eliminar"));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        tableView.getColumns().add(actions);
    }

    private void refresh() {
        rows.clear();

        String qTable;
        try {
            qTable = SqlUtil.quoteQualifiedTable(cfg.table());
        } catch (Exception ex) {
            Alerts.error("Tabla inválida", "Revisa el nombre de la tabla", ex);
            return;
        }

        String search = searchField.getText() == null ? "" : searchField.getText().trim();
        String sql;
        List<String> searchCols = columns.stream()
                .filter(c -> isTextType(c.jdbcType()))
                .map(ColumnInfo::name)
                .toList();

        if (!search.isEmpty() && !searchCols.isEmpty()) {
            String where = searchCols.stream()
                    .map(c -> SqlUtil.quoteIdent(c) + " ILIKE ?")
                    .reduce((a, b) -> a + " OR " + b)
                    .orElse("");
            sql = "SELECT * FROM " + qTable + " WHERE " + where;
        } else {
            sql = "SELECT * FROM " + qTable;
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!search.isEmpty() && !searchCols.isEmpty()) {
                for (int i = 0; i < searchCols.size(); i++) {
                    ps.setString(i + 1, "%" + search + "%");
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData rmd = rs.getMetaData();
                int cc = rmd.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= cc; i++) {
                        String label = rmd.getColumnLabel(i);
                        row.put(label, rs.getObject(i));
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo cargar la tabla", ex);
        }
    }

    private void onCreate() {
        Set<String> disabled = new HashSet<>();
        for (ColumnInfo c : columns) {
            if (c.autoIncrement()) disabled.add(c.name());
        }

        Map<String, Object> values = RecordDialog.showCreate(columns, disabled);
        if (values == null) return;

        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());

        List<String> cols = new ArrayList<>(values.keySet());
        if (cols.isEmpty()) {
            Alerts.info("Sin columnas", "No hay columnas editables para insertar", null);
            return;
        }

        String colList = String.join(", ", cols.stream().map(SqlUtil::quoteIdent).toList());
        String placeholders = String.join(", ", Collections.nCopies(cols.size(), "?"));
        String sql = "INSERT INTO " + qTable + " (" + colList + ") VALUES (" + placeholders + ")";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < cols.size(); i++) {
                ps.setObject(i + 1, values.get(cols.get(i)));
            }
            ps.executeUpdate();
            refresh();
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo insertar el registro", ex);
        }
    }

    private void onEdit(Map<String, Object> row) {
        Set<String> disabled = new HashSet<>();
        for (ColumnInfo c : columns) {
            if (c.autoIncrement()) disabled.add(c.name());
        }
        disabled.addAll(primaryKeys); // no editamos PK para simplificar

        Map<String, Object> values = RecordDialog.showEdit(row, columns, disabled);
        if (values == null) return;

        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());

        // columnas a actualizar: las que el usuario pudo editar
        List<String> setCols = new ArrayList<>(values.keySet());
        if (setCols.isEmpty()) return;

        String setClause = setCols.stream()
                .map(c -> SqlUtil.quoteIdent(c) + " = ?")
                .reduce((a, b) -> a + ", " + b)
                .orElseThrow();

        Where where = buildWhere(row);
        String sql = "UPDATE " + qTable + " SET " + setClause + " WHERE " + where.sql;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (String c : setCols) {
                ps.setObject(idx++, values.get(c));
            }
            for (Object v : where.params) {
                ps.setObject(idx++, v);
            }

            int updated = ps.executeUpdate();
            if (updated == 0) {
                Alerts.info("Aviso", "No se actualizó ningún registro", "Puede que la fila haya cambiado o no tenga clave primaria.");
            }
            refresh();
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo actualizar el registro", ex);
        }
    }

    private void onDelete(Map<String, Object> row) {
        boolean ok = Alerts.confirm("Confirmar eliminación", "¿Eliminar este registro?",
                "Esta acción no se puede deshacer.");
        if (!ok) return;

        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());
        Where where = buildWhere(row);
        String sql = "DELETE FROM " + qTable + " WHERE " + where.sql;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Object v : where.params) {
                ps.setObject(idx++, v);
            }
            int deleted = ps.executeUpdate();
            if (deleted == 0) {
                Alerts.info("Aviso", "No se eliminó ningún registro", "Puede que la fila haya cambiado o no tenga clave primaria.");
            }
            refresh();
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo eliminar el registro", ex);
        }
    }

    private Where buildWhere(Map<String, Object> row) {
        // Si hay PK, la usamos. Si no, usamos todas las columnas con comparación null-safe.
        List<String> whereCols = !primaryKeys.isEmpty() ? primaryKeys : columns.stream().map(ColumnInfo::name).toList();

        List<Object> params = new ArrayList<>();
        String sql = whereCols.stream().map(c -> {
            params.add(row.get(c));
            // IS NOT DISTINCT FROM es comparación null-safe en PostgreSQL
            return SqlUtil.quoteIdent(c) + " IS NOT DISTINCT FROM ?";
        }).reduce((a, b) -> a + " AND " + b).orElse("1=0");

        return new Where(sql, params);
    }

    private static boolean isTextType(int jdbcType) {
        return jdbcType == Types.VARCHAR
                || jdbcType == Types.CHAR
                || jdbcType == Types.LONGVARCHAR
                || jdbcType == Types.NVARCHAR
                || jdbcType == Types.NCHAR
                || jdbcType == Types.LONGNVARCHAR;
    }

    private record Where(String sql, List<Object> params) {}
}

