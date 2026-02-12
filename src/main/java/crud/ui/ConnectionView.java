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
        Label title = new Label("Conexión a Base de Datos");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));

        int r = 0;
        form.add(new Label("Host:"), 0, r);
        form.add(host, 1, r++);

        form.add(new Label("Puerto:"), 0, r);
        form.add(port, 1, r++);

        form.add(new Label("Base de datos:"), 0, r);
        form.add(database, 1, r++);

        form.add(new Label("Usuario:"), 0, r);
        form.add(user, 1, r++);

        form.add(new Label("Contraseña:"), 0, r);
        form.add(password, 1, r++);

        form.add(new Label("Tabla:"), 0, r);
        tableCombo.setEditable(true);
        tableCombo.setPromptText("Escribe o elige una tabla");
        tableCombo.setPrefWidth(280);
        HBox tableRow = new HBox(8, tableCombo, loadTablesBtn);
        tableRow.setAlignment(Pos.CENTER_LEFT);
        form.add(tableRow, 1, r++);

        host.setPrefColumnCount(25);
        database.setPrefColumnCount(25);
        user.setPrefColumnCount(25);

        loadTablesBtn.setOnAction(e -> onLoadTables());
        connectBtn.setDefaultButton(true);
        connectBtn.setOnAction(e -> onConnect());

        HBox actions = new HBox(10, loadTablesBtn, connectBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPadding(new Insets(0, 20, 20, 20));

        BorderPane.setMargin(title, new Insets(20, 20, 0, 20));
        setTop(title);
        setCenter(form);
        setBottom(actions);
    }

    private void onLoadTables() {
        DbConfig cfg;
        try {
            int p = Integer.parseInt(port.getText().trim());
            cfg = new DbConfig(
                    host.getText().trim(),
                    p,
                    database.getText().trim(),
                    user.getText().trim(),
                    password.getText(),
                    ""
            );
        } catch (Exception ex) {
            Alerts.error("Datos inválidos", "Revisa host, puerto, base de datos y usuario", ex);
            return;
        }

        loadTablesBtn.setDisable(true);
        try (Connection conn = DbConnection.open(cfg)) {
            DatabaseMetaData meta = conn.getMetaData();
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String schema = rs.getString("TABLE_SCHEM");
                    String name = rs.getString("TABLE_NAME");
                    if (schema != null && !schema.isEmpty())
                        tables.add(schema + "." + name);
                    else
                        tables.add(name);
                }
            }
            tableCombo.setItems(FXCollections.observableArrayList(tables));
            if (!tables.isEmpty()) {
                tableCombo.getSelectionModel().selectFirst();
            }
            Alerts.info("Tablas cargadas", "Se encontraron " + tables.size() + " tabla(s).", "Elige una en la lista o escribe el nombre.");
        } catch (Exception ex) {
            Alerts.error("Error", "No se pudo conectar o listar las tablas", ex);
        } finally {
            loadTablesBtn.setDisable(false);
        }
    }

    private String getSelectedTable() {
        String v = tableCombo.getSelectionModel().getSelectedItem();
        if (v != null && !v.isBlank()) return v.trim();
        return tableCombo.getEditor().getText().trim();
    }

    private void onConnect() {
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
            Alerts.error("Datos inválidos", "Revisa los campos de conexión", ex);
            return;
        }

        connectBtn.setDisable(true);
        try {
            Connection conn = DbConnection.open(cfg);
            var crudView = new CrudView(stage, conn, cfg);
            stage.getScene().setRoot(crudView);
        } catch (Exception ex) {
            Alerts.error("Error de conexión", "No se pudo conectar a PostgreSQL", ex);
        } finally {
            connectBtn.setDisable(false);
        }
    }
}

