package Vista_Principal;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import joxvrenstudios.matricula_mvc.controlador.ControladorMatricula;
import joxvrenstudios.matricula_mvc.modelo.DatosEscolares.Catalogo;
import joxvrenstudios.matricula_mvc.modelo.DatosEscolares.Opcion;

public class Menu_Principal extends JFrame {
    private static final Color VERDE_OSCURO = new Color(0, 55, 47);
    private static final Color VERDE_CLARO = new Color(0, 158, 89);
    private static final Color VERDE_SUAVE = new Color(227, 240, 233);
    private static final Color FONDO_CONTENIDO = new Color(242, 249, 245);
    private static final Color TEXTO_CLARO = new Color(216, 245, 228);
    private static final Color BORDE_SUAVE = new Color(190, 216, 201);
    private static final Color CABECERA_TABLA = new Color(218, 238, 226);
    private static final Color FILA_ALTERNA = new Color(243, 249, 245);
    private static final Color FILA_SELECCIONADA = new Color(194, 229, 210);
    private static final String TODOS = "Todos";
    private static final String SELECCIONAR = "Seleccionar…";

    private final ControladorMatricula controlador;
    private final Map<Catalogo, List<Opcion>> catalogos = new EnumMap<>(Catalogo.class);
    private final List<Filtro> filtros = new ArrayList<>();
    private final JLabel estado = new JLabel("Conectando con la base de datos…");
    private final JLabel totalMatriculas = new JLabel("—");
    private final JLabel totalSecciones = new JLabel("—");
    private final JLabel totalGrados = new JLabel("—");

    private final JComboBox<Opcion> periodoMatriculas = filtro(Catalogo.PERIODOS, TODOS);
    private final JComboBox<Opcion> gradoMatriculas = filtro(Catalogo.GRADOS, TODOS);
    private final JComboBox<Opcion> seccionMatriculas = filtro(Catalogo.SECCIONES, "Todas");
    private final JComboBox<Opcion> alumnoDirectorio = filtro(Catalogo.ALUMNOS, SELECCIONAR);
    private final JComboBox<Opcion> periodoCupos = filtro(Catalogo.PERIODOS, TODOS);
    private final JComboBox<Opcion> seccionAsignaciones = filtro(Catalogo.SECCIONES, SELECCIONAR);
    private final JComboBox<Opcion> alumnoHistorial = filtro(Catalogo.ALUMNOS, SELECCIONAR);

    private final Tabla matriculas = new Tabla("Matrícula", "Código", "Alumno", "Período",
            "Grado", "Sección", "Jornada");
    private final Tabla directorio = new Tabla("Encargado", "Identidad", "Teléfono",
            "Parentesco", "Principal", "Emergencia");
    private final Tabla cupos = new Tabla("Período", "Grado", "Sección", "Jornada",
            "Maestro responsable", "Cupo", "Ocupados", "Disponibles", "Abierto");
    private final Tabla asignaciones = new Tabla("Asignatura", "Docente");
    private final Tabla historial = new Tabla("Matrícula", "Movimiento", "Fecha",
            "Período", "Grado", "Sección", "Jornada", "Motivo");
    private final JComboBox<String> tipoCatalogo = new JComboBox<>(new String[]{
        "Grados", "Jornadas", "Períodos", "Maestros", "Asignaturas", "Secciones", "Encargados"
    });
    private final List<Catalogo> tiposCatalogo = List.of(Catalogo.GRADOS, Catalogo.JORNADAS,
            Catalogo.PERIODOS, Catalogo.MAESTROS, Catalogo.ASIGNATURAS, Catalogo.SECCIONES,
            Catalogo.RESPONSABLES);
    private final JList<Opcion> listaCatalogo = new JList<>();
    private boolean ocupado;

