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

/**
 * Pantalla principal CRUD para mostrar y editar datos de una tabla.
 * Permite crear, leer, actualizar y eliminar registros de forma dinamica.
 */
public class CrudView extends BorderPane {
    private final Stage stage;
    private final Connection conn;
    private final DbConfig cfg;

    private final Label dbLabel = new Label();
    private final Label tableLabel = new Label();
    private final TextField searchField = new TextField();
    private final Button refreshBtn = new Button("Refrescar");
    private final Button createBtn = new Button("Crear");
    private final Button backBtn = new Button("Cambiar conexion");

    private final TableView<Map<String, Object>> tableView = new TableView<>();
    private final ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();

    private List<ColumnInfo> columns = List.of();
    private List<String> primaryKeys = List.of();

    /**
     * Constructor: inicializa la pantalla CRUD.
     * Construye la interfaz, carga metadata de la tabla y muestra los datos.
     */
    public CrudView(Stage stage, Connection conn, DbConfig cfg) {
        this.stage = stage;
        this.conn = conn;
        this.cfg = cfg;
        build();
        loadMetadata();
        refresh();
    }

    /**
     * Construye la interfaz de la pantalla CRUD.
     * Crea etiquetas, campo de busqueda, botones y tabla de datos.
     */
    private void build() {
        // 1. Configurar etiquetas con nombre de BD y tabla
        dbLabel.setText("Base de datos: " + cfg.database());
        tableLabel.setText("Tabla: " + cfg.table());
        dbLabel.setStyle("-fx-font-weight: bold;");
        tableLabel.setStyle("-fx-font-weight: bold;");

        // 2. Configurar campo de busqueda con listener para filtrar en tiempo real
        searchField.setPromptText("Busqueda rapida (contiene)");
        searchField.textProperty().addListener((obs, oldV, newV) -> refresh());

        // 3. Configurar acciones de los botones
        refreshBtn.setOnAction(e -> refresh());
        createBtn.setOnAction(e -> onCreate());
        backBtn.setOnAction(e -> onBack());

        // 4. Crear layout superior: izquierda (BD/Tabla) y derecha (busqueda/botones)
        HBox left = new HBox(12, dbLabel, tableLabel);
        left.setAlignment(Pos.CENTER_LEFT);

        HBox right = new HBox(10, searchField, refreshBtn, createBtn, backBtn);
        right.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setMaxWidth(260);

        HBox top = new HBox(12, left, right);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(12));

