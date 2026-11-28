:ON ERROR EXIT
-- Ejecutar en modo SQLCMD después de schema.sql. Todos los registros son ficticios.
USE [$(DBNAME)];
GO

SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;

BEGIN TRANSACTION;

DECLARE @bloqueo int;
EXEC @bloqueo = sys.sp_getapplock
    @Resource = N'Matricula_MVC instalacion',
    @LockMode = N'Exclusive',
    @LockOwner = N'Transaction',
    @LockTimeout = 10000;
IF @bloqueo < 0
    THROW 50000, N'La instalación ya se está ejecutando o no pudo adquirir el bloqueo.', 1;

INSERT dbo.Grado (nombre)
SELECT datos.nombre
FROM (VALUES (N'Primero'), (N'Segundo'), (N'Tercero'),
             (N'Cuarto'), (N'Quinto'), (N'Sexto')) AS datos(nombre)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Grado AS g WHERE g.nombre = datos.nombre);

INSERT dbo.Jornada (nombre)
SELECT datos.nombre
FROM (VALUES (N'Matutina'), (N'Vespertina')) AS datos(nombre)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Jornada AS j WHERE j.nombre = datos.nombre);

INSERT dbo.Periodo (nombre, abierto)
SELECT datos.nombre, datos.abierto
FROM (VALUES (N'2026', 0), (N'2027', 1)) AS datos(nombre, abierto)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Periodo AS p WHERE p.nombre = datos.nombre);

INSERT dbo.Maestro (nombre, especialidad)
SELECT datos.nombre, datos.especialidad
FROM (VALUES (N'Ana Rivera Solís', N'Matemáticas'),
             (N'Marcos López Arias', N'Español'),
             (N'Elena Duarte Vélez', N'Ciencias Naturales')) AS datos(nombre, especialidad)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Maestro AS m
    WHERE m.nombre = datos.nombre AND m.especialidad = datos.especialidad
);

INSERT dbo.Asignatura (nombre)
SELECT datos.nombre
FROM (VALUES (N'Matemáticas'), (N'Español'), (N'Ciencias Naturales')) AS datos(nombre)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Asignatura AS a WHERE a.nombre = datos.nombre);

INSERT dbo.Alumno (codigo, nombre)
SELECT datos.codigo, datos.nombre
FROM (VALUES (N'DEMO-AL-001', N'Lucía Rivera Ávila'),
             (N'DEMO-AL-002', N'Mateo Rivera Ávila')) AS datos(codigo, nombre)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Alumno AS a WHERE a.codigo = datos.codigo);

INSERT dbo.Responsable (identidad, nombre, telefono)
SELECT datos.identidad, datos.nombre, datos.telefono
FROM (VALUES (N'DEMO-RE-001', N'Isabel Ávila Luna', N'0000-1001'),
             (N'DEMO-RE-002', N'Daniel Rivera Molina', N'0000-1002')) AS datos(identidad, nombre, telefono)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Responsable AS r WHERE r.identidad = datos.identidad);

INSERT dbo.AlumnoResponsable (alumno_id, responsable_id, parentesco, principal, emergencia)
SELECT a.id, r.id, N'Madre', 1, 1
FROM dbo.Alumno AS a
CROSS JOIN dbo.Responsable AS r
WHERE a.codigo IN (N'DEMO-AL-001', N'DEMO-AL-002')
    AND r.identidad = N'DEMO-RE-001'
    AND NOT EXISTS (
        SELECT 1 FROM dbo.AlumnoResponsable AS ar
        WHERE ar.alumno_id = a.id AND (ar.principal = 1 OR ar.responsable_id = r.id)
    );

INSERT dbo.AlumnoResponsable (alumno_id, responsable_id, parentesco, principal, emergencia)
SELECT a.id, r.id, N'Padre', 0, 1
FROM dbo.Alumno AS a
CROSS JOIN dbo.Responsable AS r
WHERE a.codigo = N'DEMO-AL-001' AND r.identidad = N'DEMO-RE-002'
    AND NOT EXISTS (
        SELECT 1 FROM dbo.AlumnoResponsable AS ar
        WHERE ar.alumno_id = a.id AND ar.responsable_id = r.id
    );

