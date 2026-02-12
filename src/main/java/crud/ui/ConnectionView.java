package crud.ui;

import crud.db.DbConfig;
import crud.db.DbConnection;
import crud.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ConnectionView extends BorderPane {
    private final Stage stage;

    private final TextField host = new TextField("localhost");
    private final TextField port = new TextField("5432");
    private final TextField database = new TextField("stravagante");
    private final TextField user = new TextField("postgres");
    private final PasswordField password = new PasswordField();
    private final ComboBox<String> tableCombo = new ComboBox<>();

    private final Button loadTablesBtn = new Button("Cargar tablas");
    private final Button connectBtn = new Button("Conectar");

    public ConnectionView(Stage stage) {
        this.stage = stage;
        build();
    }

    private void build() {
        // 1. Crear titulo de la pantalla
        Label title = new Label("Conexion a Base de Datos");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // 2. Crear grid para el formulario con espaciado
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));

        // 3. Agregar campos del formulario uno por uno
        int r = 0;
        form.add(new Label("Host:"), 0, r);
        form.add(host, 1, r++);

        form.add(new Label("Puerto:"), 0, r);
        form.add(port, 1, r++);

        form.add(new Label("Base de datos:"), 0, r);
        form.add(database, 1, r++);

        form.add(new Label("Usuario:"), 0, r);
        form.add(user, 1, r++);

        form.add(new Label("Contrasena:"), 0, r);
        form.add(password, 1, r++);

        // 4. Campo de tabla: ComboBox editable con boton para cargar tablas
        form.add(new Label("Tabla:"), 0, r);
        tableCombo.setEditable(true);
        tableCombo.setPromptText("Escribe o elige una tabla");
        tableCombo.setPrefWidth(280);
        HBox tableRow = new HBox(8, tableCombo, loadTablesBtn);
        tableRow.setAlignment(Pos.CENTER_LEFT);
        form.add(tableRow, 1, r++);

        // 5. Configurar ancho de los campos de texto
        host.setPrefColumnCount(25);
        database.setPrefColumnCount(25);
        user.setPrefColumnCount(25);

        // 6. Conectar eventos de los botones
        loadTablesBtn.setOnAction(e -> onLoadTables());
        connectBtn.setDefaultButton(true);
        connectBtn.setOnAction(e -> onConnect());

        // 7. Crear barra de acciones con los botones
        HBox actions = new HBox(10, loadTablesBtn, connectBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPadding(new Insets(0, 20, 20, 20));

        // 8. Organizar la pantalla: titulo arriba, formulario en el centro, botones abajo
        BorderPane.setMargin(title, new Insets(20, 20, 0, 20));
        setTop(title);
        setCenter(form);
        setBottom(actions);
    }

    private void onLoadTables() {
        // 1. Construir DbConfig con los datos del formulario (sin tabla todavia)
        DbConfig cfg;
        try {
            int p = Integer.parseInt(port.getText().trim());
            cfg = new DbConfig(
                    host.getText().trim(),
                    p,
                    database.getText().trim(),
                    user.getText().trim(),
                    password.getText(),
                    ""  // tabla vacia porque solo queremos conectar para leer metadata
            );
        } catch (Exception ex) {
            Alerts.error("Datos invalidos", "Revisa host, puerto, base de datos y usuario", ex);
            return;
        }

        // 2. Deshabilitar boton mientras se carga
        loadTablesBtn.setDisable(true);
        
        // 3. Abrir conexion temporal (try-with-resources la cierra automaticamente)
        try (Connection conn = DbConnection.open(cfg)) {
            // 4. Obtener metadata de la base de datos
            DatabaseMetaData meta = conn.getMetaData();
            List<String> tables = new ArrayList<>();
            
            // 5. Pedir todas las tablas usando getTables()
            // parametros: catalog=null, schema=null, tablePattern="%", types=["TABLE"]
            try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String schema = rs.getString("TABLE_SCHEM");  // esquema (ej: "public")
                    String name = rs.getString("TABLE_NAME");     // nombre de la tabla
                    
                    // 6. Formatear como "schema.tabla" o solo "tabla"
                    if (schema != null && !schema.isEmpty())
                        tables.add(schema + "." + name);
                    else
                        tables.add(name);
                }
            }
            
            // 7. Llenar el ComboBox con la lista de tablas
            tableCombo.setItems(FXCollections.observableArrayList(tables));
            
            // 8. Seleccionar automaticamente la primera tabla (opcional)
            if (!tables.isEmpty()) {
                tableCombo.getSelectionModel().selectFirst();
            }
            
            // 9. Mostrar mensaje informativo
            Alerts.info("Tablas cargadas", "Se encontraron " + tables.size() + " tabla(s).", "Elige una en la lista o escribe el nombre.");
        } catch (Exception ex) {
            Alerts.error("Error", "No se pudo conectar o listar las tablas", ex);
        } finally {
            // 10. Rehabilitar boton siempre, aunque haya error
            loadTablesBtn.setDisable(false);
        }
    }

    // Obtener la tabla seleccionada del ComboBox o escrita por el usuario
    private String getSelectedTable() {
        // 1. Intentar obtener la tabla seleccionada del ComboBox
        String v = tableCombo.getSelectionModel().getSelectedItem();
        if (v != null && !v.isBlank()) return v.trim();
        
        // 2. Si no hay seleccion, tomar lo que escribio el usuario en el campo de texto
        return tableCombo.getEditor().getText().trim();
    }

    private void onConnect() {
        // 1. Validar y construir la configuracion de conexion
        DbConfig cfg;
        try {
            int p = Integer.parseInt(port.getText().trim());
            String t = getSelectedTable();
            if (t.isEmpty()) throw new IllegalArgumentException("Elige una tabla de la lista o escribe su nombre.");
            cfg = new DbConfig(
                    host.getText().trim(),
                    p,
                    database.getText().trim(),
                    user.getText().trim(),
                    password.getText(),
                    t
            );
        } catch (Exception ex) {
            Alerts.error("Datos invalidos", "Revisa los campos de conexion", ex);
            return;
        }

        // 2. Deshabilitar boton mientras se conecta
        connectBtn.setDisable(true);
        try {
            // 3. Abrir conexion a la base de datos
            Connection conn = DbConnection.open(cfg);
            
            // 4. Crear la pantalla principal CRUD y cambiar la raiz de la escena
            var crudView = new CrudView(stage, conn, cfg);
            stage.getScene().setRoot(crudView);
        } catch (Exception ex) {
            Alerts.error("Error de conexion", "No se pudo conectar a PostgreSQL", ex);
        } finally {
            // 5. Rehabilitar boton siempre, aunque haya error
            connectBtn.setDisable(false);
        }
    }
}

