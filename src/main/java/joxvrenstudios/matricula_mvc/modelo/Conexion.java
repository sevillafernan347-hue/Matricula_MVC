package joxvrenstudios.matricula_mvc.modelo;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import org.h2.tools.RunScript;

public final class Conexion {
    private final Properties propiedades = new Properties();
    private final Path archivoLocal;
    private boolean localPreparado;

    public Conexion() {
        String modo = entorno("MATRICULA_MODO", "sqlserver");
        if ("local".equalsIgnoreCase(modo)) {
            String carpeta = entorno("LOCALAPPDATA", System.getProperty("user.home"));
            Path predeterminado = Path.of(carpeta, "MatriculaEscolarMVC", "demostracion");
            archivoLocal = Path.of(entorno("MATRICULA_ARCHIVO_LOCAL", predeterminado.toString()))
                    .toAbsolutePath().normalize();
            if (archivoLocal.getParent() == null || archivoLocal.toString().contains(";")) {
                throw new IllegalArgumentException("La ruta de la base local no es válida.");
            }
            return;
        }
        if (!"sqlserver".equalsIgnoreCase(modo)) {
            throw new IllegalArgumentException("MATRICULA_MODO debe ser local o sqlserver.");
        }
        archivoLocal = null;

        String servidor = entorno("MATRICULA_SERVIDOR", "127.0.0.1");
        String puerto = entorno("MATRICULA_PUERTO", "14333");
        String usuario = entorno("MATRICULA_USUARIO", "");
        String clave = System.getenv("MATRICULA_CLAVE");
        String base = entorno("MATRICULA_BD", "MatriculaEscolarCCS");

        int numeroPuerto;
        try {
            numeroPuerto = Integer.parseInt(puerto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("MATRICULA_PUERTO debe ser un número del 1 al 65535.");
        }
        if (numeroPuerto < 1 || numeroPuerto > 65535) {
            throw new IllegalArgumentException("MATRICULA_PUERTO debe ser un número del 1 al 65535.");
        }
        if (usuario.isEmpty() != (clave == null || clave.isEmpty())) {
            throw new IllegalArgumentException("Define juntos MATRICULA_USUARIO y MATRICULA_CLAVE.");
        }

        propiedades.setProperty("serverName", servidor);
        propiedades.setProperty("portNumber", Integer.toString(numeroPuerto));
        propiedades.setProperty("databaseName", base);
        propiedades.setProperty("applicationName", "Matrícula escolar MVC");
        propiedades.setProperty("encrypt", "true");
        boolean local = "127.0.0.1".equals(servidor) || "::1".equals(servidor);
        boolean confiar = "true".equalsIgnoreCase(entorno("MATRICULA_CONFIAR_CERT_LOCAL", "true"));
        propiedades.setProperty("trustServerCertificate", Boolean.toString(local && confiar));
        propiedades.setProperty("loginTimeout", "5");
        propiedades.setProperty("socketTimeout", "15000");
        propiedades.setProperty("connectRetryCount", "0");
        if (usuario.isEmpty()) {
            propiedades.setProperty("integratedSecurity", "true");
        } else {
            propiedades.setProperty("user", usuario);
            propiedades.setProperty("password", clave);
        }
    }

    public Connection abrir() throws SQLException {
        if (!esLocal()) {
            Connection db = DriverManager.getConnection("jdbc:sqlserver://", (Properties) propiedades.clone());
            try (Statement sentencia = db.createStatement()) {
                sentencia.execute("""
                        SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON;
                        SET ARITHABORT ON; SET CONCAT_NULL_YIELDS_NULL ON;
                        SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;
                        """);
                return db;
            } catch (SQLException error) {
                try {
                    db.close();
                } catch (SQLException errorCierre) {
                    error.addSuppressed(errorCierre);
                }
                throw error;
            }
        }

        prepararLocal();
        return abrirArchivoLocal();
    }

    public boolean esLocal() {
        return archivoLocal != null;
    }

    private Connection abrirArchivoLocal() throws SQLException {
        String ruta = archivoLocal.toString().replace('\\', '/');
        return DriverManager.getConnection(
                "jdbc:h2:file:" + ruta + ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000", "sa", "");
    }

    private synchronized void prepararLocal() throws SQLException {
        if (localPreparado) {
            return;
        }
        try {
            Files.createDirectories(archivoLocal.getParent());
            try (Connection db = abrirArchivoLocal();
                    Statement consulta = db.createStatement()) {
                ejecutarScript(db, "/sql/local-schema.sql");
                boolean existeVersion;
                try (ResultSet filas = consulta.executeQuery("SELECT 1 FROM dbo.VersionLocal WHERE id = 1")) {
                    existeVersion = filas.next();
                }
                if (!existeVersion) {
                    db.setAutoCommit(false);
                    try {
                        ejecutarScript(db, "/sql/local-datos-prueba.sql");
                        consulta.executeUpdate("INSERT INTO dbo.VersionLocal (id) VALUES (1)");
                        db.commit();
                    } catch (IOException | SQLException error) {
                        try {
                            db.rollback();
                        } catch (SQLException errorRollback) {
                            error.addSuppressed(errorRollback);
                        }
                        throw error;
                    }
                }
            }
            localPreparado = true;
        } catch (IOException error) {
            throw new SQLException("No se pudo preparar el archivo de la base local.", "58030", error);
        }
    }

    private void ejecutarScript(Connection db, String recurso) throws IOException, SQLException {
        try (InputStream entrada = Conexion.class.getResourceAsStream(recurso)) {
            if (entrada == null) {
                throw new IOException("Falta el recurso " + recurso);
            }
            try (InputStreamReader texto = new InputStreamReader(entrada, StandardCharsets.UTF_8)) {
                RunScript.execute(db, texto);
            }
        }
    }

    void enTransaccion(Operacion operacion) throws SQLException {
        try (Connection conexion = abrir()) {
            conexion.setAutoCommit(false);
            try {
                operacion.ejecutar(conexion);
                conexion.commit();
            } catch (SQLException | RuntimeException error) {
                try {
                    conexion.rollback();
                } catch (SQLException errorRollback) {
                    error.addSuppressed(errorRollback);
                }
                throw error;
            }
        }
    }

    @FunctionalInterface
    interface Operacion {
        void ejecutar(Connection conexion) throws SQLException;
    }

    private static String entorno(String nombre, String valorPredeterminado) {
        String valor = System.getenv(nombre);
        return valor == null || valor.isBlank() ? valorPredeterminado : valor.strip();
    }
}