DECLARE @ana int = (
    SELECT MIN(id) FROM dbo.Maestro WHERE nombre = N'Ana Rivera Solís' AND especialidad = N'Matemáticas'
);
DECLARE @marcos int = (
    SELECT MIN(id) FROM dbo.Maestro WHERE nombre = N'Marcos López Arias' AND especialidad = N'Español'
);
DECLARE @elena int = (
    SELECT MIN(id) FROM dbo.Maestro WHERE nombre = N'Elena Duarte Vélez' AND especialidad = N'Ciencias Naturales'
);

INSERT dbo.Seccion (grado_id, jornada_id, periodo_id, maestro_id, nombre, cupo)
SELECT g.id, j.id, p.id, datos.maestro_id, datos.nombre, datos.cupo
FROM (VALUES (N'Primero', N'Matutina',   N'2027', @ana,    N'A',  1),
             (N'Primero', N'Matutina',   N'2027', @marcos, N'B',  3),
             (N'Primero', N'Vespertina', N'2027', @elena,  N'A',  3),
             (N'Segundo', N'Matutina',   N'2027', @marcos, N'A', 10),
             (N'Tercero', N'Matutina',   N'2027', @elena,  N'A', 10),
             (N'Cuarto',  N'Matutina',   N'2027', @ana,    N'A', 10),
             (N'Quinto',  N'Matutina',   N'2027', @marcos, N'A', 10),
             (N'Sexto',   N'Matutina',   N'2027', @elena,  N'A', 10),
             (N'Primero', N'Matutina',   N'2026', @ana,    N'A', 10))
    AS datos(grado, jornada, periodo, maestro_id, nombre, cupo)
JOIN dbo.Grado AS g ON g.nombre = datos.grado
JOIN dbo.Jornada AS j ON j.nombre = datos.jornada
JOIN dbo.Periodo AS p ON p.nombre = datos.periodo
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Seccion AS s
    WHERE s.grado_id = g.id AND s.jornada_id = j.id AND s.periodo_id = p.id AND s.nombre = datos.nombre
);

DECLARE @seccion int;
DECLARE @periodo int;
SELECT @seccion = s.id, @periodo = p.id
FROM dbo.Seccion AS s
JOIN dbo.Periodo AS p ON p.id = s.periodo_id
JOIN dbo.Jornada AS j ON j.id = s.jornada_id
JOIN dbo.Grado AS g ON g.id = s.grado_id
WHERE g.nombre = N'Primero' AND j.nombre = N'Matutina' AND p.nombre = N'2027' AND s.nombre = N'A';

INSERT dbo.Asignacion (seccion_id, asignatura_id, maestro_id)
SELECT @seccion, a.id, datos.maestro_id
FROM (VALUES (N'Matemáticas', @ana), (N'Español', @marcos), (N'Ciencias Naturales', @ana))
    AS datos(asignatura, maestro_id)
JOIN dbo.Asignatura AS a ON a.nombre = datos.asignatura
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Asignacion AS d WHERE d.seccion_id = @seccion AND d.asignatura_id = a.id
);

DECLARE @alumno int = (SELECT id FROM dbo.Alumno WHERE codigo = N'DEMO-AL-001');
DECLARE @abierto bit;
DECLARE @cupo int;

SELECT @abierto = abierto FROM dbo.Periodo WITH (UPDLOCK, HOLDLOCK) WHERE id = @periodo;
SELECT @cupo = cupo FROM dbo.Seccion WITH (UPDLOCK, HOLDLOCK) WHERE id = @seccion;

IF @abierto = 1
    AND EXISTS (
        SELECT 1 FROM dbo.AlumnoResponsable AS ar
        WHERE ar.alumno_id = @alumno AND ar.principal = 1
    )
    AND NOT EXISTS (
        SELECT 1 FROM dbo.Matricula AS m WITH (UPDLOCK, HOLDLOCK)
        JOIN dbo.Seccion AS s ON s.id = m.seccion_id
        WHERE m.alumno_id = @alumno AND s.periodo_id = @periodo
    )
    AND @cupo > (
        SELECT COUNT(*) FROM dbo.Matricula WITH (UPDLOCK, HOLDLOCK)
        WHERE seccion_id = @seccion AND activa = 1
    )
BEGIN
    INSERT dbo.Matricula (alumno_id, seccion_id) VALUES (@alumno, @seccion);

    DECLARE @matricula int = CONVERT(int, SCOPE_IDENTITY());
    INSERT dbo.HistorialMatricula (matricula_id, seccion_id, evento, motivo)
    VALUES (@matricula, @seccion, N'ALTA', N'Dato ficticio de prueba');
END;

COMMIT TRANSACTION;
GO
