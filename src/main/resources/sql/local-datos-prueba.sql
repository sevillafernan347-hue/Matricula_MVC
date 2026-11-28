-- Registros ficticios para la primera ejecución en modo local.
INSERT INTO dbo.Grado (nombre)
VALUES ('Primero'), ('Segundo'), ('Tercero'), ('Cuarto'), ('Quinto'), ('Sexto');

INSERT INTO dbo.Jornada (nombre)
VALUES ('Matutina'), ('Vespertina');

INSERT INTO dbo.Periodo (nombre, abierto)
VALUES ('2026', 0), ('2027', 1);

INSERT INTO dbo.Maestro (nombre, especialidad)
VALUES ('Ana Rivera Solís', 'Matemáticas'),
       ('Marcos López Arias', 'Español'),
       ('Elena Duarte Vélez', 'Ciencias Naturales');

INSERT INTO dbo.Asignatura (nombre)
VALUES ('Matemáticas'), ('Español'), ('Ciencias Naturales');

INSERT INTO dbo.Alumno (codigo, nombre)
VALUES ('DEMO-AL-001', 'Lucía Rivera Ávila'), ('DEMO-AL-002', 'Mateo Rivera Ávila');

INSERT INTO dbo.Responsable (identidad, nombre, telefono)
VALUES ('DEMO-RE-001', 'Isabel Ávila Luna', '0000-1001'),
       ('DEMO-RE-002', 'Daniel Rivera Molina', '0000-1002');

INSERT INTO dbo.AlumnoResponsable (alumno_id, responsable_id, parentesco, principal, emergencia)
SELECT a.id, r.id, datos.parentesco, datos.principal, 1
FROM (VALUES ('DEMO-AL-001', 'DEMO-RE-001', 'Madre', 1),
             ('DEMO-AL-002', 'DEMO-RE-001', 'Madre', 1),
             ('DEMO-AL-001', 'DEMO-RE-002', 'Padre', 0)) AS datos(codigo, identidad, parentesco, principal)
JOIN dbo.Alumno AS a ON a.codigo = datos.codigo
JOIN dbo.Responsable AS r ON r.identidad = datos.identidad;

INSERT INTO dbo.Seccion (grado_id, jornada_id, periodo_id, maestro_id, nombre, cupo)
SELECT g.id, j.id, p.id, m.id, datos.nombre, datos.cupo
FROM (VALUES ('Primero', 'Matutina',   '2027', 'Ana Rivera Solís',    'A',  1),
             ('Primero', 'Matutina',   '2027', 'Marcos López Arias', 'B',  3),
             ('Primero', 'Vespertina', '2027', 'Elena Duarte Vélez', 'A',  3),
             ('Segundo', 'Matutina',   '2027', 'Marcos López Arias', 'A', 10),
             ('Tercero', 'Matutina',   '2027', 'Elena Duarte Vélez', 'A', 10),
             ('Cuarto',  'Matutina',   '2027', 'Ana Rivera Solís',    'A', 10),
             ('Quinto',  'Matutina',   '2027', 'Marcos López Arias', 'A', 10),
             ('Sexto',   'Matutina',   '2027', 'Elena Duarte Vélez', 'A', 10),
             ('Primero', 'Matutina',   '2026', 'Ana Rivera Solís',    'A', 10))
    AS datos(grado, jornada, periodo, maestro, nombre, cupo)
JOIN dbo.Grado AS g ON g.nombre = datos.grado
JOIN dbo.Jornada AS j ON j.nombre = datos.jornada
JOIN dbo.Periodo AS p ON p.nombre = datos.periodo
JOIN dbo.Maestro AS m ON m.nombre = datos.maestro;

INSERT INTO dbo.Asignacion (seccion_id, asignatura_id, maestro_id)
SELECT s.id, a.id, m.id
FROM (VALUES ('Matemáticas', 'Ana Rivera Solís'),
             ('Español', 'Marcos López Arias'),
             ('Ciencias Naturales', 'Ana Rivera Solís')) AS datos(asignatura, maestro)
JOIN dbo.Asignatura AS a ON a.nombre = datos.asignatura
JOIN dbo.Maestro AS m ON m.nombre = datos.maestro
CROSS JOIN dbo.Seccion AS s
JOIN dbo.Periodo AS p ON p.id = s.periodo_id
JOIN dbo.Jornada AS j ON j.id = s.jornada_id
JOIN dbo.Grado AS g ON g.id = s.grado_id
WHERE g.nombre = 'Primero' AND j.nombre = 'Matutina' AND p.nombre = '2027' AND s.nombre = 'A';

INSERT INTO dbo.Matricula (alumno_id, periodo_id, seccion_id)
SELECT a.id, p.id, s.id
FROM dbo.Alumno AS a
CROSS JOIN dbo.Seccion AS s
JOIN dbo.Periodo AS p ON p.id = s.periodo_id
JOIN dbo.Jornada AS j ON j.id = s.jornada_id
JOIN dbo.Grado AS g ON g.id = s.grado_id
WHERE a.codigo = 'DEMO-AL-001' AND g.nombre = 'Primero'
    AND j.nombre = 'Matutina' AND p.nombre = '2027' AND p.abierto = 1 AND s.nombre = 'A';

INSERT INTO dbo.HistorialMatricula (matricula_id, seccion_id, evento, motivo)
SELECT m.id, m.seccion_id, 'ALTA', 'Dato ficticio de demostración'
FROM dbo.Matricula AS m
JOIN dbo.Alumno AS a ON a.id = m.alumno_id
JOIN dbo.Periodo AS p ON p.id = m.periodo_id
WHERE a.codigo = 'DEMO-AL-001' AND p.nombre = '2027';
