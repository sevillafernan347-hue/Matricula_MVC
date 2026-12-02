:ON ERROR EXIT
-- Catálogos iniciales para empezar a configurar la oferta escolar.
USE [$(DBNAME)];
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

INSERT INTO dbo.Grado (nombre)
SELECT inicial.nombre
FROM (VALUES (N'Primero'), (N'Segundo'), (N'Tercero'), (N'Cuarto'), (N'Quinto'), (N'Sexto')) AS inicial(nombre)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Grado AS g WITH (UPDLOCK, HOLDLOCK) WHERE g.nombre = inicial.nombre
);

INSERT INTO dbo.Jornada (nombre)
SELECT inicial.nombre
FROM (VALUES (N'Matutina'), (N'Vespertina')) AS inicial(nombre)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Jornada AS j WITH (UPDLOCK, HOLDLOCK) WHERE j.nombre = inicial.nombre
);

-- Secretaría de Educación de Honduras, Reglamento del Nivel de Educación Básica, artículos 18 y 19.
INSERT INTO dbo.Asignatura (nombre)
SELECT inicial.nombre
FROM (VALUES (N'Español'), (N'Matemáticas'), (N'Ciencias Naturales'), (N'Ciencias Sociales'),
             (N'Educación Física'), (N'Educación Artística'), (N'Inglés')) AS inicial(nombre)
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Asignatura AS a WITH (UPDLOCK, HOLDLOCK) WHERE a.nombre = inicial.nombre
);

COMMIT TRANSACTION;
GO