    public Menu_Principal(ControladorMatricula controlador) {
        super("Sistema de Matrícula Escolar");
        this.controlador = controlador;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel fondo = new FondoVerde();
        fondo.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setContentPane(fondo);
        matriculas.ordenarNumeros(0);
        matriculas.ancho(2, 180);
        directorio.ancho(0, 190);
        cupos.ordenarNumeros(5, 6, 7);
        cupos.ancho(3, 88);
        cupos.ancho(4, 152);
        cupos.ancho(7, 90);
        asignaciones.ancho(1, 230);
        historial.ordenarNumeros(0);
        historial.ancho(2, 145);
        historial.ancho(7, 180);

        JLabel escuela = new JLabel("CENTRO CULTURAL SAMPEDRANO");
        escuela.setFont(escuela.getFont().deriveFont(Font.BOLD, 12f));
        escuela.setForeground(new Color(170, 240, 205));
        JLabel titulo = new JLabel("Sistema de Matrícula");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 23f));
        titulo.setForeground(Color.WHITE);
        JLabel descripcion = new JLabel("Gestión escolar");
        descripcion.setForeground(TEXTO_CLARO);
        JPanel identidad = new JPanel(new BorderLayout(0, 2));
        identidad.setOpaque(false);
        identidad.add(escuela, BorderLayout.NORTH);
        identidad.add(titulo, BorderLayout.CENTER);
        JPanel marca = new JPanel(new BorderLayout(0, 3));
        marca.setOpaque(false);
        marca.add(identidad, BorderLayout.CENTER);
        marca.add(descripcion, BorderLayout.SOUTH);
        JButton recargar = boton("Actualizar datos", () -> cargarCatalogos(this::consultarMatriculas),
                EstiloBoton.SECUNDARIO);
        JPanel controles = new JPanel(new GridBagLayout());
        controles.setOpaque(false);
        controles.add(recargar);
        JPanel encabezado = new PanelCristal(new BorderLayout(16, 0));
        encabezado.setBorder(BorderFactory.createEmptyBorder(10, 17, 10, 17));
        encabezado.add(marca, BorderLayout.CENTER);
        encabezado.add(controles, BorderLayout.EAST);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setOpaque(false);
        pestanas.setBackground(VERDE_SUAVE);
        pestanas.setForeground(VERDE_OSCURO);
        pestanas.addTab("Matrículas", panelMatriculas());
        pestanas.addTab("Alumnos y encargados", panelAlumnos());
        pestanas.addTab("Configuración", panelConfiguracion());
        pestanas.addTab("Consultas", panelConsultas());

        JPanel cuerpo = new PanelCristal(new BorderLayout());
        cuerpo.setBorder(BorderFactory.createEmptyBorder(9, 10, 10, 10));
        cuerpo.add(pestanas, BorderLayout.CENTER);

        JLabel ubicacion = new JLabel("San Pedro Sula, Cortés");
        ubicacion.setForeground(TEXTO_CLARO);
        estado.setForeground(Color.WHITE);
        JPanel pie = new PanelCristal(new BorderLayout(16, 0));
        pie.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        pie.add(estado, BorderLayout.CENTER);
        pie.add(ubicacion, BorderLayout.EAST);

        fondo.add(encabezado, BorderLayout.NORTH);
        fondo.add(cuerpo, BorderLayout.CENTER);
        fondo.add(pie, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(810, 475));
        setSize(1010, 650);
        setLocationRelativeTo(null);
        cargarCatalogos(this::consultarMatriculas);
    }

    private JPanel panelMatriculas() {
        JPanel indicadores = new JPanel(new GridLayout(1, 3, 8, 0));
        indicadores.setOpaque(false);
        indicadores.add(indicador(totalMatriculas, "Matrículas activas"));
        indicadores.add(indicador(totalSecciones, "Secciones con matrícula"));
        indicadores.add(indicador(totalGrados, "Grados representados"));

        JPanel acciones = barra(boton("Nueva matrícula", this::nuevaMatricula, EstiloBoton.PRIMARIO),
                boton("Corregir sección", this::corregirMatricula, EstiloBoton.SECUNDARIO),
                boton("Cancelar matrícula", this::cancelarMatricula, EstiloBoton.CANCELAR));
        JPanel busqueda = barra(etiqueta("Período", periodoMatriculas), periodoMatriculas,
                etiqueta("Grado", gradoMatriculas), gradoMatriculas,
                etiqueta("Sección", seccionMatriculas), seccionMatriculas,
                boton("Consultar", this::consultarMatriculas, EstiloBoton.SECUNDARIO));
        busqueda.setOpaque(true);
        busqueda.setBackground(new Color(232, 244, 236));
        busqueda.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, BORDE_SUAVE));
        return panelTabla(filas(indicadores, filas(acciones, busqueda)), matriculas);
    }

    private JPanel panelAlumnos() {
        JPanel acciones = barra(boton("Registrar alumno", this::registrarAlumno),
                boton("Vincular encargado", this::vincularEncargado),
                boton("Quitar vínculo", this::quitarVinculo, EstiloBoton.CANCELAR),
                boton("Eliminar alumno", this::eliminarAlumno, EstiloBoton.CANCELAR));
        JPanel busqueda = barra(etiqueta("Alumno", alumnoDirectorio), alumnoDirectorio,
                boton("Ver encargados", this::consultarDirectorio));
        return panelTabla(filas(acciones, busqueda), directorio);
    }

    private JPanel panelConfiguracion() {
        JPanel operaciones = new JPanel(new GridLayout(0, 3, 8, 8));
        operaciones.add(boton("Nuevo grado", () -> campoSimple("Nuevo grado",
                "Nombre del grado", controlador::crearGrado)));
        operaciones.add(boton("Nueva jornada", () -> campoSimple("Nueva jornada",
                "Nombre de la jornada", controlador::crearJornada)));
        operaciones.add(boton("Nuevo período", () -> campoSimple("Nuevo período",
                "Nombre del período", controlador::crearPeriodo)));
        operaciones.add(boton("Abrir o cerrar período", this::estadoPeriodo));
        operaciones.add(boton("Nuevo docente", this::nuevoMaestro));
        operaciones.add(boton("Nueva asignatura", () -> campoSimple("Nueva asignatura",
                "Nombre de la asignatura", controlador::crearAsignatura)));
        operaciones.add(boton("Nueva sección", this::nuevaSeccion));
        operaciones.add(boton("Cambiar cupo", this::cambiarCupo));
        operaciones.add(boton("Asignar docente", this::crearAsignacion));
        operaciones.add(boton("Cambiar responsable de sección", this::cambiarResponsableSeccion));

        JLabel etiqueta = etiqueta("Ver catálogo", tipoCatalogo);
        tipoCatalogo.addActionListener(e -> mostrarCatalogo());
        listaCatalogo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JButton eliminar = boton("Eliminar del catálogo", this::eliminarCatalogo, EstiloBoton.CANCELAR);
        JPanel contenido = panel();
        contenido.add(filas(operaciones, barra(etiqueta, tipoCatalogo, eliminar)), BorderLayout.NORTH);
        contenido.add(new JScrollPane(listaCatalogo), BorderLayout.CENTER);
        return contenido;
    }

    private JPanel panelConsultas() {
        JTabbedPane consultas = new JTabbedPane();
        consultas.addTab("Disponibilidad", panelTabla(barra(etiqueta("Período", periodoCupos),
                periodoCupos, boton("Ver cupos", this::consultarCupos)), cupos));
        consultas.addTab("Asignaciones docentes", panelTabla(barra(
                etiqueta("Sección", seccionAsignaciones), seccionAsignaciones,
                boton("Ver asignaciones", this::consultarAsignaciones),
                boton("Quitar asignación", this::quitarAsignacion, EstiloBoton.CANCELAR)), asignaciones));
        consultas.addTab("Historial del alumno", panelTabla(barra(
                etiqueta("Alumno", alumnoHistorial), alumnoHistorial,
                boton("Ver historial", this::consultarHistorial)), historial));
        JPanel contenido = panel();
        contenido.add(consultas, BorderLayout.CENTER);
        return contenido;
    }

    private void nuevaMatricula() {
        JComboBox<Opcion> alumno = opciones(Catalogo.ALUMNOS);
        JComboBox<Opcion> seccion = opciones(Catalogo.SECCIONES_ABIERTAS);
        formulario("Nueva matrícula", () -> {
            int alumnoId = requerido(alumno, "un alumno");
            int seccionId = requerido(seccion, "una sección");
            return () -> controlador.matricular(alumnoId, seccionId);
        }, this::consultarMatriculas, new Campo("Alumno", alumno), new Campo("Sección", seccion));
    }

    private void corregirMatricula() {
        Integer id = matriculaSeleccionada();
        if (id == null) {
            return;
        }
        JComboBox<Opcion> seccion = opciones(Catalogo.SECCIONES_ABIERTAS);
        JTextField motivo = texto();
        formulario("Corregir matrícula " + id, () -> {
            int seccionId = requerido(seccion, "la nueva sección");
            String detalle = requerido(motivo, "el motivo de la corrección");
            return () -> controlador.corregir(id, seccionId, detalle);
        }, this::consultarMatriculas, new Campo("Nueva sección", seccion),
                new Campo("Motivo", motivo));
    }

    private void cancelarMatricula() {
        Integer id = matriculaSeleccionada();
        if (id == null) {
            return;
        }
        JTextField motivo = texto();
        formulario("Confirmar cancelación de matrícula " + id, () -> {
            String detalle = requerido(motivo, "el motivo de la cancelación");
            return () -> controlador.cancelar(id, detalle);
        }, this::consultarMatriculas, new Campo("Motivo", motivo));
    }

    private Integer matriculaSeleccionada() {
        int fila = matriculas.tabla.getSelectedRow();
        if (fila < 0) {
            aviso("Seleccione una matrícula de la tabla.");
            return null;
        }
        return (Integer) matriculas.tabla.getValueAt(fila, 0);
    }

    private void registrarAlumno() {
        JTextField codigo = texto();
        JTextField alumno = texto();
        JTextField identidad = texto();
        JTextField encargado = texto();
        JTextField telefono = texto();
        JTextField parentesco = texto();
        JCheckBox emergencia = new JCheckBox("Usar como contacto de emergencia", true);
        formulario("Registrar alumno y su encargado principal", () -> {
            String codigoAlumno = requerido(codigo, "el código del alumno");
            String nombreAlumno = requerido(alumno, "el nombre del alumno");
            String documento = requerido(identidad, "la identidad del encargado");
            String nombreEncargado = encargado.getText().trim();
            String numero = telefono.getText().trim();
            String relacion = requerido(parentesco, "el parentesco");
            boolean contactoEmergencia = emergencia.isSelected();
            return () -> controlador.registrarAlumno(codigoAlumno, nombreAlumno, documento,
                    nombreEncargado, numero, relacion, contactoEmergencia);
        }, this::actualizarCatalogos, new Campo("Código del alumno", codigo),
                new Campo("Nombre del alumno", alumno), new Campo("Identidad del encargado", identidad),
                new Campo("Nombre (nuevo encargado)", encargado),
                new Campo("Teléfono (nuevo encargado)", telefono),
                new Campo("Parentesco", parentesco), new Campo("Emergencia", emergencia));
    }

    private void vincularEncargado() {
        JComboBox<Opcion> alumno = opciones(Catalogo.ALUMNOS);
        Integer seleccionado = id(alumnoDirectorio);
        seleccionar(alumno, seleccionado);
        JTextField identidad = texto();
        JTextField encargado = texto();
        JTextField telefono = texto();
        JTextField parentesco = texto();
        JCheckBox principal = new JCheckBox("Cambiar el encargado principal");
        JCheckBox emergencia = new JCheckBox("Usar como contacto de emergencia");
        formulario("Vincular encargado", () -> {
            int alumnoId = requerido(alumno, "un alumno");
            String documento = requerido(identidad, "la identidad del encargado");
            String nombre = encargado.getText().trim();
            String numero = telefono.getText().trim();
            String relacion = requerido(parentesco, "el parentesco");
            boolean esPrincipal = principal.isSelected();
            boolean esEmergencia = emergencia.isSelected();
            return () -> controlador.vincularResponsable(alumnoId, documento, nombre, numero,
                    relacion, esPrincipal, esEmergencia);
        }, () -> {
            seleccionar(alumnoDirectorio, id(alumno));
            cargarCatalogos(this::actualizarDirectorio);
        }, new Campo("Alumno", alumno), new Campo("Identidad", identidad),
                new Campo("Nombre (nuevo encargado)", encargado),
                new Campo("Teléfono (nuevo encargado)", telefono), new Campo("Parentesco", parentesco),
                new Campo("Principal", principal), new Campo("Emergencia", emergencia));
    }

    private void eliminarAlumno() {
        if (id(alumnoDirectorio) == null) {
            aviso("Seleccione en la lista Alumno el registro que desea eliminar.");
            return;
        }
        Opcion alumno = (Opcion) alumnoDirectorio.getSelectedItem();
        confirmarEliminacion("Eliminar alumno", new String[]{
            "Alumno: " + alumno.texto(),
            "Se borrarán definitivamente su ficha, sus matrículas, su historial y sus vínculos con encargados.",
            "Los registros de los encargados se conservan. Esta acción es irreversible."
        }, () -> controlador.eliminarAlumno(alumno.id()), () -> {
            directorio.mostrar(List.of());
            historial.mostrar(List.of());
            cupos.mostrar(List.of());
            cargarCatalogos(this::consultarMatriculas);
        });
    }

    private void quitarVinculo() {
        if (id(alumnoDirectorio) == null) {
            aviso("Seleccione un alumno antes de quitar un vínculo.");
            return;
        }
        Opcion alumno = (Opcion) alumnoDirectorio.getSelectedItem();
        JComboBox<Opcion> encargado = opciones(Catalogo.RESPONSABLES);
        formulario("Quitar vínculo", "Quitar vínculo", () -> {
            int encargadoId = requerido(encargado, "un encargado secundario");
            return () -> controlador.quitarVinculoEncargado(alumno.id(), encargadoId);
        }, this::actualizarDirectorio, new Campo("Alumno", new JLabel("Seleccionado: " + alumno.texto())),
                new Campo("Encargado secundario", encargado));
    }

    private void eliminarCatalogo() {
        Opcion entrada = listaCatalogo.getSelectedValue();
        if (entrada == null) {
            aviso("Seleccione un registro de la lista del catálogo.");
            return;
        }
        Catalogo catalogo = tiposCatalogo.get(tipoCatalogo.getSelectedIndex());
        confirmarEliminacion("Eliminar del catálogo", new String[]{
            "Catálogo: " + tipoCatalogo.getSelectedItem(),
            "Registro: " + entrada.texto(),
            "La eliminación es definitiva. Si el registro está en uso, el sistema la rechazará."
        }, () -> controlador.eliminarCatalogo(catalogo, entrada.id()), () -> {
            cupos.mostrar(List.of());
            asignaciones.mostrar(List.of());
            cargarCatalogos(this::consultarMatriculas);
        });
    }

    private void cambiarResponsableSeccion() {
        JComboBox<Opcion> seccion = opciones(Catalogo.SECCIONES);
        JComboBox<Opcion> maestro = opciones(Catalogo.MAESTROS);
        formulario("Cambiar responsable de sección", () -> {
            int seccionId = requerido(seccion, "una sección");
            int maestroId = requerido(maestro, "un docente");
            return () -> controlador.cambiarResponsableSeccion(seccionId, maestroId);
        }, this::consultarCupos, new Campo("Sección", seccion),
                new Campo("Nuevo docente responsable", maestro));
    }

    private void quitarAsignacion() {
        if (id(seccionAsignaciones) == null) {
            aviso("Seleccione una sección antes de quitar una asignación.");
            return;
        }
        Opcion seccion = (Opcion) seccionAsignaciones.getSelectedItem();
        JComboBox<Opcion> asignatura = opciones(Catalogo.ASIGNATURAS);
        formulario("Quitar asignación", "Quitar asignación", () -> {
            int asignaturaId = requerido(asignatura, "una asignatura");
            return () -> controlador.quitarAsignacion(seccion.id(), asignaturaId);
        }, () -> {
            asignaciones.mostrar(List.of());
            if (id(seccionAsignaciones) != null) {
                consultarAsignaciones();
            }
        }, new Campo("Sección", new JLabel("Seleccionada: " + seccion.texto())),
                new Campo("Asignatura", asignatura));
    }

    private void campoSimple(String titulo, String nombre, Consumer<String> guardar) {
        JTextField campo = texto();
        formulario(titulo, () -> {
            String valor = requerido(campo, "el nombre");
            return () -> guardar.accept(valor);
        }, this::actualizarCatalogos, new Campo(nombre, campo));
    }

    private void estadoPeriodo() {
        JComboBox<Opcion> periodo = opciones(Catalogo.PERIODOS);
        JComboBox<String> accion = new JComboBox<>(new String[]{"Cerrar período", "Abrir período"});
        formulario("Cambiar estado del período", () -> {
            int periodoId = requerido(periodo, "un período");
            boolean abierto = accion.getSelectedIndex() == 1;
            return () -> controlador.cambiarEstadoPeriodo(periodoId, abierto);
        }, this::actualizarCatalogos, new Campo("Período", periodo), new Campo("Acción", accion));
    }

    private void nuevoMaestro() {
        JTextField nombre = texto();
        JTextField especialidad = texto();
        formulario("Nuevo docente", () -> {
            String docente = requerido(nombre, "el nombre");
            String area = requerido(especialidad, "la especialidad");
            return () -> controlador.crearMaestro(docente, area);
        }, this::actualizarCatalogos, new Campo("Nombre", nombre),
                new Campo("Especialidad", especialidad));
    }

    private void nuevaSeccion() {
        JTextField nombre = texto();
        JTextField cupo = texto();
        JComboBox<Opcion> grado = opciones(Catalogo.GRADOS);
        JComboBox<Opcion> jornada = opciones(Catalogo.JORNADAS);
        JComboBox<Opcion> periodo = opciones(Catalogo.PERIODOS);
        JComboBox<Opcion> maestro = opciones(Catalogo.MAESTROS);
        formulario("Nueva sección", () -> {
            String seccion = requerido(nombre, "el nombre de la sección");
            int gradoId = requerido(grado, "un grado");
            int jornadaId = requerido(jornada, "una jornada");
            int periodoId = requerido(periodo, "un período");
            int maestroId = requerido(maestro, "un maestro responsable");
            int capacidad = cupo(cupo);
            return () -> controlador.crearSeccion(gradoId, jornadaId, periodoId, maestroId,
                    seccion, capacidad);
        }, this::actualizarCatalogos, new Campo("Nombre", nombre), new Campo("Grado", grado),
                new Campo("Jornada", jornada), new Campo("Período", periodo),
                new Campo("Maestro responsable", maestro), new Campo("Cupo", cupo));
    }

    private void crearAsignacion() {
        JComboBox<Opcion> seccion = opciones(Catalogo.SECCIONES);
        JComboBox<Opcion> asignatura = opciones(Catalogo.ASIGNATURAS);
        JComboBox<Opcion> maestro = opciones(Catalogo.MAESTROS);
        formulario("Asignar docente", () -> {
            int seccionId = requerido(seccion, "una sección");
            int asignaturaId = requerido(asignatura, "una asignatura");
            int maestroId = requerido(maestro, "un docente");
            return () -> controlador.asignar(seccionId, asignaturaId, maestroId);
        }, null, new Campo("Sección", seccion), new Campo("Asignatura", asignatura),
                new Campo("Docente", maestro));
    }

    private void cambiarCupo() {
        JComboBox<Opcion> seccion = opciones(Catalogo.SECCIONES);
        JTextField capacidad = texto();
        formulario("Cambiar cupo de la sección", () -> {
            int seccionId = requerido(seccion, "una sección");
            int nuevoCupo = cupo(capacidad);
            return () -> controlador.actualizarCupo(seccionId, nuevoCupo);
        }, null, new Campo("Sección", seccion), new Campo("Nuevo cupo", capacidad));
    }

    private void consultarMatriculas() {
        Integer periodo = id(periodoMatriculas);
        Integer grado = id(gradoMatriculas);
        Integer seccion = id(seccionMatriculas);
        consultar(matriculas, () -> controlador.matriculados(periodo, grado, seccion));
    }

    private void consultarDirectorio() {
        Integer alumno = id(alumnoDirectorio);
        if (alumno == null) {
            aviso("Seleccione un alumno.");
            return;
        }
        consultar(directorio, () -> controlador.directorio(alumno));
    }

    private void actualizarDirectorio() {
        if (id(alumnoDirectorio) != null) {
            consultarDirectorio();
        }
    }

    private void consultarCupos() {
        Integer periodo = id(periodoCupos);
        consultar(cupos, () -> controlador.cupos(periodo));
    }

    private void consultarAsignaciones() {
        Integer seccion = id(seccionAsignaciones);
        if (seccion == null) {
            aviso("Seleccione una sección.");
            return;
        }
        consultar(asignaciones, () -> controlador.asignaciones(seccion));
    }

    private void consultarHistorial() {
        Integer alumno = id(alumnoHistorial);
        if (alumno == null) {
            aviso("Seleccione un alumno.");
            return;
        }
        consultar(historial, () -> controlador.historial(alumno));
    }

    private void consultar(Tabla destino, Supplier<List<Object[]>> consulta) {
        trabajar("Consultando…", "No se pudo completar la consulta.", consulta, filas -> {
            destino.mostrar(filas);
            if (destino == matriculas) {
                totalMatriculas.setText(Integer.toString(filas.size()));
                long secciones = filas.stream()
                        .map(fila -> List.of(fila[3], fila[4], fila[5], fila[6])).distinct().count();
                totalSecciones.setText(Long.toString(secciones));
                long grados = filas.stream().map(fila -> fila[4]).distinct().count();
                totalGrados.setText(Long.toString(grados));
            }
            estado.setText(filas.isEmpty() ? "Sin resultados." : "Registros encontrados: " + filas.size());
        }, this::aviso);
    }

    private void actualizarCatalogos() {
        cargarCatalogos(null);
    }

    private void cargarCatalogos(Runnable alTerminar) {
        trabajar("Cargando catálogos…", "No se pudieron actualizar los catálogos.", () -> {
            Map<Catalogo, List<Opcion>> datos = new EnumMap<>(Catalogo.class);
            for (Catalogo catalogo : Catalogo.values()) {
                datos.put(catalogo, controlador.listar(catalogo));
            }
            return datos;
        }, datos -> {
            catalogos.putAll(datos);
            for (Filtro filtro : filtros) {
                llenar(filtro.cuadro(), filtro.catalogo(), filtro.inicial());
            }
            mostrarCatalogo();
            estado.setText("Datos actualizados.");
            if (alTerminar != null) {
                alTerminar.run();
            }
        }, this::aviso);
    }

    private void mostrarCatalogo() {
        Catalogo tipo = tiposCatalogo.get(tipoCatalogo.getSelectedIndex());
        listaCatalogo.setListData(catalogos.getOrDefault(tipo, List.of()).toArray(Opcion[]::new));
    }

    private <T> void trabajar(String mensaje, String fallo, Supplier<T> trabajo,
            Consumer<T> alTerminar, Consumer<String> alFallar) {
        if (ocupado) {
            return;
        }
        ocupado = true;
        estado.setText(mensaje);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return trabajo.get();
            }

            @Override
            protected void done() {
                ocupado = false;
                setCursor(Cursor.getDefaultCursor());
                try {
                    alTerminar.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    estado.setText("Se interrumpió la operación.");
                } catch (ExecutionException ex) {
                    estado.setText(fallo);
                    Throwable causa = ex.getCause();
                    alFallar.accept(causa instanceof IllegalArgumentException && causa.getMessage() != null
                            ? causa.getMessage() : "Ocurrió un error al procesar la operación.");
                }
            }
        }.execute();
    }

    private void formulario(String titulo, Supplier<Runnable> preparar, Runnable alGuardar,
            Campo... campos) {
        formulario(titulo, null, preparar, alGuardar, campos);
    }

    private void formulario(String titulo, String accionDestructiva, Supplier<Runnable> preparar,
            Runnable alGuardar, Campo... campos) {
        JPanel entrada = new JPanel(new GridBagLayout());
        for (int i = 0; i < campos.length; i++) {
            Campo campo = campos[i];
            GridBagConstraints etiqueta = new GridBagConstraints();
            etiqueta.gridx = 0;
            etiqueta.gridy = i;
            etiqueta.anchor = GridBagConstraints.LINE_START;
            etiqueta.insets = new Insets(4, 0, 4, 14);
            entrada.add(etiqueta(campo.nombre(), campo.componente()), etiqueta);

            GridBagConstraints control = new GridBagConstraints();
            control.gridx = 1;
            control.gridy = i;
            control.weightx = 1;
            control.fill = GridBagConstraints.HORIZONTAL;
            control.insets = new Insets(4, 0, 4, 0);
            entrada.add(campo.componente(), control);
        }
        mostrarFormulario(titulo, entrada, accionDestructiva, preparar, alGuardar);
    }

    private void mostrarFormulario(String titulo, JPanel entrada, String accionDestructiva,
            Supplier<Runnable> preparar, Runnable alGuardar) {
        boolean destructiva = accionDestructiva != null;
        Object[] botones = {destructiva ? accionDestructiva : "Confirmar", "Volver"};
        while (JOptionPane.showOptionDialog(this, entrada, titulo, JOptionPane.OK_CANCEL_OPTION,
                destructiva ? JOptionPane.WARNING_MESSAGE : JOptionPane.PLAIN_MESSAGE, null,
                botones, botones[destructiva ? 1 : 0]) == 0) {
            try {
                guardarCambios(preparar.get(), alGuardar, mensaje -> {
                    aviso(mensaje);
                    mostrarFormulario(titulo, entrada, accionDestructiva, preparar, alGuardar);
                });
                return;
            } catch (IllegalArgumentException ex) {
                aviso(ex.getMessage());
            }
        }
    }

    private void confirmarEliminacion(String titulo, String[] mensaje, Runnable eliminar,
            Runnable alEliminar) {
        Object[] botones = {"Volver", "Eliminar definitivamente"};
        if (JOptionPane.showOptionDialog(this, mensaje, titulo, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, botones, botones[0]) == 1) {
            guardarCambios(eliminar, alEliminar, this::aviso);
        }
    }

    private void guardarCambios(Runnable guardar, Runnable alGuardar, Consumer<String> alFallar) {
        trabajar("Guardando…", "No se pudo confirmar el cambio.", () -> {
            guardar.run();
            return null;
        }, ignorado -> {
            estado.setText("Cambios guardados.");
            if (alGuardar != null) {
                alGuardar.run();
            }
        }, alFallar);
    }

    private JButton boton(String texto, Runnable accion) {
        return prepararBoton(new JButton(texto), accion);
    }

    private JButton boton(String texto, Runnable accion, EstiloBoton estilo) {
        return prepararBoton(new BotonAccion(texto, estilo), accion);
    }

    private JButton prepararBoton(JButton boton, Runnable accion) {
        boton.addActionListener(e -> {
            if (!ocupado) {
                accion.run();
            }
        });
        return boton;
    }

    private void aviso(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Matrícula escolar", JOptionPane.WARNING_MESSAGE);
    }

    private JComboBox<Opcion> filtro(Catalogo catalogo, String inicial) {
        JComboBox<Opcion> cuadro = cuadroOpciones(157);
        cuadro.addItem(new Opcion(-1, inicial));
        filtros.add(new Filtro(cuadro, catalogo, inicial));
        return cuadro;
    }

    private JComboBox<Opcion> opciones(Catalogo catalogo) {
        JComboBox<Opcion> cuadro = cuadroOpciones(285);
        llenar(cuadro, catalogo, SELECCIONAR);
        return cuadro;
    }

    private JComboBox<Opcion> cuadroOpciones(int ancho) {
        JComboBox<Opcion> cuadro = new JComboBox<>();
        cuadro.setPreferredSize(new Dimension(ancho, cuadro.getPreferredSize().height));
        cuadro.setToolTipText(SELECCIONAR);
        cuadro.addActionListener(e -> {
            Object opcion = cuadro.getSelectedItem();
            cuadro.setToolTipText(opcion == null ? SELECCIONAR : opcion.toString());
        });
        return cuadro;
    }

    private void llenar(JComboBox<Opcion> cuadro, Catalogo catalogo, String inicial) {
        Integer anterior = id(cuadro);
        cuadro.removeAllItems();
        cuadro.addItem(new Opcion(-1, inicial));
        for (Opcion opcion : catalogos.getOrDefault(catalogo, List.of())) {
            cuadro.addItem(opcion);
        }
        seleccionar(cuadro, anterior);
    }

    private static void seleccionar(JComboBox<Opcion> cuadro, Integer id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < cuadro.getItemCount(); i++) {
            if (cuadro.getItemAt(i).id() == id) {
                cuadro.setSelectedIndex(i);
                return;
            }
        }
    }

    private static Integer id(JComboBox<Opcion> cuadro) {
        Opcion opcion = (Opcion) cuadro.getSelectedItem();
        return opcion == null || opcion.id() < 0 ? null : opcion.id();
    }

    private static int requerido(JComboBox<Opcion> cuadro, String nombre) {
        Integer valor = id(cuadro);
        if (valor == null) {
            throw new IllegalArgumentException("Seleccione " + nombre + ".");
        }
        return valor;
    }

    private static String requerido(JTextField campo, String nombre) {
        String valor = campo.getText().trim();
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("Escriba " + nombre + ".");
        }
        return valor;
    }

    private static int cupo(JTextField campo) {
        try {
            int valor = Integer.parseInt(campo.getText().trim());
            if (valor > 0) {
                return valor;
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El cupo debe ser un entero mayor que cero.");
        }
        throw new IllegalArgumentException("El cupo debe ser mayor que cero.");
    }

    private static JTextField texto() {
        return new JTextField(24);
    }

    private static JLabel etiqueta(String texto, JComponent control) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(control);
        return etiqueta;
    }

    private static JPanel indicador(JLabel valor, String nombre) {
        valor.setFont(valor.getFont().deriveFont(Font.BOLD, 19f));
        valor.setForeground(VERDE_OSCURO);
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setForeground(new Color(40, 87, 64));
        JPanel caja = new JPanel(new BorderLayout(11, 0));
        caja.setBackground(new Color(248, 252, 249));
        caja.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 3, 1, 1, BORDE_SUAVE),
                BorderFactory.createEmptyBorder(4, 11, 4, 11)));
        caja.add(valor, BorderLayout.WEST);
        caja.add(etiqueta, BorderLayout.CENTER);
        return caja;
    }

    private static JPanel barra(Component... elementos) {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEADING, 7, 3));
        barra.setOpaque(false);
        for (Component elemento : elementos) {
            barra.add(elemento);
        }
        return barra;
    }

    private static JPanel filas(Component superior, Component inferior) {
        JPanel filas = new JPanel(new BorderLayout(0, 6));
        filas.setOpaque(false);
        filas.add(superior, BorderLayout.NORTH);
        filas.add(inferior, BorderLayout.CENTER);
        return filas;
    }

    private static JPanel panel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(FONDO_CONTENIDO);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 9, 7, 9));
        return panel;
    }

    private static JPanel panelTabla(JPanel cabecera, Tabla tabla) {
        JPanel contenido = panel();
        contenido.add(cabecera, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(tabla.tabla);
        desplazamiento.setBorder(BorderFactory.createLineBorder(BORDE_SUAVE));
        contenido.add(desplazamiento, BorderLayout.CENTER);
        return contenido;
    }

    private record Campo(String nombre, JComponent componente) {
    }

    private record Filtro(JComboBox<Opcion> cuadro, Catalogo catalogo, String inicial) {
    }

    private enum EstiloBoton {
        PRIMARIO(new Color(15, 108, 68), new Color(14, 92, 59), Color.WHITE, new Color(15, 108, 68)),
        SECUNDARIO(new Color(232, 244, 236), new Color(212, 236, 223), VERDE_OSCURO, new Color(164, 204, 181)),
        CANCELAR(new Color(254, 241, 236), new Color(249, 222, 214), new Color(126, 45, 44), new Color(230, 185, 174));

        private final Color fondo;
        private final Color resaltado;
        private final Color texto;
        private final Color borde;

        EstiloBoton(Color fondo, Color resaltado, Color texto, Color borde) {
            this.fondo = fondo;
            this.resaltado = resaltado;
            this.texto = texto;
            this.borde = borde;
        }
    }

    private static final class BotonAccion extends JButton {
        private final EstiloBoton estilo;

        BotonAccion(String texto, EstiloBoton estilo) {
            super(texto);
            this.estilo = estilo;
            setForeground(estilo.texto);
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(5, 11, 5, 11));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            Graphics2D dibujo = (Graphics2D) graficos.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean resaltar = getModel().isRollover() || getModel().isArmed();
                dibujo.setColor(resaltar ? estilo.resaltado : estilo.fondo);
                dibujo.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
                dibujo.setColor(estilo.borde);
                dibujo.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                if (hasFocus()) {
                    dibujo.setColor(estilo.texto);
                    dibujo.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 7, 7);
                }
            } finally {
                dibujo.dispose();
            }
            super.paintComponent(graficos);
        }
    }

    private static final class FondoVerde extends JPanel {
        FondoVerde() {
            super(new BorderLayout(0, 10));
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            Graphics2D dibujo = (Graphics2D) graficos.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setPaint(new GradientPaint(0, 0, VERDE_OSCURO, getWidth(), getHeight(), VERDE_CLARO));
                dibujo.fillRect(0, 0, getWidth(), getHeight());

                dibujo.setColor(new Color(255, 255, 255, 12));
                dibujo.fillOval(getWidth() - 200, -150, 400, 400);
                dibujo.fillOval(-250, getHeight() - 220, 500, 500);
                dibujo.setColor(new Color(255, 255, 255, 34));
                dibujo.drawOval(getWidth() - 240, -170, 480, 480);
                dibujo.drawOval(-280, getHeight() - 240, 560, 560);
            } finally {
                dibujo.dispose();
            }
        }
    }

    private static final class PanelCristal extends JPanel {
        PanelCristal(LayoutManager disposicion) {
            super(disposicion);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            Graphics2D dibujo = (Graphics2D) graficos.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 51),
                        0, Math.max(1, getHeight()), new Color(255, 255, 255, 16)));
                dibujo.fillRoundRect(0, 0, getWidth(), getHeight(), 23, 23);
                dibujo.setColor(new Color(255, 255, 255, 86));
                dibujo.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 23, 23);
            } finally {
                dibujo.dispose();
            }
        }
    }

    private static final class Tabla {
        private final DefaultTableModel modelo;
        private final JTable tabla;
        private final TableRowSorter<DefaultTableModel> ordenador;

        Tabla(String... columnas) {
            modelo = new DefaultTableModel(columnas, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };
            tabla = new JTable(modelo);
            ordenador = new TableRowSorter<>(modelo);
            tabla.setRowSorter(ordenador);
            tabla.setFillsViewportHeight(true);
            tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            tabla.setSelectionBackground(FILA_SELECCIONADA);
            tabla.setSelectionForeground(VERDE_OSCURO);
            tabla.setShowVerticalLines(false);
            tabla.setGridColor(new Color(225, 236, 230));
            tabla.setRowHeight(24);
            tabla.getTableHeader().setReorderingAllowed(false);
            tabla.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable tabla, Object valor,
                        boolean seleccionada, boolean foco, int fila, int columna) {
                    super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
                    setFont(tabla.getTableHeader().getFont().deriveFont(Font.BOLD));
                    setBackground(CABECERA_TABLA);
                    setForeground(VERDE_OSCURO);
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE_SUAVE),
                            BorderFactory.createEmptyBorder(4, 7, 4, 7)));
                    setHorizontalTextPosition(LEADING);
                    setIcon(indicadorOrden(tabla, columna));
                    return this;
                }
            });
            for (int i = 0; i < columnas.length; i++) {
                Font fuente = tabla.getTableHeader().getFont().deriveFont(Font.BOLD);
                int etiqueta = tabla.getTableHeader().getFontMetrics(fuente).stringWidth(columnas[i]);
                tabla.getColumnModel().getColumn(i).setMinWidth(etiqueta + 17);
                ancho(i, Math.max(65, etiqueta + 23));
            }
            tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable tabla, Object valor,
                        boolean seleccionada, boolean foco, int fila, int columna) {
                    super.getTableCellRendererComponent(tabla, valor, seleccionada, foco, fila, columna);
                    if (!seleccionada) {
                        setBackground(fila % 2 == 0 ? Color.WHITE : FILA_ALTERNA);
                    }
                    setBorder(BorderFactory.createCompoundBorder(getBorder(),
                            BorderFactory.createEmptyBorder(0, 6, 0, 6)));
                    return this;
                }

                @Override
                protected void setValue(Object valor) {
                    super.setValue(valor instanceof Boolean indicador ? (indicador ? "Sí" : "No")
                            : valor);
                    setToolTipText(getText().isEmpty() ? null : getText());
                }
            });
        }

        private static Icon indicadorOrden(JTable tabla, int columna) {
            List<? extends RowSorter.SortKey> llaves = tabla.getRowSorter().getSortKeys();
            if (llaves.isEmpty() || llaves.get(0).getColumn() != tabla.convertColumnIndexToModel(columna)) {
                return null;
            }
            SortOrder orden = llaves.get(0).getSortOrder();
            if (orden == SortOrder.UNSORTED) {
                return null;
            }
            return UIManager.getIcon(orden == SortOrder.ASCENDING ? "Table.ascendingSortIcon"
                    : "Table.descendingSortIcon");
        }

        void ancho(int columna, int pixels) {
            tabla.getColumnModel().getColumn(columna).setPreferredWidth(pixels);
        }

        void ordenarNumeros(int... columnas) {
            Comparator<Number> porValor = Comparator.comparingLong(Number::longValue);
            for (int columna : columnas) {
                ordenador.setComparator(columna, porValor);
            }
        }

        void mostrar(List<Object[]> filas) {
            modelo.setRowCount(0);
            for (Object[] fila : filas) {
                modelo.addRow(fila);
            }
        }
    }
}
