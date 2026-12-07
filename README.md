# Sistema de Reservas — Restaurante "El Rincón Cusqueño"

Prototipo en **Java 17+ (Swing) + MySQL 8** del proyecto del curso *Análisis y Diseño de Sistemas de Información* (UTP).
Gestiona clientes, mesas, usuarios y reservas con turnos de **120 minutos**, e impide que una mesa tenga dos reservas con horarios cruzados (RF12).

## 1. Requisitos

| Programa | Versión |
|---|---|
| Java (JDK) | 17 o superior |
| MySQL Server | 8.0 o superior (puerto 3306) |
| Visual Studio Code | con *Extension Pack for Java* |
| Maven | incluido en el Extension Pack (o instalado aparte) |

> **MySQL Workbench no es el servidor.** Workbench solo es el programa para ver la base de datos; además debe estar instalado e iniciado **MySQL Server** (con *MySQL Installer* → *Add* → *MySQL Server*).

## 2. Configurar la conexión

1. Copia `config/db.properties.example` como `config/db.properties`.
2. Escribe tu usuario y contraseña de MySQL en `config/db.properties`.

`db.properties` no se sube a GitHub. No hace falta crear la base de datos: **al iniciar, la aplicación crea el esquema `rincon_cusqueno`**, las tablas, el trigger anti-solapamiento, las 8 mesas y 3 clientes de ejemplo.
Si prefieres crearla tú, ejecuta `src/main/resources/db/rincon_cusqueno.sql` en MySQL Workbench.

## 3. Ejecutar

**En VS Code:** abre la carpeta del proyecto, espera a que Java cargue el proyecto y presiona **F5** (configuración *Sistema de Reservas*). También puedes abrir `src/main/java/pe/rinconcusqueno/Main.java` y pulsar *Run*.

**Por terminal:**

```bash
mvn package                       # compila, ejecuta las pruebas y crea target/RinconCusqueno.jar
java -jar target/RinconCusqueno.jar
```

### Usuarios iniciales (se crean la primera vez)

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `Admin2026` | Administrador |
| `recepcion` | `Recepcion2026` | Recepcionista |

Cambia estas contraseñas desde **Usuarios** al empezar a usar el sistema.

## 4. Qué hace cada rol

| Rol | Módulos |
|---|---|
| Recepcionista | Registrar reserva (CU02, CU03, CU07), Consultar reservas (CU04–CU08), Clientes (CU01) |
| Administrador | Consultar reservas (CU08), Mesas (CU09), Usuarios (CU10), Reportes (CU11) |

## 5. Arquitectura (MVC + DAO + Capas)

```
pe.rinconcusqueno
├── vista/            Capa de presentación (Vista MVC): ventanas Swing
├── controlador/      Controladores MVC: reciben eventos y llaman a los servicios
├── servicio/         Capa de negocio: ValidadorDisponibilidad, ServicioReservas,
│                     GestorMesas, GestorUsuarios, GeneradorReportes, autenticación
├── persistencia/     Capa de datos: interfaces DAO, FachadaDAO (Facade), ConexionBD (Singleton)
│   └── mysql/        Implementación JDBC de los DAO (consultas parametrizadas)
├── modelo/           Entidades: Cliente, Mesa, Reserva, Usuario (inmutables)
├── config/           Parámetros del negocio y conexión
└── comun/            Excepciones y validaciones compartidas
```

Cada capa solo conoce a la de abajo: Vista → Controlador → Servicio → DAO → MySQL.

**Regla RF12 (no solapamiento)** en tres niveles:
1. `ValidadorDisponibilidad` (Java) descarta mesas con reservas activas donde `inicio_existente < fin_nuevo` y `fin_existente > inicio_nuevo`.
2. `ReservaDAOMySQL` bloquea la fila de la mesa (`SELECT … FOR UPDATE`) dentro de una transacción, para que dos recepcionistas no tomen la misma mesa a la vez.
3. Triggers `BEFORE INSERT` y `BEFORE UPDATE` en MySQL repiten la validación (cruce, capacidad y estado de la mesa).

**Parámetros configurables** (sin tocar código) en `src/main/resources/app.properties`: duración estándar (120 min), horario de atención (11:00–23:00), etc.

## 6. Accesibilidad y facilidad de uso

- Todo se maneja con teclado: `Alt` + letra subrayada, `Tab`, `Espacio` para elegir mesa, `Enter` / `Escape` en diálogos.
- **Ctrl +** / **Ctrl −** / **Ctrl 0** cambian el tamaño de letra (menú *Accesibilidad*). **F1** muestra los atajos.
- El estado de cada mesa se indica con **texto y color** (no solo color) y con colores de alto contraste.
- Los campos tienen nombres y descripciones para lectores de pantalla.
- Fechas, horas y números se eligen con controles que evitan errores de escritura.

## 7. Pruebas

```bash
mvn test        # pruebas unitarias; reporte de cobertura en target/site/jacoco/index.html
```

Las pruebas de integración con MySQL real (trigger y concurrencia) se activan con una base **de prueba**, que se borra en cada ejecución:

```powershell
$env:RC_TEST_DB_URL="jdbc:mysql://localhost:3306/rincon_cusqueno_test?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false"
$env:RC_TEST_DB_USER="root"; $env:RC_TEST_DB_PASSWORD="tu_contraseña"
mvn test
```

Los casos de prueba CP-01 a CP-04 del informe están automatizados en `ServicioReservasTest` y `GestorUsuariosTest`.

## 8. Errores

Los mensajes al usuario son simples; el detalle técnico queda en `logs/rincon-cusqueno0.log`.
