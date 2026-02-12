# CRUD Gráfico - Programación Visual

Aplicación de escritorio en Java con JavaFX para hacer operaciones CRUD sobre tablas de una base de datos PostgreSQL. Funciona con cualquier base de datos y cualquier tabla: al iniciar se piden los datos de conexión y el nombre de la tabla.

## Requisitos

- Java 25
- Maven
- PostgreSQL

## Cómo ejecutar

```bash
mvn clean compile exec:java
```

(O desde tu IDE: ejecutar la clase principal.)

## Uso

1. Al abrir la aplicación, ingresar host, puerto, nombre de la base de datos, usuario, contraseña y nombre de la tabla.
2. Pulsar Conectar. Si la conexión es correcta, se abre la pantalla principal con los datos de la tabla.
3. Desde ahí se pueden crear, editar y eliminar registros.

## Base de datos de ejemplo

Se puede usar la base de datos **stravagante** (relojería) en PostgreSQL o cualquier otra base y tabla.
