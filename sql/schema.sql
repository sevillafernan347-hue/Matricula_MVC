:ON ERROR EXIT
-- Ejecutar en modo SQLCMD. DBNAME se recibe mediante -v.
USE master;
GO

DECLARE @nombreBase sysname = N'$(DBNAME)';
IF DB_ID(@nombreBase) IS NULL
BEGIN
    DECLARE @crearBase nvarchar(300) = N'CREATE DATABASE ' + QUOTENAME(@nombreBase);
    EXEC sys.sp_executesql @crearBase;
END;
GO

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

IF OBJECT_ID(N'dbo.Grado', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Grado (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Grado PRIMARY KEY,
        nombre nvarchar(40) NOT NULL CONSTRAINT UQ_Grado_nombre UNIQUE,
        CONSTRAINT CK_Grado_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Jornada', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Jornada (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Jornada PRIMARY KEY,
        nombre nvarchar(40) NOT NULL CONSTRAINT UQ_Jornada_nombre UNIQUE,
        CONSTRAINT CK_Jornada_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Periodo', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Periodo (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Periodo PRIMARY KEY,
        nombre nvarchar(40) NOT NULL CONSTRAINT UQ_Periodo_nombre UNIQUE,
        abierto bit NOT NULL CONSTRAINT DF_Periodo_abierto DEFAULT (0),
        CONSTRAINT CK_Periodo_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Maestro', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Maestro (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Maestro PRIMARY KEY,
        nombre nvarchar(100) NOT NULL,
        especialidad nvarchar(80) NOT NULL,
        CONSTRAINT CK_Maestro_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0),
        CONSTRAINT CK_Maestro_especialidad CHECK (LEN(LTRIM(RTRIM(especialidad))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Asignatura', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Asignatura (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Asignatura PRIMARY KEY,
        nombre nvarchar(80) NOT NULL CONSTRAINT UQ_Asignatura_nombre UNIQUE,
        CONSTRAINT CK_Asignatura_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Alumno', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Alumno (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Alumno PRIMARY KEY,
        codigo nvarchar(25) NOT NULL CONSTRAINT UQ_Alumno_codigo UNIQUE,
        nombre nvarchar(100) NOT NULL,
        CONSTRAINT CK_Alumno_codigo CHECK (LEN(LTRIM(RTRIM(codigo))) > 0),
        CONSTRAINT CK_Alumno_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Responsable', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Responsable (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Responsable PRIMARY KEY,
        identidad nvarchar(25) NOT NULL CONSTRAINT UQ_Responsable_identidad UNIQUE,
        nombre nvarchar(100) NOT NULL,
        telefono nvarchar(35) NOT NULL,
        CONSTRAINT CK_Responsable_identidad CHECK (LEN(LTRIM(RTRIM(identidad))) > 0),
        CONSTRAINT CK_Responsable_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0),
        CONSTRAINT CK_Responsable_telefono CHECK (LEN(LTRIM(RTRIM(telefono))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.AlumnoResponsable', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.AlumnoResponsable (
        alumno_id int NOT NULL,
        responsable_id int NOT NULL,
        parentesco nvarchar(40) NOT NULL,
        principal bit NOT NULL CONSTRAINT DF_AlumnoResponsable_principal DEFAULT (0),
        emergencia bit NOT NULL CONSTRAINT DF_AlumnoResponsable_emergencia DEFAULT (0),
        CONSTRAINT PK_AlumnoResponsable PRIMARY KEY (alumno_id, responsable_id),
        CONSTRAINT FK_AlumnoResponsable_Alumno FOREIGN KEY (alumno_id)
            REFERENCES dbo.Alumno (id),
        CONSTRAINT FK_AlumnoResponsable_Responsable FOREIGN KEY (responsable_id)
            REFERENCES dbo.Responsable (id),
        CONSTRAINT CK_AlumnoResponsable_parentesco CHECK (LEN(LTRIM(RTRIM(parentesco))) > 0)
    );
END;

IF OBJECT_ID(N'dbo.Seccion', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Seccion (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Seccion PRIMARY KEY,
        grado_id int NOT NULL,
        jornada_id int NOT NULL,
        periodo_id int NOT NULL,
        maestro_id int NOT NULL,
        nombre nvarchar(30) NOT NULL,
        cupo int NOT NULL,
        CONSTRAINT UQ_Seccion_grado_jornada_periodo_nombre
            UNIQUE (grado_id, jornada_id, periodo_id, nombre),
        CONSTRAINT UQ_Seccion_periodo_id UNIQUE (periodo_id, id),
        CONSTRAINT FK_Seccion_Grado FOREIGN KEY (grado_id) REFERENCES dbo.Grado (id),
        CONSTRAINT FK_Seccion_Jornada FOREIGN KEY (jornada_id) REFERENCES dbo.Jornada (id),
        CONSTRAINT FK_Seccion_Periodo FOREIGN KEY (periodo_id) REFERENCES dbo.Periodo (id),
        CONSTRAINT FK_Seccion_Maestro FOREIGN KEY (maestro_id) REFERENCES dbo.Maestro (id),
        CONSTRAINT CK_Seccion_nombre CHECK (LEN(LTRIM(RTRIM(nombre))) > 0),
        CONSTRAINT CK_Seccion_cupo CHECK (cupo > 0)
    );
END;

IF OBJECT_ID(N'dbo.Asignacion', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Asignacion (
        seccion_id int NOT NULL,
        asignatura_id int NOT NULL,
        maestro_id int NOT NULL,
        CONSTRAINT PK_Asignacion PRIMARY KEY (seccion_id, asignatura_id),
        CONSTRAINT FK_Asignacion_Seccion FOREIGN KEY (seccion_id) REFERENCES dbo.Seccion (id),
        CONSTRAINT FK_Asignacion_Asignatura FOREIGN KEY (asignatura_id) REFERENCES dbo.Asignatura (id),
        CONSTRAINT FK_Asignacion_Maestro FOREIGN KEY (maestro_id) REFERENCES dbo.Maestro (id)
    );
END;

IF OBJECT_ID(N'dbo.Matricula', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Matricula (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_Matricula PRIMARY KEY,
        alumno_id int NOT NULL,
        seccion_id int NOT NULL,
        activa bit NOT NULL CONSTRAINT DF_Matricula_activa DEFAULT (1),
        fecha datetime2 NOT NULL CONSTRAINT DF_Matricula_fecha DEFAULT (SYSDATETIME()),
        cancelada_en datetime2 NULL,
        CONSTRAINT FK_Matricula_Alumno FOREIGN KEY (alumno_id) REFERENCES dbo.Alumno (id),
        CONSTRAINT FK_Matricula_Seccion FOREIGN KEY (seccion_id) REFERENCES dbo.Seccion (id),
        CONSTRAINT CK_Matricula_cancelacion CHECK (
            (activa = 1 AND cancelada_en IS NULL) OR (activa = 0 AND cancelada_en IS NOT NULL)
        )
    );
END;

IF OBJECT_ID(N'dbo.HistorialMatricula', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.HistorialMatricula (
        id int IDENTITY(1, 1) NOT NULL CONSTRAINT PK_HistorialMatricula PRIMARY KEY,
        matricula_id int NOT NULL,
        seccion_id int NOT NULL,
        evento nvarchar(20) NOT NULL,
        fecha datetime2 NOT NULL CONSTRAINT DF_HistorialMatricula_fecha DEFAULT (SYSDATETIME()),
        motivo nvarchar(200) NULL,
        CONSTRAINT FK_HistorialMatricula_Matricula FOREIGN KEY (matricula_id)
            REFERENCES dbo.Matricula (id),
        CONSTRAINT FK_HistorialMatricula_Seccion FOREIGN KEY (seccion_id)
            REFERENCES dbo.Seccion (id),
        CONSTRAINT CK_HistorialMatricula_evento CHECK (evento IN (N'ALTA', N'CORRECCION', N'CANCELACION'))
    );
END;

-- Actualiza instalaciones anteriores. El período se conserva en la sección.
IF COL_LENGTH(N'dbo.Matricula', N'periodo_id') IS NOT NULL
BEGIN
    IF EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE object_id = OBJECT_ID(N'dbo.Matricula') AND name = N'UX_Matricula_activa'
    )
        DROP INDEX UX_Matricula_activa ON dbo.Matricula;
    IF OBJECT_ID(N'dbo.FK_Matricula_Seccion_Periodo', N'F') IS NOT NULL
        ALTER TABLE dbo.Matricula DROP CONSTRAINT FK_Matricula_Seccion_Periodo;
    IF OBJECT_ID(N'dbo.FK_Matricula_Seccion', N'F') IS NULL
        ALTER TABLE dbo.Matricula ADD CONSTRAINT FK_Matricula_Seccion
            FOREIGN KEY (seccion_id) REFERENCES dbo.Seccion (id);
    ALTER TABLE dbo.Matricula DROP COLUMN periodo_id;
END;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.AlumnoResponsable') AND name = N'UX_AlumnoResponsable_principal'
)
    CREATE UNIQUE INDEX UX_AlumnoResponsable_principal
        ON dbo.AlumnoResponsable (alumno_id) WHERE principal = 1;

IF OBJECT_ID(N'dbo.MatriculaActivaPorPeriodo', N'V') IS NULL
    EXEC(N'CREATE VIEW dbo.MatriculaActivaPorPeriodo WITH SCHEMABINDING AS
        SELECT m.alumno_id, s.periodo_id
        FROM dbo.Matricula AS m
        JOIN dbo.Seccion AS s ON s.id = m.seccion_id
        WHERE m.activa = 1;');

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.MatriculaActivaPorPeriodo')
        AND name = N'UX_MatriculaActivaPorPeriodo'
)
    CREATE UNIQUE CLUSTERED INDEX UX_MatriculaActivaPorPeriodo
        ON dbo.MatriculaActivaPorPeriodo (alumno_id, periodo_id);

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.Matricula') AND name = N'IX_Matricula_seccion_activa'
)
    CREATE INDEX IX_Matricula_seccion_activa ON dbo.Matricula (seccion_id, activa);

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.HistorialMatricula') AND name = N'IX_HistorialMatricula_matricula'
)
    CREATE INDEX IX_HistorialMatricula_matricula ON dbo.HistorialMatricula (matricula_id, fecha, id);

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.Matricula') AND name = N'IX_Matricula_alumno'
)
    CREATE INDEX IX_Matricula_alumno ON dbo.Matricula (alumno_id, id);

EXEC(N'CREATE OR ALTER PROCEDURE dbo.EliminarExpedienteAlumno
    @alumnoId int
AS
BEGIN
    SET NOCOUNT ON;
    IF CONVERT(int, SESSIONPROPERTY(''ANSI_NULLS'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''ANSI_PADDING'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''ANSI_WARNINGS'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''ARITHABORT'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''CONCAT_NULL_YIELDS_NULL'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''QUOTED_IDENTIFIER'')) <> 1
        OR CONVERT(int, SESSIONPROPERTY(''NUMERIC_ROUNDABORT'')) <> 0
        THROW 50132, N''La sesión no está configurada para modificar la vista indexada de matrícula.'', 1;

    SET XACT_ABORT ON;

    BEGIN TRY
        BEGIN TRANSACTION;

        IF NOT EXISTS (
            SELECT 1 FROM dbo.Alumno WITH (XLOCK, HOLDLOCK, ROWLOCK, INDEX(PK_Alumno))
            WHERE id = @alumnoId
        )
            THROW 50131, N''El alumno seleccionado ya no existe.'', 1;

        -- Conservar la sección obliga a bloquear también la fila de la matrícula.
        -- Así se serializa el borrado con cambios de sección o del historial.
        DECLARE @expediente table (id int PRIMARY KEY, seccion_id int NOT NULL);
        INSERT @expediente (id, seccion_id)
        SELECT id, seccion_id FROM dbo.Matricula WITH (XLOCK, HOLDLOCK, ROWLOCK, INDEX(IX_Matricula_alumno), FORCESEEK)
        WHERE alumno_id = @alumnoId;

        DELETE h FROM dbo.HistorialMatricula AS h
        JOIN @expediente AS e ON e.id = h.matricula_id;

        DELETE m FROM dbo.Matricula AS m
        JOIN @expediente AS e ON e.id = m.id AND e.seccion_id = m.seccion_id;

        DELETE FROM dbo.AlumnoResponsable WHERE alumno_id = @alumnoId;
        DELETE FROM dbo.Alumno WHERE id = @alumnoId;

        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
        THROW;
    END CATCH;
END;');

IF DATABASE_PRINCIPAL_ID(N'MatriculaOperador') IS NULL
    CREATE ROLE MatriculaOperador AUTHORIZATION dbo;

GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Grado TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Jornada TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Periodo TO MatriculaOperador;
GRANT UPDATE (abierto) ON OBJECT::dbo.Periodo TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Maestro TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Asignatura TO MatriculaOperador;
GRANT SELECT, INSERT ON OBJECT::dbo.Alumno TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Responsable TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.AlumnoResponsable TO MatriculaOperador;
GRANT UPDATE (parentesco, principal, emergencia) ON OBJECT::dbo.AlumnoResponsable TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Seccion TO MatriculaOperador;
GRANT UPDATE (cupo, maestro_id) ON OBJECT::dbo.Seccion TO MatriculaOperador;
GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.Asignacion TO MatriculaOperador;
GRANT UPDATE (maestro_id) ON OBJECT::dbo.Asignacion TO MatriculaOperador;
GRANT SELECT, INSERT ON OBJECT::dbo.Matricula TO MatriculaOperador;
GRANT UPDATE (seccion_id, activa, cancelada_en) ON OBJECT::dbo.Matricula TO MatriculaOperador;
GRANT SELECT, INSERT ON OBJECT::dbo.HistorialMatricula TO MatriculaOperador;
GRANT EXECUTE ON OBJECT::dbo.EliminarExpedienteAlumno TO MatriculaOperador;

COMMIT TRANSACTION;
GO