        // 5. Configurar tabla con lista observable de filas
        tableView.setItems(rows);
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // 6. Agregar componentes al BorderPane
        setTop(top);
        setCenter(tableView);
        setPadding(new Insets(10));
    }

    /**
     * Vuelve a la pantalla de conexion.
     * Cierra la conexion actual y restaura ConnectionView.
     */
    private void onBack() {
        // 1. Cerrar conexion a la base de datos
        try {
            conn.close();
        } catch (Exception ignored) {}
        
        // 2. Cambiar a pantalla de conexion
        stage.getScene().setRoot(new ConnectionView(stage));
    }

    /**
     * Carga metadata de la tabla: columnas y claves primarias.
     * Usa DatabaseMetaData para obtener informacion dinamica de la estructura.
     */
    private void loadMetadata() {
        try {
            // 1. Extraer esquema y nombre de tabla (puede ser "schema.tabla" o solo "tabla")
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

            // 2. Obtener claves primarias (para UPDATE y DELETE)
            LinkedHashSet<String> pk = new LinkedHashSet<>();
            try (ResultSet rs = md.getPrimaryKeys(null, schema, table)) {
                while (rs.next()) {
                    pk.add(rs.getString("COLUMN_NAME"));
                }
            }
            this.primaryKeys = pk.stream().toList();

            // 3. Obtener informacion de todas las columnas
            List<ColumnInfo> cols = new ArrayList<>();
            try (ResultSet rs = md.getColumns(null, schema, table, null)) {
                while (rs.next()) {
                    String name = rs.getString("COLUMN_NAME");
                    int jdbcType = rs.getInt("DATA_TYPE");
                    String typeName = rs.getString("TYPE_NAME");
                    boolean nullable = "YES".equalsIgnoreCase(rs.getString("IS_NULLABLE"));
                    boolean autoInc = "YES".equalsIgnoreCase(rs.getString("IS_AUTOINCREMENT"));
                    boolean isPk = pk.contains(name);
                    cols.add(new ColumnInfo(name, jdbcType, typeName, nullable, autoInc, isPk));
                }
            }
            this.columns = cols;

            // 4. Construir columnas de la tabla visual
            buildColumns();
        } catch (Exception ex) {
            Alerts.error("Error", "No se pudo leer metadata de la tabla", ex);
        }
    }

    /**
     * Construye las columnas de la tabla visual de forma dinamica.
     * Crea una columna por cada campo de la tabla mas una columna de acciones.
     */
    private void buildColumns() {
        // 1. Limpiar columnas existentes
        tableView.getColumns().clear();

        // 2. Crear columna por cada campo de la tabla
        for (ColumnInfo col : columns) {
            String header = col.primaryKey() ? col.name() + " (PK)" : col.name();
            TableColumn<Map<String, Object>, Object> tc = new TableColumn<>(header);
            tc.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().get(col.name())));
            tableView.getColumns().add(tc);
        }

        // 3. Crear columna de acciones con botones Editar y Eliminar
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

    /**
     * Recarga los datos de la tabla desde la base de datos.
     * Aplica filtro de busqueda si hay texto en el campo de busqueda.
     */
    private void refresh() {
        // 1. Limpiar filas actuales
        rows.clear();

        // 2. Citar nombre de tabla de forma segura
        String qTable;
        try {
            qTable = SqlUtil.quoteQualifiedTable(cfg.table());
        } catch (Exception ex) {
            Alerts.error("Tabla invalida", "Revisa el nombre de la tabla", ex);
            return;
        }

        // 3. Obtener texto de busqueda y filtrar solo columnas de tipo texto
        String search = searchField.getText() == null ? "" : searchField.getText().trim();
        String sql;
        List<String> searchCols = columns.stream()
                .filter(c -> isTextType(c.jdbcType()))
                .map(ColumnInfo::name)
                .toList();

        // 4. Construir SQL con WHERE si hay busqueda, sino SELECT simple
        if (!search.isEmpty() && !searchCols.isEmpty()) {
            String where = searchCols.stream()
                    .map(c -> SqlUtil.quoteIdent(c) + " ILIKE ?")
                    .reduce((a, b) -> a + " OR " + b)
                    .orElse("");
            sql = "SELECT * FROM " + qTable + " WHERE " + where;
        } else {
            sql = "SELECT * FROM " + qTable;
        }

        // 5. Ejecutar consulta y llenar la tabla visual
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // 6. Asignar parametros de busqueda si hay filtro
            if (!search.isEmpty() && !searchCols.isEmpty()) {
                for (int i = 0; i < searchCols.size(); i++) {
                    ps.setString(i + 1, "%" + search + "%");
                }
            }

            // 7. Procesar resultados y crear Map por cada fila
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

    /**
     * Crea un nuevo registro en la tabla.
     * Muestra dialogo para ingresar datos y ejecuta INSERT.
     */
    private void onCreate() {
        // 1. Deshabilitar columnas auto-increment (se generan automaticamente)
        Set<String> disabled = new HashSet<>();
        for (ColumnInfo c : columns) {
            if (c.autoIncrement()) disabled.add(c.name());
        }

        // 2. Mostrar dialogo para crear registro
        Map<String, Object> values = RecordDialog.showCreate(columns, disabled);
        if (values == null) return; // Usuario cancelo

        // 3. Citar nombre de tabla de forma segura
        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());

        // 4. Construir lista de columnas y placeholders para INSERT
        List<String> cols = new ArrayList<>(values.keySet());
        if (cols.isEmpty()) {
            Alerts.info("Sin columnas", "No hay columnas editables para insertar", null);
            return;
        }

        String colList = String.join(", ", cols.stream().map(SqlUtil::quoteIdent).toList());
        String placeholders = String.join(", ", Collections.nCopies(cols.size(), "?"));
        String sql = "INSERT INTO " + qTable + " (" + colList + ") VALUES (" + placeholders + ")";

        // 5. Ejecutar INSERT con los valores ingresados
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < cols.size(); i++) {
                ps.setObject(i + 1, values.get(cols.get(i)));
            }
            ps.executeUpdate();
            refresh(); // 6. Recargar tabla para mostrar el nuevo registro
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo insertar el registro", ex);
        }
    }

    /**
     * Edita un registro existente.
     * Muestra dialogo con valores actuales y ejecuta UPDATE usando clave primaria.
     */
    private void onEdit(Map<String, Object> row) {
        // 1. Deshabilitar columnas auto-increment y clave primaria (no se editan)
        Set<String> disabled = new HashSet<>();
        for (ColumnInfo c : columns) {
            if (c.autoIncrement()) disabled.add(c.name());
        }
        disabled.addAll(primaryKeys); // no editamos PK para simplificar

        // 2. Mostrar dialogo para editar con valores actuales
        Map<String, Object> values = RecordDialog.showEdit(row, columns, disabled);
        if (values == null) return; // Usuario cancelo

        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());

        // 3. Construir clausula SET con columnas a actualizar
        List<String> setCols = new ArrayList<>(values.keySet());
        if (setCols.isEmpty()) return;

        String setClause = setCols.stream()
                .map(c -> SqlUtil.quoteIdent(c) + " = ?")
                .reduce((a, b) -> a + ", " + b)
                .orElseThrow();

        // 4. Construir WHERE usando clave primaria o todas las columnas
        Where where = buildWhere(row);
        String sql = "UPDATE " + qTable + " SET " + setClause + " WHERE " + where.sql;

        // 5. Ejecutar UPDATE con valores nuevos y condiciones WHERE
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
                Alerts.info("Aviso", "No se actualizo ningun registro", "Puede que la fila haya cambiado o no tenga clave primaria.");
            }
            refresh(); // 6. Recargar tabla para mostrar cambios
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo actualizar el registro", ex);
        }
    }

    /**
     * Elimina un registro de la tabla.
     * Pide confirmacion y ejecuta DELETE usando clave primaria.
     */
    private void onDelete(Map<String, Object> row) {
        // 1. Pedir confirmacion al usuario
        boolean ok = Alerts.confirm("Confirmar eliminacion", "¿Eliminar este registro?",
                "Esta accion no se puede deshacer.");
        if (!ok) return;

        // 2. Citar nombre de tabla y construir WHERE
        String qTable = SqlUtil.quoteQualifiedTable(cfg.table());
        Where where = buildWhere(row);
        String sql = "DELETE FROM " + qTable + " WHERE " + where.sql;

        // 3. Ejecutar DELETE con condiciones WHERE
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Object v : where.params) {
                ps.setObject(idx++, v);
            }
            int deleted = ps.executeUpdate();
            if (deleted == 0) {
                Alerts.info("Aviso", "No se elimino ningun registro", "Puede que la fila haya cambiado o no tenga clave primaria.");
            }
            refresh(); // 4. Recargar tabla para reflejar eliminacion
        } catch (SQLException ex) {
            Alerts.error("Error", "No se pudo eliminar el registro", ex);
        }
    }

    /**
     * Construye clausula WHERE para identificar una fila unica.
     * Usa clave primaria si existe, sino todas las columnas con comparacion null-safe.
     */
    private Where buildWhere(Map<String, Object> row) {
        // 1. Elegir columnas para WHERE: PK si existe, sino todas las columnas
        List<String> whereCols = !primaryKeys.isEmpty() ? primaryKeys : columns.stream().map(ColumnInfo::name).toList();

        // 2. Construir SQL con comparacion null-safe (IS NOT DISTINCT FROM)
        List<Object> params = new ArrayList<>();
        String sql = whereCols.stream().map(c -> {
            params.add(row.get(c));
            // IS NOT DISTINCT FROM es comparacion null-safe en PostgreSQL
            return SqlUtil.quoteIdent(c) + " IS NOT DISTINCT FROM ?";
        }).reduce((a, b) -> a + " AND " + b).orElse("1=0");

        return new Where(sql, params);
    }

    /**
     * Verifica si un tipo JDBC es de texto (para filtros de busqueda).
     */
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

