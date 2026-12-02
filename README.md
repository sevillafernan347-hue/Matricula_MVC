# Sistema de Matrícula Escolar

Aplicación de escritorio en Java Swing para gestionar la matrícula de primero a sexto grado. El caso académico se ambienta en el Centro Cultural Sampedrano, San Pedro Sula, Cortés. La aplicación permite registrar alumnos y encargados, configurar secciones y docentes, controlar cupos y consultar el historial.

## Abrir el proyecto

1. Usa **JDK 21 o superior de 64 bits**. En NetBeans, abre `Matricula_MVC` con **File → Open Project** y ejecuta con **Run Project (F6)**.
2. Si prefieres ejecutarlo fuera del IDE, abre PowerShell en la carpeta del proyecto. Compila con `mvn package` si tienes Maven en el PATH, o usa **Clean and Build** en NetBeans. Después abre `Ejecutar.cmd`.
3. La aplicación abre la base `MatriculaEscolarCCS` de SQL Server. Los catálogos iniciales incluyen los grados de primero a sexto, las jornadas matutina y vespertina y un conjunto de asignaturas de los dos primeros ciclos de Educación Básica. En **Configuración**, crea el período escolar, registra al docente responsable y crea la sección con su cupo. En **Alumnos y encargados**, usa **Registrar alumno**. En **Matrículas**, usa **Nueva matrícula** para inscribirlo. [Reglamento del Nivel de Educación Básica de Honduras](https://www.se.gob.hn/media/files/leyes/REGLAMENTO_DEL_NIVEL_DE_EDUCACION_BASICA_1.pdf#page=5)

## Probar el flujo

Carga los datos ficticios en una base de pruebas independiente.

```powershell
sqlcmd -S '.\SQLEXPRESS' -E -C -b -f 65001 -v DBNAME=MatriculaPruebas -i sql/schema.sql
sqlcmd -S '.\SQLEXPRESS' -E -C -b -f 65001 -v DBNAME=MatriculaPruebas -i sql/datos_prueba.sql
$env:MATRICULA_BD = 'MatriculaPruebas'
.\Ejecutar.cmd
```

Con los datos de prueba, el período **2027** está abierto y **2026** está cerrado. En **Consultas → Disponibilidad**, selecciona **2027** y pulsa **Ver cupos**. La sección **Primero A, Matutina** está llena y **Primero B, Matutina** tiene cupos.

1. En **Alumnos y encargados**, selecciona `DEMO-AL-001` y pulsa **Ver encargados**. Puedes registrar un alumno de prueba con otro código y un encargado principal. Para reutilizar un encargado existente, escribe su identidad y deja vacíos los campos de nombre y teléfono del encargado.
2. En **Matrículas → Nueva matrícula**, intenta inscribir a `DEMO-AL-001` en **Primero B, Matutina, 2027**. El sistema rechaza el duplicado porque ya tiene una matrícula activa en ese período.
3. Intenta inscribir a `DEMO-AL-002`, que ya está registrado, en **Primero A, Matutina, 2027**. El sistema rechaza la operación por falta de cupos. Luego inscríbelo en **Primero B, Matutina, 2027** para probar el reingreso.
4. Selecciona la nueva fila en **Matrículas** para corregir su sección o cancelarla. Ingresa el motivo y revisa el resultado en **Consultas → Historial del alumno**.
5. En **Configuración** puedes crear los catálogos, abrir o cerrar períodos y asignar docentes. Usa **Cambiar cupo** para ajustar la capacidad de una sección. Consulta las asignaciones en **Consultas → Asignaciones docentes**.

## Conectar a SQL Server

Se requiere una instancia SQL Server con TCP habilitado. Los siguientes pasos permiten preparar otra instalación.

1. Con una cuenta autorizada para crear la base y sus tablas, abre PowerShell en el proyecto y ejecuta los scripts con `sqlcmd`.

   ```powershell
   sqlcmd -S '.\SQLEXPRESS' -E -C -b -f 65001 -v DBNAME=MatriculaEscolarCCS -i sql/schema.sql
   sqlcmd -S '.\SQLEXPRESS' -E -C -b -f 65001 -v DBNAME=MatriculaEscolarCCS -i sql/catalogos.sql
   ```

2. Para una instancia de uso local, abre **SQL Server Configuration Manager** y habilita TCP/IP. En sus propiedades, establece **Listen All** en **No**. En **IP Addresses**, habilita la entrada de `127.0.0.1`, deja **TCP Dynamic Ports** vacío y establece **TCP Port** en `14333`. Reinicia el servicio cuando tengas autorización. Una conexión por loopback no requiere abrir un puerto en el firewall.
3. Desde la misma sesión de PowerShell, ejecuta la aplicación ya compilada.

   ```powershell
   .\Ejecutar.cmd sqlserver
   ```

| Variable | Uso |
| --- | --- |
| `MATRICULA_SERVIDOR` | Nombre o IP del servidor. Valor predeterminado `127.0.0.1`. |
| `MATRICULA_PUERTO` | Puerto TCP de la instancia. Valor predeterminado `14333`. |
| `MATRICULA_BD` | Base creada con el script. Valor predeterminado `MatriculaEscolarCCS`. |
| `MATRICULA_USUARIO` y `MATRICULA_CLAVE` | Opcionales y se definen juntas. Si se omiten, se usa la cuenta de Windows con la que se ejecuta el programa. |
| `MATRICULA_CONFIAR_CERT_LOCAL` | `true` de forma predeterminada permite un certificado local no validado únicamente en `127.0.0.1` o `::1`. Con `false` se verifica el certificado también en esas direcciones. Cualquier otro servidor siempre requiere la validación del certificado. |

La conexión JDBC usa cifrado. En la base de matrícula, crea un usuario para el inicio de sesión autorizado y agrégalo con `ALTER ROLE MatriculaOperador ADD MEMBER [nombre_usuario];`. Usa ese rol para el trabajo diario y reserva `sysadmin` para la administración del servidor.

Para usar la base de trabajo desde la misma sesión después de una prueba, quita la selección temporal con `Remove-Item Env:MATRICULA_BD`. Si necesitas probar desde un equipo sin SQL Server, `.\Ejecutar.cmd local` abre una base H2 independiente con datos ficticios.

## Eliminar registros

- En **Alumnos y encargados**, selecciona el alumno y pulsa **Eliminar alumno**. La confirmación explica que se borrarán sus matrículas, movimientos y vínculos. Los encargados siguen disponibles. Usa **Cancelar matrícula** cuando quieras conservar el expediente y su historial.
- Para quitar un encargado secundario de un alumno, usa **Quitar vínculo**. Si es el principal, vincula primero a otro encargado como principal. Después puedes eliminar del catálogo a un encargado que haya quedado sin alumnos vinculados.
- En **Configuración → Ver catálogo**, elige el tipo, selecciona el registro y pulsa **Eliminar del catálogo**. La base protege los registros que todavía se usan. Para liberar a un docente, puedes cambiar el responsable de una sección o quitar una asignación desde **Consultas → Asignaciones docentes**.

En una instalación de SQL Server existente, vuelve a ejecutar `sql/schema.sql` para habilitar estas operaciones.

## Verificación

Se compiló el proyecto con Maven y se probaron ambos motores con bases de datos independientes.

| Caso | Resultado comprobado |
| --- | --- |
| Alta de alumno y encargado, parentesco y cambio de principal | El registro se conserva con un solo encargado principal. Un conflicto revierte el alta. |
| Matrícula válida, duplicado, sección llena y período cerrado | Se acepta la matrícula válida y se rechazan los otros tres casos. |
| Ajuste de cupo, corrección, cancelación y reingreso | Se valida la nueva capacidad, se libera el cupo al cancelar y se conservan los movimientos con su motivo. |
| Dos intentos simultáneos por el último cupo | Una matrícula se confirma y la otra recibe el aviso de falta de cupo. |
| Persistencia en H2 | Un segundo proceso vuelve a leer el historial y el arranque no duplica los datos iniciales. |
| Conexión de SQL Server | JDBC conecta por TCP en `127.0.0.1:14333`. El rol operador puede consultar y registrar movimientos. El borrado de un expediente se limita al procedimiento que recibe el alumno seleccionado. |

## Diseño

La vista Swing recoge las entradas y muestra resultados. El controlador coordina las operaciones y el modelo valida las reglas y accede a la base mediante JDBC. El [diagrama entidad-relación y diccionario](docs/Modelo.md) detallan las tablas y sus restricciones.

La carpeta [entrega](entrega) reúne el [informe](entrega/Informe_Matricula_MVC.pdf), el [manual de usuario](entrega/Manual_Usuario_Matricula.pdf), el [manual técnico](entrega/Manual_Tecnico_Matricula.pdf), el [diagrama](entrega/Diagrama_Proyecto_Matricula.pdf) y las [evidencias de prueba](entrega/Evidencias_Matricula_MVC.pdf).
