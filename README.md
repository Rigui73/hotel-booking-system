# RoomServDev – Hotel Reservation System

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.x-C71A36?logo=apachemaven&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-9.x-4479A1?logo=mysql&logoColor=white)
![Project](https://img.shields.io/badge/Project-Hotel%20Reservations-blue)
![Repository](https://img.shields.io/badge/Repository-Public-lightgrey)

[![Telegram](https://img.shields.io/badge/Telegram-Team%20Chat-26A5E4?logo=telegram&logoColor=white)](https://web.telegram.org/k/#-5417727149)

## Descripción

RoomServDev es una aplicación de consola desarrollada en Java para gestionar clientes, hoteles, habitaciones y reservas.

El proyecto se desarrolla de forma colaborativa en la asignatura **FP447 – Programación Orientada a Objetos con Bases de Datos**, dentro del ciclo superior de DAM.

El Producto 4 evoluciona la persistencia del Producto 3 a **JPA con Hibernate sobre MySQL**, manteniendo los patrones MVC, DAO y Factory. JPA es la opción predeterminada; también se conserva JDBC como alternativa seleccionable con los mismos modelos, contratos y menús. La interfaz continúa siendo de consola.

## Tabla de contenidos

- [RoomServDev – Hotel Reservation System](#roomservdev--hotel-reservation-system)
  - [Descripción](#descripción)
  - [Tabla de contenidos](#tabla-de-contenidos)
  - [Funcionalidades](#funcionalidades)
  - [Tecnologías](#tecnologías)
  - [Requisitos](#requisitos)
  - [Instalación y configuración](#instalación-y-configuración)
    - [1. Clonar el repositorio](#1-clonar-el-repositorio)
    - [2. Abrir el proyecto](#2-abrir-el-proyecto)
    - [3. Crear la base de datos](#3-crear-la-base-de-datos)
    - [4. Configurar la conexión a MySQL](#4-configurar-la-conexión-a-mysql)
  - [Ejecución del proyecto](#ejecución-del-proyecto)
    - [Compilar](#compilar)
    - [Ejecutar desde IntelliJ IDEA](#ejecutar-desde-intellij-idea)
    - [Generar y ejecutar el JAR ejecutable](#generar-y-ejecutar-el-jar-ejecutable)
  - [Pruebas](#pruebas)
    - [Pruebas sin conexión](#pruebas-sin-conexión)
    - [Pruebas de integración](#pruebas-de-integración)
  - [Estructura del proyecto](#estructura-del-proyecto)
    - [Responsabilidades de los paquetes](#responsabilidades-de-los-paquetes)
  - [Arquitectura y persistencia](#arquitectura-y-persistencia)
    - [Componentes principales](#componentes-principales)
    - [Modelo de datos](#modelo-de-datos)
  - [Buenas prácticas de desarrollo](#buenas-prácticas-de-desarrollo)
  - [Trabajo colaborativo con Git](#trabajo-colaborativo-con-git)
    - [Flujo de trabajo recomendado](#flujo-de-trabajo-recomendado)
    - [Convención de commits](#convención-de-commits)
  - [Solución de problemas](#solución-de-problemas)
    - [Error de conexión o configuración](#error-de-conexión-o-configuración)
    - [Error de validación del esquema](#error-de-validación-del-esquema)
    - [Error de compilación por versión de Java](#error-de-compilación-por-versión-de-java)
    - [Maven no descarga las dependencias](#maven-no-descarga-las-dependencias)
    - [Maven no puede limpiar target](#maven-no-puede-limpiar-target)
  - [Autores](#autores)
  - [Código de conducta](#código-de-conducta)
  - [Licencia](#licencia)
  - [Historial de cambios](#historial-de-cambios)

## Funcionalidades

| Módulo | Opciones disponibles en consola |
| --- | --- |
| Clientes | Registrar, buscar por DNI, apellidos o email, listar, modificar y eliminar |
| Hoteles | Listar, añadir, editar y eliminar |
| Habitaciones | Listar por hotel, añadir simples, dobles o suites, editar capacidad, precio y estado operativo, y eliminar |
| Reservas | Listar todas, por cliente o activas de un hotel; añadir, editar fechas y huéspedes, cancelar o eliminar |

Cada módulo permite volver al menú principal. La cancelación conserva la reserva como inactiva; la eliminación la retira de la base de datos.

Se validan capacidad, fechas y estado operativo. Las reservas activas no pueden solaparse en una misma habitación; la salida de una estancia puede coincidir con la entrada de la siguiente. El importe se calcula dentro de la transacción con el precio vigente y, en habitaciones dobles con supletoria, su suplemento. Cancelar no recalcula el importe.

`habitaciones.disponible` indica si la habitación está operativa. La ocupación de un periodo se obtiene de las reservas activas. No hay un buscador de habitaciones libres por fechas en los menús.

No se permite borrar hoteles con habitaciones ni habitaciones o clientes con reservas asociadas, incluidas las canceladas.

## Tecnologías

| Tecnología | Versión o uso |
| --- | --- |
| Java | Objetivo de compilación 21 |
| Maven | Wrapper configurado con Maven 3.10.0 |
| Jakarta Persistence (JPA) | API 3.1.0, dependencia transitiva de Hibernate |
| Hibernate ORM | 6.6.4.Final, proveedor JPA |
| MySQL | Base de datos; integración validada con Server 9.7.0 |
| MySQL Connector/J | 9.5.0, driver utilizado por Hibernate y por los DAO JDBC |
| JUnit Jupiter | 5.13.4 |
| Git y GitHub | Control de versiones y colaboración |
| IntelliJ IDEA | IDE recomendado, opcional |

Ambas implementaciones acceden a la misma base MySQL. La factoría selecciona JPA o JDBC una vez al iniciar la aplicación, sin cambiar controladores ni vistas.

## Requisitos

- Un JDK compatible con el objetivo Java 21 y la variable `JAVA_HOME` configurada.
- MySQL Server iniciado para ejecutar los módulos con persistencia o las pruebas de integración.
- Git para obtener el repositorio.
- Acceso a Internet en la primera ejecución del Wrapper y para descargar dependencias.

No es necesario instalar Maven globalmente. El repositorio incluye `mvnw` y `mvnw.cmd`.

**La compilación usa `release 21`, pero las pruebas y el JAR se han ejecutado con Java 25. No se ha comprobado la ejecución con Java 21.**

Comprueba el entorno:

```text
java -version
git --version
```

## Instalación y configuración

### 1. Clonar el repositorio

```bash
git clone https://github.com/Rigui73/hotel-booking-system.git
cd hotel-booking-system
```

### 2. Abrir el proyecto

En IntelliJ IDEA, selecciona **File → Open** y abre la carpeta que contiene `pom.xml`. Importa el proyecto como Maven y selecciona el JDK. Comprueba también el JDK utilizado por Maven.

### 3. Crear la base de datos

Los scripts disponibles son:

- `src/main/resources/bbdd/install/schema.sql`: crea `roomservdev_db` y sus siete tablas, con claves foráneas e índices únicos, incluido el email de clientes.
- `src/main/resources/bbdd/sample-data/data.sql`: carga datos demostrativos opcionales, con identificadores prefijados, fechas relativas al día de ejecución e importes coherentes con las reglas de negocio.

**Advertencia: `schema.sql` contiene `DROP TABLE IF EXISTS`. Elimina las tablas existentes antes de recrearlas. Ejecútalo únicamente para una instalación nueva o una reinicialización consciente, después de conservar los datos que necesites.**

Para una instalación nueva, abre MySQL Workbench u otro cliente y ejecuta primero `schema.sql`. Si quieres datos de demostración, ejecuta después `data.sql`. Las pruebas de integración generan sus propios datos y no necesitan ese poblado.

Si la base ya existe, revisa su esquema antes de ejecutar scripts. Hibernate utiliza `hibernate.hbm2ddl.auto=validate`: comprueba la estructura al iniciar, pero no crea tablas ni aplica migraciones. Verifica también las restricciones; durante el desarrollo se detectó una base antigua sin el índice único de email pese a que Hibernate podía iniciar.

### 4. Configurar la conexión a MySQL

`db.properties.example` está en la **raíz**, junto a `pom.xml`. Cópialo como `db.properties` y completa localmente las tres propiedades.

Antes de copiar, comprueba si ya existe `db.properties`: **no sobrescribas una configuración existente**.

En PowerShell:

```powershell
Copy-Item .\db.properties.example .\db.properties
```

En Linux/macOS:

```bash
cp db.properties.example db.properties
```

Formato de la plantilla:

```properties
db.url=jdbc:mysql://localhost:3306/roomservdev_db
db.user=
db.password=
```

Completa usuario y contraseña con los datos de tu instalación. Los tres valores son obligatorios.

**`db.properties` es privado, está ignorado por Git y no debe subirse a GitHub ni distribuirse con el JAR.** La plantilla sin credenciales sí se versiona.

`ConfiguracionBD`, compartida por `JPAUtil` y `DatabaseConnection`, localiza la configuración en este orden:

1. El fichero indicado por `roomservdev.db.config`, si se proporciona.
2. `db.properties` en el directorio de trabajo, si no se ha indicado una ruta explícita.

Una ruta explícita incorrecta produce un error; no se busca otro fichero automáticamente. No se busca configuración dentro de los recursos ni junto al JAR, salvo que esa carpeta sea el directorio de trabajo.

## Ejecución del proyecto

Todos los comandos siguientes parten de la raíz del proyecto. En Linux/macOS sustituye `.\mvnw.cmd` por `./mvnw`.

El Wrapper tiene permiso de ejecución registrado en Git para Linux/macOS; también puedes utilizar `sh ./mvnw`.

### Compilar

```powershell
.\mvnw.cmd clean compile
```

Este comando compila el código principal y no conecta con MySQL.

### Ejecutar desde IntelliJ IDEA

1. Abre `src/main/java/RoomServDev/Main.java`.
2. Configura la raíz del proyecto como **Working directory**.
3. Ejecuta `main()` con MySQL iniciado, el esquema preparado y el fichero privado configurado.

Para seleccionar otro fichero, añade en **VM options**, no en los argumentos del programa:

```text
-Droomservdev.db.config=./db.properties
```

Las rutas relativas se resuelven desde el directorio de trabajo. Para utilizar JDBC, añade también `-Droomservdev.persistence=jdbc` en **VM options**. Sin esa propiedad se utiliza JPA.

### Generar y ejecutar el JAR ejecutable

```powershell
.\mvnw.cmd "-Droomservdev.integration=false" clean package
java -jar target/hotel-booking-system-1.0-SNAPSHOT.jar
```

El empaquetado ejecuta las pruebas sin conexión y omite expresamente la integración. Shade genera el JAR con sus dependencias y la clase principal `RoomServDev.Main`.

Para indicar explícitamente el fichero:

```powershell
java "-Droomservdev.db.config=./db.properties" -jar target/hotel-booking-system-1.0-SNAPSHOT.jar
```

Para seleccionar JDBC:

```powershell
java "-Droomservdev.persistence=jdbc" -jar target/hotel-booking-system-1.0-SNAPSHOT.jar
```

Sin la propiedad se usa JPA; también se admite `-Droomservdev.persistence=jpa`. Cualquier otro valor se rechaza al arrancar. La opción JDBC no inicializa Hibernate y comparte `db.properties` y la ruta alternativa de configuración.

Si ejecutas el JAR desde otra carpeta, coloca allí tu fichero privado o indica su ruta. No es necesario conservar el árbol de fuentes para ejecutar el JAR.

El SQL de Hibernate está desactivado por defecto. Puedes activarlo para depuración:

```powershell
java "-Droomservdev.jpa.show_sql=true" -jar target/hotel-booking-system-1.0-SNAPSHOT.jar
```

## Pruebas

Las pruebas están en `src/test/java/RoomServDev/`, incluida la subcarpeta `persistence/dao/jpa/`.

| Archivo | Comprobaciones |
| --- | --- |
| `TestModelo.java` | Modificación de datos de cliente y cálculo de cuatro noches: 2 pruebas |
| `TestIntegridadSinBD.java` | Validaciones, importes, borrados, categorías y booleanos con dobles JPA: 8 pruebas |
| `persistence/dao/jpa/TestOptimizacionDAO.java` | Delegación de filtros, consultas, relaciones y errores secundarios: 4 pruebas |
| `TestConfiguracionIntegracion.java` | Autorización y catálogo permitido: 4 pruebas |
| `TestMySqlIntegration.java` | Suite compartida de CRUD, contratos, relaciones, restricciones, rollback, interoperabilidad y concurrencia JDBC/JPA: 11 pruebas |

`ConfiguracionIntegracion.java` es un auxiliar de protección, no una clase con pruebas propias.

### Pruebas sin conexión

```powershell
.\mvnw.cmd "-Droomservdev.integration=false" clean test
```

No requieren MySQL ni credenciales. Se ejecutan **18 pruebas** y se omiten las **11 de integración**. Una prueba omitida no cuenta como superada. Sin la propiedad de activación, la integración también permanece deshabilitada.

### Pruebas de integración

**La integración realiza escrituras sobre `roomservdev_db`. Actívala únicamente cuando quieras ejecutar esas comprobaciones sobre tu entorno de desarrollo.**

Con MySQL iniciado, el esquema preparado y `db.properties` configurado:

```powershell
.\mvnw.cmd "-Droomservdev.integration=true" clean test
```

Para ejecutar la misma suite con JDBC:

```powershell
.\mvnw.cmd "-Droomservdev.integration=true" "-Droomservdev.persistence=jdbc" test
```

Las pruebas cruzadas utilizan ambas implementaciones en las dos ejecuciones. Las pruebas específicas de JPA también se conservan.

Para ejecutar solo integración, usando una ruta explícita:

```powershell
.\mvnw.cmd "-Dtest=TestMySqlIntegration" "-Droomservdev.integration=true" "-Droomservdev.db.config=./db.properties" test
```

Las pruebas usan la misma configuración externa que la aplicación y comprueban que la base seleccionada sea `roomservdev_db`. Crean registros identificables y eliminan únicamente los suyos. Si la ejecución se interrumpe, revisa los datos de esa prueba que puedan haber quedado pendientes de limpieza.

Cubren CRUD y búsquedas, subtipos y relaciones, restricciones, importes y fechas, rollback y reservas consecutivas. Comprueban la lectura de datos entre ambas implementaciones y la concurrencia cruzada en altas, modificaciones y reactivaciones. Dos pruebas de espera forzada consultan `performance_schema.data_lock_waits` y `performance_schema.threads`; el usuario de integración necesita permiso de lectura sobre esas tablas.

Las **22 pruebas anteriores se mantienen sin regresiones**. La suite definitiva terminó con **29 pruebas superadas con JPA y 29 con JDBC, sin fallos ni omisiones**: 18 sin conexión y 11 de integración en cada ejecución.

## Estructura del proyecto

```text
hotel-booking-system/
├── db.properties.example
├── db.properties                 # privado, ignorado y fuera del JAR
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
├── CHANGELOG.md
└── src/
    ├── main/
    │   ├── java/RoomServDev/
    │   │   ├── Main.java
    │   │   ├── controller/
    │   │   ├── model/
    │   │   ├── view/
    │   │   ├── util/
    │   │   └── persistence/
    │   │       ├── connection/    # DatabaseConnection (JDBC)
    │   │       ├── dao/           # interfaces DAO
    │   │       │   ├── mysql/     # implementaciones JDBC
    │   │       │   └── jpa/       # implementaciones JPA
    │   │       └── factory/       # DAOFactory, MySQLDAOFactory y JPADAOFactory
    │   └── resources/
    │       ├── META-INF/persistence.xml
    │       └── bbdd/
    │           ├── install/schema.sql
    │           └── sample-data/data.sql
    └── test/java/RoomServDev/
        └── persistence/dao/jpa/   # además de las pruebas del paquete principal
```

### Responsabilidades de los paquetes

| Paquete | Responsabilidad |
| --- | --- |
| `RoomServDev` | Punto de entrada y composición de dependencias |
| `controller` | Navegación, validaciones y coordinación con los DAO |
| `model` | Entidades y excepciones de la aplicación |
| `view` | Lectura y presentación por consola |
| `util` | Configuración externa compartida, JPAUtil, validación y cálculo de importes |
| `persistence.dao` | Contratos de acceso a datos |
| `persistence.dao.jpa` | Persistencia, consultas y transacciones JPA |
| `persistence.dao.mysql` | DAO JDBC con SQL parametrizado y transacciones |
| `persistence.connection` | Apertura de conexiones JDBC con la configuración externa |
| `persistence.factory` | Creación de las implementaciones DAO |

## Arquitectura y persistencia

### Componentes principales

- **MVC:** las vistas muestran y recogen datos; los controladores coordinan las operaciones y las entidades representan el modelo.
- **DAO:** los controladores dependen de interfaces y no contienen SQL, JPQL ni EntityManager.
- **Factory:** `Main` obtiene una única `DAOFactory`, que selecciona `JPADAOFactory` o `MySQLDAOFactory` mediante `roomservdev.persistence`. Las dos proporcionan los mismos cuatro contratos DAO.
- **ConfiguracionBD y DatabaseConnection:** ConfiguracionBD centraliza la lectura de la configuración externa utilizada por JDBC y JPA. DatabaseConnection gestiona la apertura de conexiones JDBC.
- **JPAUtil:** recibe esa configuración y mantiene EntityManagerFactory para `HotelPU`; cada operación DAO utiliza su EntityManager y lo cierra al terminar.
- **GenericDAOImpl (JPA):** comparte CRUD y plantillas de gestión de recursos y errores. Reservas conserva sus transacciones específicas para validar y bloquear habitaciones.

JPA utiliza principalmente JPQL parametrizado; JDBC utiliza `PreparedStatement`, sin procedimientos almacenados. En JPA, el cambio de DNI emplea una consulta nativa parametrizada porque modifica la clave primaria; las claves foráneas del esquema propagan el cambio a las reservas.

Las escrituras utilizan transacciones locales, commit y rollback. En ambos mecanismos las reservas bloquean primero la fila de la habitación y después, si corresponde, la reserva; comprueban solapamientos y calculan el importe dentro de la transacción. JPA relee el estado bajo bloqueo y recupera el subtipo real antes de calcular suplementos. Los errores secundarios de rollback o cierre no deben ocultar el error principal.

### Modelo de datos

Hay siete entidades y tablas: `clientes`, `hoteles`, `habitaciones`, `habitaciones_simple`, `habitaciones_doble`, `habitaciones_suite` y `reservas`.

Hotel tiene muchas habitaciones; cada reserva se relaciona con un cliente y una habitación. Los subtipos Simple, Doble y Suite utilizan herencia **JOINED**, con atributos comunes en `habitaciones` y atributos específicos en sus tablas.

Las fechas de reserva utilizan `LocalDate` y los importes `BigDecimal`. En JPA las relaciones permanecen LAZY; las consultas que necesitan mostrar datos asociados utilizan `JOIN FETCH`. JDBC reconstruye las mismas relaciones y los tres subtipos a partir de las tablas existentes.

## Buenas prácticas de desarrollo

- Mantener la separación entre vistas, controladores, modelo y persistencia.
- Parametrizar las consultas y cerrar los recursos JPA y JDBC.
- Conservar las comprobaciones transaccionales que protegen la integridad.
- Mantener dependencias y versiones en `pom.xml`.
- No versionar credenciales ni archivos generados del IDE o la compilación.
- Verificar las pruebas afectadas y actualizar la documentación cuando cambie el proyecto.

## Trabajo colaborativo con Git

Trabajar en ramas independientes y revisar el estado antes de integrar cambios. No cambiar de rama con trabajo pendiente sin conservarlo previamente.

### Flujo de trabajo recomendado

1. Comprobar `git status` y `git diff`.
2. Actualizar e integrar la rama principal según el acuerdo del equipo.
3. Trabajar en la rama asignada y ejecutar las comprobaciones correspondientes.
4. Revisar los archivos que se van a confirmar, excluyendo credenciales.
5. Crear el commit y subir la rama cuando el cambio esté revisado.

### Convención de commits

| Prefijo | Uso |
| --- | --- |
| `feat:` | Nueva funcionalidad |
| `fix:` | Corrección de errores |
| `refactor:` | Reestructuración |
| `test:` | Pruebas |
| `docs:` | Documentación |
| `chore:` | Mantenimiento |

## Solución de problemas

### Error de conexión o configuración

Comprueba que MySQL esté iniciado y revisa los valores de `db.properties` y su ubicación. Reinicia la aplicación después de cambiar la configuración.

### Error de validación del esquema

Revisa las tablas, columnas y restricciones: `validate` no las crea ni corrige. No reinicialices una base con datos que quieras conservar para resolver un error sin revisar su causa.

### Error de compilación por versión de Java

Comprueba `java -version`, `JAVA_HOME` y que IntelliJ y Maven utilicen el JDK previsto.

### Maven no descarga las dependencias

Revisa la conexión a Internet y, si lo utilizas, el proxy de Maven.

### Maven no puede limpiar target

Cierra los procesos que puedan usar archivos generados y revisa los permisos y el atributo `ReadOnly` de `target`. No borres archivos fuente para resolver este problema.

## Autores

Proyecto desarrollado colaborativamente por:

- **[Adrià Rigall](https://www.github.com/Rigui73)**
- **[Erik Coll](https://www.github.com/ecollra)**
- **[J. Alejandro Palomanes](https://www.github.com/AlejandroUOC79)**
- **[Daniel Gallego](https://www.github.com/DaniDAM6767)**

## Código de conducta

Mantener una comunicación respetuosa, revisar los cambios del equipo y evitar publicar información privada.

## Licencia

Actualmente, el proyecto no dispone de una licencia de distribución específica.

## Historial de cambios

Consulta [CHANGELOG.md](CHANGELOG.md) para revisar el historial de modificaciones del proyecto.
