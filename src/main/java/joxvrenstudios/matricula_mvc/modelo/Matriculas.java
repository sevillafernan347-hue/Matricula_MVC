package joxvrenstudios.matricula_mvc.modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class Matriculas {
    private final Conexion conexion;

    public Matriculas(Conexion conexion) {
        this.conexion = conexion;
    }

    public void actualizarCupo(int seccion, int cupo) throws SQLException {
        if (cupo < 1) {
            throw new IllegalArgumentException("El cupo debe ser mayor que cero.");
        }
        conexion.enTransaccion(db -> {
            bloquearPeriodo(db, periodoDeSeccion(db, seccion));
            int ocupados = entero(db, """
                    SELECT COUNT(*) FROM dbo.Matricula WHERE seccion_id = ? AND activa = 1
                    """, seccion, "No se pudo consultar la ocupación de la sección.");
            if (cupo < ocupados) {
                throw new IllegalArgumentException("El cupo no puede ser menor que los "
                        + ocupados + " alumnos matriculados.");
            }
            ejecutar(db, "UPDATE dbo.Seccion SET cupo = ? WHERE id = ?", cupo, seccion);
        });
    }

    public void matricular(int alumno, int seccion) throws SQLException {
        conexion.enTransaccion(db -> {
            int periodo = periodoDeSeccion(db, seccion);
            if (!bloquearPeriodo(db, periodo)) {
                throw new IllegalArgumentException("El período está cerrado.");
            }
            if (!existe(db, "SELECT 1 FROM dbo.AlumnoResponsable WHERE alumno_id = ? AND principal = 1",
                    alumno)) {
                throw new IllegalArgumentException("El alumno debe tener un encargado principal.");
            }
            if (existe(db, """
                    SELECT 1 FROM dbo.Matricula m
                    JOIN dbo.Seccion s ON s.id = m.seccion_id
                    WHERE m.alumno_id = ? AND s.periodo_id = ? AND m.activa = 1
                    """, alumno, periodo)) {
                throw new IllegalArgumentException("El alumno ya tiene una matrícula activa en este período.");
            }
            validarCupo(db, seccion);
            String insercion = conexion.esLocal()
                    ? "INSERT INTO dbo.Matricula (alumno_id, periodo_id, seccion_id, activa) VALUES (?, ?, ?, 1)"
                    : "INSERT INTO dbo.Matricula (alumno_id, seccion_id, activa) VALUES (?, ?, 1)";
            try (PreparedStatement alta = db.prepareStatement(insercion, Statement.RETURN_GENERATED_KEYS)) {
                if (conexion.esLocal()) {
                    parametros(alta, alumno, periodo, seccion);
                } else {
                    parametros(alta, alumno, seccion);
                }
                alta.executeUpdate();
                int identificador;
                try (ResultSet filas = alta.getGeneratedKeys()) {
                    if (!filas.next()) {
                        throw new SQLException("No se obtuvo la matrícula creada.");
                    }
                    identificador = filas.getInt(1);
                }
                registrarHistorial(db, identificador, seccion, "ALTA", null);
            }
        });
    }

    public void corregir(int matricula, int seccion, String motivo) throws SQLException {
        String razon = validarMotivo(motivo);
        conexion.enTransaccion(db -> {
            int periodo = periodoDeMatricula(db, matricula);
            if (!bloquearPeriodo(db, periodo)) {
                throw new IllegalArgumentException("El período está cerrado.");
            }
            int seccionActual = seccionActiva(db, matricula);
            if (periodoDeSeccion(db, seccion) != periodo) {
                throw new IllegalArgumentException("Elige una sección del mismo período.");
            }
            if (seccionActual == seccion) {
                throw new IllegalArgumentException("Elige una sección distinta.");
            }
            validarCupo(db, seccion);
            ejecutar(db, "UPDATE dbo.Matricula SET seccion_id = ? WHERE id = ?", seccion, matricula);
            registrarHistorial(db, matricula, seccion, "CORRECCION", razon);
        });
    }

    public void cancelar(int matricula, String motivo) throws SQLException {
        String razon = validarMotivo(motivo);
        conexion.enTransaccion(db -> {
            bloquearPeriodo(db, periodoDeMatricula(db, matricula));
            int seccionActual = seccionActiva(db, matricula);
            ejecutar(db, """
                    UPDATE dbo.Matricula SET activa = 0, cancelada_en = CURRENT_TIMESTAMP WHERE id = ?
                    """, matricula);
            registrarHistorial(db, matricula, seccionActual, "CANCELACION", razon);
        });
    }

    public List<Object[]> matriculados(Integer periodo, Integer grado, Integer seccion) throws SQLException {
        return consultar("""
                SELECT m.id, a.codigo, a.nombre, p.nombre, g.nombre, s.nombre, j.nombre
                FROM dbo.Matricula m
                JOIN dbo.Alumno a ON a.id = m.alumno_id
                JOIN dbo.Seccion s ON s.id = m.seccion_id
                JOIN dbo.Grado g ON g.id = s.grado_id
                JOIN dbo.Periodo p ON p.id = s.periodo_id
                JOIN dbo.Jornada j ON j.id = s.jornada_id
                WHERE m.activa = 1
                  AND s.periodo_id = COALESCE(?, s.periodo_id)
                  AND s.grado_id = COALESCE(?, s.grado_id)
                  AND m.seccion_id = COALESCE(?, m.seccion_id)
                ORDER BY p.nombre DESC, g.id, s.nombre, a.nombre, a.codigo
                """, periodo, grado, seccion);
    }

    public List<Object[]> cupos(Integer periodo) throws SQLException {
        return consultar("""
                SELECT p.nombre, g.nombre, s.nombre, j.nombre, d.nombre, s.cupo,
                       COUNT(m.id), s.cupo - COUNT(m.id), p.abierto
                FROM dbo.Seccion s
                JOIN dbo.Periodo p ON p.id = s.periodo_id
                JOIN dbo.Grado g ON g.id = s.grado_id
                JOIN dbo.Jornada j ON j.id = s.jornada_id
                JOIN dbo.Maestro d ON d.id = s.maestro_id
                LEFT JOIN dbo.Matricula m ON m.seccion_id = s.id AND m.activa = 1
                WHERE s.periodo_id = COALESCE(?, s.periodo_id)
                GROUP BY p.nombre, p.abierto, g.id, g.nombre, s.id, s.nombre, j.nombre, d.nombre, s.cupo
                ORDER BY p.nombre DESC, g.id, s.nombre, j.nombre
                """, periodo);
    }

    public List<Object[]> historial(int alumno) throws SQLException {
        List<Object[]> filas = consultar("""
                SELECT h.matricula_id, h.evento, h.fecha, p.nombre, g.nombre, s.nombre, j.nombre, h.motivo
                FROM dbo.HistorialMatricula h
                JOIN dbo.Matricula m ON m.id = h.matricula_id
                JOIN dbo.Seccion s ON s.id = h.seccion_id
                JOIN dbo.Periodo p ON p.id = s.periodo_id
                JOIN dbo.Grado g ON g.id = s.grado_id
                JOIN dbo.Jornada j ON j.id = s.jornada_id
                WHERE m.alumno_id = ?
                ORDER BY h.fecha DESC, h.id DESC
                """, alumno);
        for (Object[] fila : filas) {
            fila[1] = switch ((String) fila[1]) {
                case "CORRECCION" -> "Corrección";
                case "CANCELACION" -> "Cancelación";
                default -> "Alta";
            };
        }
        return filas;
    }

    private int periodoDeSeccion(Connection db, int seccion) throws SQLException {
        return entero(db, "SELECT periodo_id FROM dbo.Seccion WHERE id = ?", seccion,
                "La sección ya no está disponible.");
    }

    private int periodoDeMatricula(Connection db, int matricula) throws SQLException {
        return entero(db, """
                SELECT s.periodo_id FROM dbo.Matricula m
                JOIN dbo.Seccion s ON s.id = m.seccion_id WHERE m.id = ?
                """, matricula,
                "La matrícula ya no está disponible.");
    }

    private int seccionActiva(Connection db, int matricula) throws SQLException {
        return entero(db, "SELECT seccion_id FROM dbo.Matricula WHERE id = ? AND activa = 1", matricula,
                "La matrícula ya no está activa.");
    }

    // Serializa los cambios de matrícula de un período y su apertura o cierre.
    private boolean bloquearPeriodo(Connection db, int periodo) throws SQLException {
        String sql = conexion.esLocal()
                ? "SELECT abierto FROM dbo.Periodo WHERE id = ? FOR UPDATE"
                : "SELECT abierto FROM dbo.Periodo WITH (UPDLOCK, HOLDLOCK) WHERE id = ?";
        return entero(db, sql, periodo,
                "El período ya no está disponible.") != 0;
    }

    private void validarCupo(Connection db, int seccion) throws SQLException {
        if (existe(db, """
                SELECT 1 FROM dbo.Seccion s WHERE s.id = ? AND s.cupo <= (
                    SELECT COUNT(*) FROM dbo.Matricula m WHERE m.seccion_id = s.id AND m.activa = 1
                )
                """, seccion)) {
            throw new IllegalArgumentException("La sección no tiene cupos disponibles.");
        }
    }

    private void registrarHistorial(Connection db, int matricula, int seccion,
            String evento, String motivo) throws SQLException {
        ejecutar(db, """
                INSERT INTO dbo.HistorialMatricula (matricula_id, seccion_id, evento, motivo)
                VALUES (?, ?, ?, ?)
                """, matricula, seccion, evento, motivo);
    }

    private String validarMotivo(String motivo) {
        if (motivo == null || motivo.isBlank() || motivo.strip().length() > 200) {
            throw new IllegalArgumentException("Escribe un motivo de 1 a 200 caracteres.");
        }
        return motivo.strip();
    }

    private int entero(Connection db, String sql, int id, String mensaje) throws SQLException {
        try (PreparedStatement consulta = db.prepareStatement(sql)) {
            consulta.setInt(1, id);
            try (ResultSet filas = consulta.executeQuery()) {
                if (!filas.next()) {
                    throw new IllegalArgumentException(mensaje);
                }
                return filas.getInt(1);
            }
        }
    }

    private boolean existe(Connection db, String sql, Object... valores) throws SQLException {
        try (PreparedStatement consulta = db.prepareStatement(sql)) {
            parametros(consulta, valores);
            try (ResultSet filas = consulta.executeQuery()) {
                return filas.next();
            }
        }
    }

    private void ejecutar(Connection db, String sql, Object... valores) throws SQLException {
        try (PreparedStatement sentencia = db.prepareStatement(sql)) {
            parametros(sentencia, valores);
            sentencia.executeUpdate();
        }
    }

    private List<Object[]> consultar(String sql, Object... valores) throws SQLException {
        try (Connection db = conexion.abrir();
                PreparedStatement consulta = db.prepareStatement(sql)) {
            parametros(consulta, valores);
            try (ResultSet resultados = consulta.executeQuery()) {
                int columnas = resultados.getMetaData().getColumnCount();
                List<Object[]> filas = new ArrayList<>();
                while (resultados.next()) {
                    Object[] fila = new Object[columnas];
                    for (int columna = 0; columna < columnas; columna++) {
                        fila[columna] = resultados.getObject(columna + 1);
                    }
                    filas.add(fila);
                }
                return filas;
            }
        }
    }

    private void parametros(PreparedStatement sentencia, Object... valores) throws SQLException {
        for (int indice = 0; indice < valores.length; indice++) {
            sentencia.setObject(indice + 1, valores[indice]);
        }
    }
}
