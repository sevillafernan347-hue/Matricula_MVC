# Modelo de datos de matrícula escolar

`sql/schema.sql` define el esquema de SQL Server. Los catálogos tienen su propia tabla y las relaciones de muchos a muchos se guardan en tablas de unión.

## Diagrama entidad-relación

```mermaid
erDiagram
    ALUMNO ||--|{ ALUMNO_RESPONSABLE : tiene
    RESPONSABLE ||--o{ ALUMNO_RESPONSABLE : atiende
    GRADO ||--o{ SECCION : agrupa
    JORNADA ||--o{ SECCION : programa
    PERIODO ||--o{ SECCION : contiene
    MAESTRO ||--o{ SECCION : coordina
    SECCION ||--o{ ASIGNACION : ofrece
    ASIGNATURA ||--o{ ASIGNACION : se_imparte
    MAESTRO ||--o{ ASIGNACION : imparte
    ALUMNO ||--o{ MATRICULA : realiza
    SECCION ||--o{ MATRICULA : recibe
    MATRICULA ||--|{ HISTORIAL_MATRICULA : registra
    SECCION ||--o{ HISTORIAL_MATRICULA : identifica
```

La matrícula obtiene su período a través de la sección. Las cardinalidades mínimas de un encargado por alumno y un evento por matrícula corresponden a las transacciones de la aplicación.

## Diccionario

Los campos `id` son claves primarias enteras generadas por SQL Server. Las columnas que terminan en `_id` también son enteras. El esquema usa `nvarchar` para nombres y códigos, `bit` para indicadores y `datetime2` para fechas.

| Tabla | Campos además de `id`, si corresponde | Claves y reglas |
| --- | --- | --- |
| `Grado` | `nombre` (40) | Nombre único. |
| `Jornada` | `nombre` (40) | Nombre único. |
| `Periodo` | `nombre` (40), `abierto` | Nombre único. El estado abierto controla las nuevas matrículas. |
| `Maestro` | `nombre` (100), `especialidad` (80) | Puede coordinar secciones e impartir distintas asignaturas. |
| `Asignatura` | `nombre` (80) | Nombre único. |
| `Alumno` | `codigo` (25), `nombre` (100) | Código escolar único que se conserva en el reingreso. |
| `Responsable` | `identidad` (25), `nombre` (100), `telefono` (35) | Identidad única para reutilizar el registro. |
| `AlumnoResponsable` | `alumno_id`, `responsable_id`, `parentesco` (40), `principal`, `emergencia` | Clave primaria `(alumno_id, responsable_id)`. Un índice único filtrado limita a un responsable principal por alumno. |
| `Seccion` | `grado_id`, `jornada_id`, `periodo_id`, `maestro_id`, `nombre` (30), `cupo` (entero) | Identificación única por grado, jornada, período y nombre. El cupo es positivo y el docente responsable es obligatorio. |
| `Asignacion` | `seccion_id`, `asignatura_id`, `maestro_id` | Clave primaria `(seccion_id, asignatura_id)`. Un docente por asignatura de una sección. |
| `Matricula` | `alumno_id`, `seccion_id`, `activa`, `fecha`, `cancelada_en` | Una matrícula activa por alumno y período mediante la vista indexada `MatriculaActivaPorPeriodo`. Al cancelar se conserva el registro y se fija la fecha de cancelación. |
| `HistorialMatricula` | `matricula_id`, `seccion_id`, `evento` (20), `fecha`, `motivo` (200) | Eventos `ALTA`, `CORRECCION` y `CANCELACION`. Guarda la sección correspondiente a cada movimiento. |

El modelo de SQL Server mantiene el período en `Seccion`, las fichas de responsables en `Responsable` y el parentesco en la relación `AlumnoResponsable`. Cada atributo describe su clave. La vista indexada obtiene la pareja alumno y período mediante la relación entre matrícula y sección y garantiza su unicidad entre las matrículas activas.

El modelo guarda en una transacción el alumno y su encargado principal, y en otra el cambio de matrícula junto con su evento. La aplicación serializa los cambios por período para verificar el estado, el cupo y la matrícula activa antes de guardar.
