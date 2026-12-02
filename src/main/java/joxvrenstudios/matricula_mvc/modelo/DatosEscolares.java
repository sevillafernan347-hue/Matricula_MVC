package joxvrenstudios.matricula_mvc.modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class DatosEscolares {
    public enum Catalogo {
        GRADOS, JORNADAS, PERIODOS, MAESTROS, ASIGNATURAS, ALUMNOS, RESPONSABLES, SECCIONES, SECCIONES_ABIERTAS
    }

    public record Opcion(int id, String texto) {
        @Override
        public String toString() {
            return texto;
        }
    }

    private static final String SECCIONES = """
            SELECT s.id, CONCAT(p.nombre, ' / ', g.nombre, ' / ', s.nombre, ' / ', j.nombre,
                   CASE WHEN p.abierto = CAST(0 AS bit) THEN ' (cerrado)' ELSE '' END)
            FROM dbo.Seccion s
            JOIN dbo.Periodo p ON p.id = s.periodo_id
            JOIN dbo.Grado g ON g.id = s.grado_id
            JOIN dbo.Jornada j ON j.id = s.jornada_id
            """;

    private final Conexion conexion;

    public DatosEscolares(Conexion conexion) {
        this.conexion = conexion;
    }

    public void crearGrado(String nombre) throws SQLException {
        ejecutar("INSERT INTO dbo.Grado (nombre) VALUES (?)", texto(nombre, "grado", 40));
    }

    public void crearJornada(String nombre) throws SQLException {
        ejecutar("INSERT INTO dbo.Jornada (nombre) VALUES (?)", texto(nombre, "jornada", 40));
    }

    public void crearPeriodo(String nombre) throws SQLException {
        ejecutar("INSERT INTO dbo.Periodo (nombre, abierto) VALUES (?, 1)", texto(nombre, "período", 40));
    }

    public void cambiarEstadoPeriodo(int periodo, boolean abierto) throws SQLException {
        validarId(periodo, "período");
        if (ejecutar("UPDATE dbo.Periodo SET abierto = ? WHERE id = ?", abierto, periodo) == 0) {
            throw new IllegalArgumentException("El período seleccionado ya no existe.");
        }
    }

    public void crearMaestro(String nombre, String especialidad) throws SQLException {
        ejecutar("INSERT INTO dbo.Maestro (nombre, especialidad) VALUES (?, ?)",
                texto(nombre, "nombre del maestro", 100), texto(especialidad, "especialidad", 80));
    }

    public void crearAsignatura(String nombre) throws SQLException {
        ejecutar("INSERT INTO dbo.Asignatura (nombre) VALUES (?)", texto(nombre, "asignatura", 80));
    }

    public void crearSeccion(int grado, int jornada, int periodo, int maestro, String nombre, int cupo)
            throws SQLException {
        validarId(grado, "grado");
        validarId(jornada, "jornada");
        validarId(periodo, "período");
        validarId(maestro, "maestro responsable");
        if (cupo <= 0) {
            throw new IllegalArgumentException("El cupo debe ser mayor que cero.");
        }
        ejecutar("""
                INSERT INTO dbo.Seccion (grado_id, jornada_id, periodo_id, maestro_id, nombre, cupo)
                VALUES (?, ?, ?, ?, ?, ?)
                """, grado, jornada, periodo, maestro, texto(nombre, "sección", 30), cupo);
    }

    public void asignar(int seccion, int asignatura, int maestro) throws SQLException {
        validarId(seccion, "sección");
        validarId(asignatura, "asignatura");
        validarId(maestro, "maestro");
        conexion.enTransaccion(cn -> {
            bloquearFila(cn, "Seccion", seccion, "La sección seleccionada ya no existe.");
            int modificados = ejecutar(cn, """
                    UPDATE dbo.Asignacion SET maestro_id = ?
                    WHERE seccion_id = ? AND asignatura_id = ?
                    """, maestro, seccion, asignatura);
            if (modificados == 0) {
                ejecutar(cn, "INSERT INTO dbo.Asignacion (seccion_id, asignatura_id, maestro_id) VALUES (?, ?, ?)",
                        seccion, asignatura, maestro);
            }
        });
    }

    public void cambiarResponsableSeccion(int seccion, int maestro) throws SQLException {
        validarId(seccion, "sección");
        validarId(maestro, "docente responsable");
        if (ejecutar("UPDATE dbo.Seccion SET maestro_id = ? WHERE id = ?", maestro, seccion) == 0) {
            throw new IllegalArgumentException("La sección seleccionada ya no existe.");
        }
    }

    public void quitarAsignacion(int seccion, int asignatura) throws SQLException {
        validarId(seccion, "sección");
        validarId(asignatura, "asignatura");
        if (ejecutar("DELETE FROM dbo.Asignacion WHERE seccion_id = ? AND asignatura_id = ?", seccion, asignatura) == 0) {
            throw new IllegalArgumentException("Esa asignatura no tiene docente asignado en la sección.");
        }
    }

    public void eliminarCatalogo(Catalogo catalogo, int id) throws SQLException {
        validarId(id, "registro");
        String tabla = switch (catalogo) {
            case GRADOS -> "Grado";
            case JORNADAS -> "Jornada";
            case PERIODOS -> "Periodo";
            case MAESTROS -> "Maestro";
            case ASIGNATURAS -> "Asignatura";
            case RESPONSABLES -> "Responsable";
            case SECCIONES -> "Seccion";
            default -> throw new IllegalArgumentException("Seleccione un catálogo editable.");
        };
        try {
            if (ejecutar("DELETE FROM dbo." + tabla + " WHERE id = ?", id) == 0) {
                throw new IllegalArgumentException("El registro seleccionado ya no existe.");
            }
        } catch (SQLException error) {
            if (error.getErrorCode() != 547 && error.getErrorCode() != 23503 && error.getErrorCode() != 23506) {
                throw error;
            }
            String mensaje = switch (catalogo) {
                case MAESTROS -> "El docente tiene secciones o asignaciones. Cambie el responsable de la sección o quite sus asignaciones.";
                case ASIGNATURAS -> "La asignatura sigue vinculada a una sección. Quite primero sus asignaciones docentes.";
                case RESPONSABLES -> "El encargado sigue vinculado a un alumno. Quite primero ese vínculo.";
                case SECCIONES -> "La sección aún tiene asignaciones docentes, matrículas o movimientos en el historial.";
                default -> "El registro aún tiene secciones vinculadas.";
            };
            throw new IllegalArgumentException(mensaje, error);
        }
    }

    public void eliminarAlumno(int alumno) throws SQLException {
        validarId(alumno, "alumno");
        if (!conexion.esLocal()) {
            ejecutar("EXEC dbo.EliminarExpedienteAlumno @alumnoId = ?", alumno);
            return;
        }
        conexion.enTransaccion(cn -> {
            bloquearFila(cn, "Alumno", alumno, "El alumno seleccionado ya no existe.");
            ejecutar(cn, """
                    DELETE FROM dbo.HistorialMatricula
                    WHERE matricula_id IN (SELECT id FROM dbo.Matricula WHERE alumno_id = ?)
                    """, alumno);
            ejecutar(cn, "DELETE FROM dbo.Matricula WHERE alumno_id = ?", alumno);
            ejecutar(cn, "DELETE FROM dbo.AlumnoResponsable WHERE alumno_id = ?", alumno);
            ejecutar(cn, "DELETE FROM dbo.Alumno WHERE id = ?", alumno);
        });
    }

    public void quitarVinculoEncargado(int alumno, int encargado) throws SQLException {
        validarId(alumno, "alumno");
        validarId(encargado, "encargado");
        if (ejecutar("""
                DELETE FROM dbo.AlumnoResponsable
                WHERE alumno_id = ? AND responsable_id = ? AND principal = CAST(0 AS bit)
                """, alumno, encargado) == 0) {
            throw new IllegalArgumentException("El encargado no está vinculado o es el principal. "
                    + "Para quitar al principal, vincule primero a otro encargado como principal.");
        }
    }

    public void registrarAlumno(String codigo, String nombre, String identidad, String nombreResponsable,
            String telefono, String parentesco, boolean emergencia) throws SQLException {
        String codigoAlumno = texto(codigo, "código del alumno", 25);
        String nombreAlumno = texto(nombre, "nombre del alumno", 100);
        DatosResponsable responsable = datosResponsable(identidad, nombreResponsable, telefono);
        String relacion = texto(parentesco, "parentesco", 40);

        conexion.enTransaccion(cn -> {
            int alumno = insertarConId(cn, "INSERT INTO dbo.Alumno (codigo, nombre) VALUES (?, ?)",
                    codigoAlumno, nombreAlumno);
            int idResponsable = obtenerResponsable(cn, responsable);
            ejecutar(cn, """
                    INSERT INTO dbo.AlumnoResponsable (alumno_id, responsable_id, parentesco, principal, emergencia)
                    VALUES (?, ?, ?, 1, ?)
                    """, alumno, idResponsable, relacion, emergencia);
        });
    }

    public void vincularResponsable(int alumno, String identidad, String nombre, String telefono,
            String parentesco, boolean principal, boolean emergencia) throws SQLException {
        validarId(alumno, "alumno");
        DatosResponsable responsable = datosResponsable(identidad, nombre, telefono);
        String relacion = texto(parentesco, "parentesco", 40);

        conexion.enTransaccion(cn -> {
            bloquearFila(cn, "Alumno", alumno, "El alumno seleccionado ya no existe.");
            int idResponsable = obtenerResponsable(cn, responsable);
            boolean seraPrincipal = principal || !tienePrincipal(cn, alumno);
            if (seraPrincipal) {
                ejecutar(cn, """
                        UPDATE dbo.AlumnoResponsable SET principal = 0
                        WHERE alumno_id = ? AND responsable_id <> ? AND principal = CAST(1 AS bit)
                        """, alumno, idResponsable);
            }
            int modificados = ejecutar(cn, """
                    UPDATE dbo.AlumnoResponsable
                    SET parentesco = ?, emergencia = ?, principal = CASE WHEN ? = 1 THEN CAST(1 AS bit) ELSE principal END
                    WHERE alumno_id = ? AND responsable_id = ?
                    """, relacion, emergencia, seraPrincipal ? 1 : 0, alumno, idResponsable);
            if (modificados == 0) {
                ejecutar(cn, """
                        INSERT INTO dbo.AlumnoResponsable (alumno_id, responsable_id, parentesco, principal, emergencia)
                        VALUES (?, ?, ?, ?, ?)
                        """, alumno, idResponsable, relacion, seraPrincipal, emergencia);
            }
        });
    }

    public List<Opcion> listar(Catalogo catalogo) throws SQLException {
        String consulta = switch (catalogo) {
            case GRADOS -> "SELECT id, nombre FROM dbo.Grado ORDER BY id";
            case JORNADAS -> "SELECT id, nombre FROM dbo.Jornada ORDER BY nombre";
            case PERIODOS -> """
                    SELECT id, CONCAT(nombre, CASE WHEN abierto = CAST(1 AS bit) THEN ' (abierto)' ELSE ' (cerrado)' END)
                    FROM dbo.Periodo ORDER BY nombre DESC
                    """;
            case MAESTROS -> "SELECT id, CONCAT(nombre, ' / ', especialidad) FROM dbo.Maestro ORDER BY nombre";
            case ASIGNATURAS -> "SELECT id, nombre FROM dbo.Asignatura ORDER BY nombre";
            case ALUMNOS -> "SELECT id, CONCAT(codigo, ' / ', nombre) FROM dbo.Alumno ORDER BY nombre, codigo";
            case RESPONSABLES -> "SELECT id, CONCAT(nombre, ' / ', identidad) FROM dbo.Responsable ORDER BY nombre, identidad";
            case SECCIONES -> SECCIONES + " ORDER BY p.nombre DESC, g.id, s.nombre, j.nombre";
            case SECCIONES_ABIERTAS -> SECCIONES
                    + " WHERE p.abierto = CAST(1 AS bit) ORDER BY p.nombre DESC, g.id, s.nombre, j.nombre";
        };

        try (Connection cn = conexion.abrir();
                PreparedStatement sentencia = cn.prepareStatement(consulta);
                ResultSet resultado = sentencia.executeQuery()) {
            List<Opcion> opciones = new ArrayList<>();
            while (resultado.next()) {
                opciones.add(new Opcion(resultado.getInt(1), resultado.getString(2)));
            }
            return opciones;
        }
    }

    public List<Object[]> directorio(int alumno) throws SQLException {
        validarId(alumno, "alumno");
        String consulta = """
                SELECT r.nombre, r.identidad, r.telefono, ar.parentesco,
                       CASE WHEN ar.principal = CAST(1 AS bit) THEN N'Sí' ELSE N'No' END,
                       CASE WHEN ar.emergencia = CAST(1 AS bit) THEN N'Sí' ELSE N'No' END
                FROM dbo.AlumnoResponsable ar
                JOIN dbo.Responsable r ON r.id = ar.responsable_id
                WHERE ar.alumno_id = ?
                ORDER BY ar.principal DESC, r.nombre, r.identidad
                """;
        return consultar(consulta, alumno);
    }

    public List<Object[]> asignaciones(int seccion) throws SQLException {
        validarId(seccion, "sección");
        String consulta = """
                SELECT a.nombre, m.nombre
                FROM dbo.Asignacion d
                JOIN dbo.Asignatura a ON a.id = d.asignatura_id
                JOIN dbo.Maestro m ON m.id = d.maestro_id
                WHERE d.seccion_id = ?
                ORDER BY a.nombre, m.nombre
                """;
        return consultar(consulta, seccion);
    }

    private void bloquearFila(Connection cn, String tabla, int id, String mensaje) throws SQLException {
        String desde = "dbo." + tabla;
        String sql = conexion.esLocal()
                ? "SELECT id FROM " + desde + " WHERE id = ? FOR UPDATE"
                : "SELECT id FROM " + desde + " WITH (UPDLOCK, HOLDLOCK) WHERE id = ?";
        try (PreparedStatement sentencia = cn.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException(mensaje);
                }
            }
        }
    }

    private static boolean tienePrincipal(Connection cn, int alumno) throws SQLException {
        try (PreparedStatement sentencia = cn.prepareStatement("""
                SELECT responsable_id FROM dbo.AlumnoResponsable WHERE alumno_id = ? AND principal = CAST(1 AS bit)
                """)) {
            sentencia.setInt(1, alumno);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next();
            }
        }
    }

    private record DatosResponsable(String identidad, String nombre, String telefono) { }

    private static DatosResponsable datosResponsable(String identidad, String nombre, String telefono) {
        String identificacion = texto(identidad, "identidad del responsable", 25);
        if ((nombre == null || nombre.isBlank()) && (telefono == null || telefono.isBlank())) {
            return new DatosResponsable(identificacion, null, null);
        }
        String nombreResponsable = texto(nombre, "nombre del responsable", 100);
        String telefonoResponsable = texto(telefono, "teléfono del responsable", 35);
        if (telefonoResponsable.codePoints().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Ingrese un teléfono que contenga dígitos.");
        }
        return new DatosResponsable(identificacion, nombreResponsable, telefonoResponsable);
    }

    private int obtenerResponsable(Connection cn, DatosResponsable datos) throws SQLException {
        Integer existente = buscarResponsable(cn, datos);
        if (existente != null) {
            return existente;
        }
        if (datos.nombre() == null) {
            throw new IllegalArgumentException("El responsable es nuevo. Ingrese su nombre y teléfono.");
        }
        try {
            return insertarConId(cn, "INSERT INTO dbo.Responsable (identidad, nombre, telefono) VALUES (?, ?, ?)",
                    datos.identidad(), datos.nombre(), datos.telefono());
        } catch (SQLException error) {
            // H2 no bloquea la búsqueda por identidad si todavía no hay una fila.
            if (conexion.esLocal() && "23505".equals(error.getSQLState())) {
                existente = buscarResponsable(cn, datos);
                if (existente != null) {
                    return existente;
                }
            }
            throw error;
        }
    }

    private Integer buscarResponsable(Connection cn, DatosResponsable datos) throws SQLException {
        String sql = conexion.esLocal()
                ? "SELECT id, nombre, telefono FROM dbo.Responsable WHERE identidad = ? FOR UPDATE"
                : "SELECT id, nombre, telefono FROM dbo.Responsable WITH (UPDLOCK, HOLDLOCK) WHERE identidad = ?";
        try (PreparedStatement sentencia = cn.prepareStatement(sql)) {
            sentencia.setNString(1, datos.identidad());
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    if (datos.nombre() != null && (!datos.nombre().equalsIgnoreCase(resultado.getString(2))
                            || !datos.telefono().equals(resultado.getString(3)))) {
                        throw new IllegalArgumentException("La identidad ya existe con otro nombre o teléfono. "
                                + "Verifique los datos o deje el nombre y el teléfono en blanco para usar el registro existente.");
                    }
                    return resultado.getInt(1);
                }
            }
        }
        return null;
    }

    private List<Object[]> consultar(String sql, int id) throws SQLException {
        try (Connection cn = conexion.abrir(); PreparedStatement sentencia = cn.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultado = sentencia.executeQuery()) {
                List<Object[]> filas = new ArrayList<>();
                int columnas = resultado.getMetaData().getColumnCount();
                while (resultado.next()) {
                    Object[] fila = new Object[columnas];
                    for (int columna = 0; columna < columnas; columna++) {
                        fila[columna] = resultado.getObject(columna + 1);
                    }
                    filas.add(fila);
                }
                return filas;
            }
        }
    }

    private int ejecutar(String sql, Object... parametros) throws SQLException {
        try (Connection cn = conexion.abrir()) {
            return ejecutar(cn, sql, parametros);
        }
    }

    private static int ejecutar(Connection cn, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = cn.prepareStatement(sql)) {
            cargarParametros(sentencia, parametros);
            return sentencia.executeUpdate();
        }
    }

    private static int insertarConId(Connection cn, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement sentencia = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            cargarParametros(sentencia, parametros);
            sentencia.executeUpdate();
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("SQL Server no devolvió la clave del registro creado.");
                }
                return claves.getInt(1);
            }
        }
    }

    private static void cargarParametros(PreparedStatement sentencia, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            if (parametros[i] instanceof String cadena) {
                sentencia.setNString(i + 1, cadena);
            } else {
                sentencia.setObject(i + 1, parametros[i]);
            }
        }
    }

    private static String texto(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isBlank()) {
            throw new IllegalArgumentException("Ingrese el campo " + campo + ".");
        }
        if (limpio.length() > maximo || limpio.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Revise el campo " + campo + " (máximo " + maximo + " caracteres).");
        }
        return limpio;
    }

    private static void validarId(int id, String campo) {
        if (id <= 0) {
            throw new IllegalArgumentException("Seleccione el campo " + campo + ".");
        }
    }
}
