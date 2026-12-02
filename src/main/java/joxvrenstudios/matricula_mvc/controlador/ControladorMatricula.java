package joxvrenstudios.matricula_mvc.controlador;

import java.sql.SQLException;
import java.util.List;
import joxvrenstudios.matricula_mvc.modelo.Conexion;
import joxvrenstudios.matricula_mvc.modelo.DatosEscolares;
import joxvrenstudios.matricula_mvc.modelo.DatosEscolares.Catalogo;
import joxvrenstudios.matricula_mvc.modelo.DatosEscolares.Opcion;
import joxvrenstudios.matricula_mvc.modelo.Matriculas;

public final class ControladorMatricula {
    private final Conexion conexion;
    private final DatosEscolares datos;
    private final Matriculas matriculas;

    public ControladorMatricula(Conexion conexion) {
        this.conexion = conexion;
        datos = new DatosEscolares(conexion);
        matriculas = new Matriculas(conexion);
    }

    public boolean esLocal() {
        return conexion.esLocal();
    }

    public void crearGrado(String nombre) {
        aplicar(() -> datos.crearGrado(nombre));
    }

    public void crearJornada(String nombre) {
        aplicar(() -> datos.crearJornada(nombre));
    }

    public void crearPeriodo(String nombre) {
        aplicar(() -> datos.crearPeriodo(nombre));
    }

    public void cambiarEstadoPeriodo(int periodo, boolean abierto) {
        aplicar(() -> datos.cambiarEstadoPeriodo(periodo, abierto));
    }

    public void crearMaestro(String nombre, String especialidad) {
        aplicar(() -> datos.crearMaestro(nombre, especialidad));
    }

    public void crearAsignatura(String nombre) {
        aplicar(() -> datos.crearAsignatura(nombre));
    }

    public void crearSeccion(int grado, int jornada, int periodo, int maestro, String nombre, int cupo) {
        aplicar(() -> datos.crearSeccion(grado, jornada, periodo, maestro, nombre, cupo));
    }

    public void actualizarCupo(int seccion, int cupo) {
        aplicar(() -> matriculas.actualizarCupo(seccion, cupo));
    }

    public void asignar(int seccion, int asignatura, int maestro) {
        aplicar(() -> datos.asignar(seccion, asignatura, maestro));
    }

    public void cambiarResponsableSeccion(int seccion, int maestro) {
        aplicar(() -> datos.cambiarResponsableSeccion(seccion, maestro));
    }

    public void quitarAsignacion(int seccion, int asignatura) {
        aplicar(() -> datos.quitarAsignacion(seccion, asignatura));
    }

    public void eliminarCatalogo(Catalogo catalogo, int id) {
        aplicar(() -> datos.eliminarCatalogo(catalogo, id));
    }

    public void eliminarAlumno(int alumno) {
        aplicar(() -> datos.eliminarAlumno(alumno));
    }

    public void quitarVinculoEncargado(int alumno, int encargado) {
        aplicar(() -> datos.quitarVinculoEncargado(alumno, encargado));
    }

    public void registrarAlumno(String codigo, String nombre, String identidad,
            String responsable, String telefono, String parentesco, boolean emergencia) {
        aplicar(() -> datos.registrarAlumno(codigo, nombre, identidad, responsable, telefono, parentesco, emergencia));
    }

    public void vincularResponsable(int alumno, String identidad, String responsable, String telefono,
            String parentesco, boolean principal, boolean emergencia) {
        aplicar(() -> datos.vincularResponsable(alumno, identidad, responsable, telefono, parentesco, principal,
                emergencia));
    }

    public void matricular(int alumno, int seccion) {
        aplicar(() -> matriculas.matricular(alumno, seccion));
    }

    public void corregir(int matricula, int seccion, String motivo) {
        aplicar(() -> matriculas.corregir(matricula, seccion, motivo));
    }

    public void cancelar(int matricula, String motivo) {
        aplicar(() -> matriculas.cancelar(matricula, motivo));
    }

    public List<Opcion> listar(Catalogo catalogo) {
        return consultar(() -> datos.listar(catalogo));
    }

    public List<Object[]> directorio(int alumno) {
        return consultar(() -> datos.directorio(alumno));
    }

    public List<Object[]> asignaciones(int seccion) {
        return consultar(() -> datos.asignaciones(seccion));
    }

    public List<Object[]> matriculados(Integer periodo, Integer grado, Integer seccion) {
        return consultar(() -> matriculas.matriculados(periodo, grado, seccion));
    }

    public List<Object[]> cupos(Integer periodo) {
        return consultar(() -> matriculas.cupos(periodo));
    }

    public List<Object[]> historial(int alumno) {
        return consultar(() -> matriculas.historial(alumno));
    }

    private void aplicar(Cambio cambio) {
        consultar(() -> {
            cambio.ejecutar();
            return null;
        });
    }

    private <T> T consultar(Consulta<T> consulta) {
        try {
            return consulta.ejecutar();
        } catch (SQLException error) {
            throw new IllegalArgumentException(mensajeSql(error), error);
        }
    }

    private String mensajeSql(SQLException error) {
        return switch (error.getErrorCode()) {
            case 207, 208, 2812 -> "Falta actualizar el esquema de la base de datos. Ejecuta sql/schema.sql según el manual.";
            case 229, 262, 916 -> "La cuenta no tiene permisos para esta operación en SQL Server.";
            case 2601, 2627, 23505 -> "Ya existe un registro con esos datos.";
            case 547, 23503, 23506, 23513 -> "Los datos no cumplen una regla o la selección ya no está disponible.";
            case 1205, 1222, 40001, 50200 -> "Otro proceso está usando estos datos. Vuelve a intentarlo.";
            case 90020 -> "Otra ventana tiene abierta la base local. Ciérrala y vuelve a intentar.";
            case 4060 -> "No se pudo abrir la base de matrícula. Comprueba su nombre y tus permisos.";
            case 18456 -> "SQL Server rechazó la autenticación. Comprueba la cuenta y su configuración.";
            case 50131 -> "El alumno seleccionado ya no existe.";
            default -> {
                String estado = error.getSQLState();
                if (esLocal()) {
                    yield "La base local no pudo completar la operación. Comprueba el acceso al archivo.";
                }
                if (error.getErrorCode() == 0 || (estado != null && estado.startsWith("08"))) {
                    yield "No se pudo completar la conexión con SQL Server. Revisa el servicio, el puerto y la autenticación.";
                }
                yield "SQL Server no pudo completar la operación.";
            }
        };
    }

    @FunctionalInterface
    private interface Cambio {
        void ejecutar() throws SQLException;
    }

    @FunctionalInterface
    private interface Consulta<T> {
        T ejecutar() throws SQLException;
    }
}
