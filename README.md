# RoomServDev – Hotel Reservation System

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.x-C71A36?logo=apachemaven&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21.0.2-blue)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?logo=mysql&logoColor=white)
![Project](https://img.shields.io/badge/Project-Hotel%20Reservations-blue)
![Repository](https://img.shields.io/badge/Repository-Public-lightgrey)

[![Telegram](https://img.shields.io/badge/Telegram-Team%20Chat-26A5E4?logo=telegram&logoColor=white)](https://web.telegram.org/k/#-5417727149)

## Descripción

RoomServDev es una aplicación de escritorio desarrollada en Java y JavaFX para gestionar clientes, hoteles, habitaciones y reservas hoteleras.

El proyecto se desarrolla de forma colaborativa en la asignatura **FP447 – Programación Orientada a Objetos con Bases de Datos**, dentro del ciclo superior de DAM.

El proyecto ha evolucionado en tres entregas:

- **Producto 3:** persistencia mediante JDBC y MySQL.
- **Producto 4:** migración de la persistencia a ORM mediante JPA e Hibernate.
- **Producto 5:** sustitución de la interacción por consola por una interfaz gráfica JavaFX, manteniendo MVC y la persistencia ORM.

La aplicación actual utiliza JPA con Hibernate sobre MySQL de forma predeterminada. Se conservan las vistas de consola anteriores y la implementación JDBC, todavía seleccionable mediante configuración; el arranque habitual abre la interfaz gráfica.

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
    - [Ejecutar con Maven o Maven Wrapper](#ejecutar-con-maven-o-maven-wrapper)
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
    - [Maven no puede acceder al repositorio local](#maven-no-puede-acceder-al-repositorio-local)
    - [Error al abrir una pantalla JavaFX](#error-al-abrir-una-pantalla-javafx)
  - [Autores](#autores)
  - [Código de conducta](#código-de-conducta)
  - [Licencia](#licencia)
  - [Historial de cambios](#historial-de-cambios)

## Funcionalidades

| Módulo | Opciones disponibles desde JavaFX |
| --- | --- |
| Clientes | Registrar; buscar por DNI, apellidos o email; listar, modificar y eliminar. La modificación permite cambiar el DNI. |
| Hoteles | Registrar, listar, buscar por nombre o ciudad, consultar hoteles con habitaciones operativas, modificar y eliminar. El nombre queda bloqueado durante la edición. |
| Habitaciones | Registrar simples, dobles y suites con sus atributos específicos; consultar por hotel y tipo, operativas o libres por fechas; ver detalles, modificar capacidad, precio y estado operativo, y eliminar. |
| Reservas | Seleccionar cliente, hotel y habitación; registrar, listar todas, buscar por ID, consultar por cliente o activas de un hotel; modificar fechas y huéspedes, cancelar o eliminar; visualizar noches e importe guardado. |

La navegación lateral permite cambiar entre los cuatro módulos e indica el módulo activo. Los formularios se rellenan al seleccionar una fila y la acción **Limpiar** vuelve al modo de registro. Las vistas incorporan desplazamiento vertical cuando es necesario; clientes y reservas permiten desplazamiento horizontal en sus tablas.

En habitaciones se pueden combinar hotel, tipo y fechas. **Habitaciones operativas** son las habilitadas para su uso (`habitaciones.disponible`); **habitaciones libres por fechas** son las operativas sin reservas activas solapadas en el periodo consultado. El filtro de hoteles con habitaciones operativas no comprueba fechas. En reservas, el selector carga las habitaciones operativas del hotel elegido y la disponibilidad por fechas se comprueba al guardar.

Se validan capacidad, fechas y estado operativo. Las reservas activas no pueden solaparse en una misma habitación; la salida de una estancia puede coincidir con la entrada de la siguiente. El importe se calcula dentro de la transacción con el precio vigente y, en habitaciones dobles con supletoria, su suplemento. La vista muestra las noches y el importe confirmado por el negocio.

**Cancelar reserva** conserva el registro como cancelado y no recalcula su importe; **Eliminar** lo retira definitivamente de la base de datos. El listado permite visualizar reservas históricas y canceladas. El filtro de activas se refiere al estado de la reserva, no únicamente a fechas futuras.

No se permite borrar hoteles con habitaciones ni habitaciones o clientes con reservas asociadas, incluidas las canceladas.

## Tecnologías

| Tecnología | Versión o uso |
| --- | --- |
| Java | Objetivo de compilación `release 21`; JDK 21 o superior para compilar |
| Maven / Wrapper | Maven 3.x; la URL del Wrapper apunta a Maven 3.10.0 y declara Wrapper 3.3.4 |
| JavaFX | 21.0.2 (`javafx-controls` y `javafx-fxml`); plugin Maven 0.0.8 |
| Jakarta Persistence (JPA) | API 3.1.0, dependencia transitiva de Hibernate; descriptor `persistence.xml` 3.0 |
| Hibernate ORM | 6.6.4.Final, proveedor JPA |
| MySQL | Base de datos relacional; el proyecto no fija una versión mínima del servidor |
| MySQL Connector/J | 9.5.0, driver utilizado por Hibernate y por los DAO JDBC |
| JUnit Jupiter | 5.13.4 |
| Git y GitHub | Control de versiones y colaboración |
| IntelliJ IDEA | IDE recomendado, opcional |

Las versiones de dependencias y plugins se declaran en `pom.xml`; la distribución del Wrapper se indica en `.mvn/wrapper/maven-wrapper.properties`. JPA es la opción habitual del Producto 5. JDBC permanece implementado y accede a la misma base de datos mediante los mismos contratos DAO.

## Requisitos

- JDK 21 o superior y la variable `JAVA_HOME` configurada. El objetivo de compilación es Java 21, también requerido para ejecutar las clases generadas.
- Un entorno de escritorio para mostrar JavaFX.
- MySQL Server iniciado para ejecutar los módulos con persistencia o las pruebas de integración.
- Git para obtener el repositorio.
- Acceso a Internet en la primera ejecución del Wrapper y para descargar dependencias.

No es necesario instalar Maven globalmente. El repositorio incluye `mvnw` y `mvnw.cmd`.

JavaFX se declara como dependencia de Maven; no es necesario instalar un SDK JavaFX por separado para los comandos indicados.

Las comprobaciones aisladas del Producto 5 se han realizado con JDK 25.0.4.1, compilando con objetivo Java 21 y utilizando JavaFX 21.0.2. La ejecución con JDK 21, el JAR definitivo y la integración MySQL del Producto 5 están pendientes de validación.

La URL del Wrapper declara Maven 3.10.0; su descarga y arranque siguen pendientes de confirmar. Si se utiliza Maven instalado, se puede sustituir `.\mvnw.cmd` por `mvn` en los comandos siguientes. El POM no establece una versión mínima concreta de Maven.

Comprueba el entorno:

```text
java -version
javac -version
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

Utiliza un usuario de MySQL con permisos de lectura y escritura (`SELECT`, `INSERT`, `UPDATE` y `DELETE`) sobre `roomservdev_db`. La preparación del esquema debe realizarse con una cuenta que pueda crear la base y crear o eliminar sus tablas. Los scripts no crean usuarios ni conceden permisos. No es necesario usar una cuenta administradora para ejecutar la aplicación.

El script `data.sql` escribe datos y utiliza IDs prefijados; está pensado para una base de demostración preparada con el esquema del proyecto. No debe tratarse como una migración de datos existentes. `bbdd/procedures/procedures.sql` es un recurso conservado de versiones anteriores y no es necesario para los DAO actuales.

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

En Linux/macOS también puedes utilizar `sh ./mvnw` si el script no tiene permiso de ejecución.

### Compilar

```powershell
mvn clean compile
```

Con Maven Wrapper en Windows:

```powershell
.\mvnw.cmd clean compile
```

Estos comandos compilan el código principal y no conectan con MySQL.

### Ejecutar con Maven o Maven Wrapper

Con MySQL iniciado, el esquema preparado y `db.properties` en la raíz:

```powershell
mvn javafx:run
```

Con Maven Wrapper en Windows:

```powershell
.\mvnw.cmd javafx:run
```

En Linux/macOS:

```bash
./mvnw javafx:run
```

El plugin JavaFX está configurado para iniciar `RoomServDev.view.MainApp`. Estos son los comandos previstos según el POM; el arranque completo mediante Maven sigue pendiente de validación en el entorno de entrega.

### Ejecutar desde IntelliJ IDEA

1. Abre `src/main/java/RoomServDev/Main.java`.
2. Configura la raíz del proyecto como **Working directory**.
3. Ejecuta `main()` con MySQL iniciado, el esquema preparado y el fichero privado configurado. Se abrirá la ventana JavaFX; `Main` delega el arranque en `MainApp`.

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

El empaquetado ejecuta las pruebas sin conexión y omite expresamente la integración. Shade está configurado para generar el JAR con sus dependencias y la clase principal `RoomServDev.Main`.

**El empaquetado y la ejecución del JAR definitivo del Producto 5 están pendientes de validación.** Los comandos anteriores reflejan la configuración actual del POM, no una ejecución ya comprobada. Las dependencias nativas de JavaFX dependen del sistema operativo donde se resuelvan; no se ha verificado que un mismo JAR funcione en Windows, Linux y macOS.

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

Con MySQL iniciado, el esquema preparado y `db.properties` configurado, este comando ejecuta la suite completa: las 18 pruebas sin conexión y las 11 de integración.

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

En la revisión del Producto 5 se han superado las **18 pruebas sin conexión** mediante una ejecución aislada de JUnit. La integración MySQL del Producto 5 sigue pendiente. Las comprobaciones temporales de la interfaz no forman parte de la suite JUnit permanente del repositorio.

## Estructura del proyecto

```text
hotel-booking-system/
├── db.properties.example
├── db.properties                 # privado, ignorado y fuera del JAR
├── pom.xml
├── mvnw / mvnw.cmd
├── .mvn/wrapper/maven-wrapper.properties
├── README.md
├── CHANGELOG.md
└── src/
    ├── main/
    │   ├── java/RoomServDev/
    │   │   ├── Main.java
    │   │   ├── controller/
    │   │   ├── model/
    │   │   ├── view/
    │   │   │   ├── MainApp.java
    │   │   │   ├── VistaControlable.java
    │   │   │   ├── Vista*.java   # vistas de consola conservadas
    │   │   │   └── controller/
    │   │   │       ├── MainViewController.java
    │   │   │       ├── ClienteViewController.java
    │   │   │       ├── HotelViewController.java
    │   │   │       ├── HabitacionViewController.java
    │   │   │       └── ReservaViewController.java
    │   │   ├── util/
    │   │   └── persistence/
    │   │       ├── connection/    # DatabaseConnection (JDBC)
    │   │       ├── dao/           # interfaces DAO
    │   │       │   ├── mysql/     # implementaciones JDBC
    │   │       │   └── jpa/       # implementaciones JPA
    │   │       └── factory/       # DAOFactory, MySQLDAOFactory y JPADAOFactory
    │   └── resources/
    │       ├── META-INF/persistence.xml
    │       ├── RoomServDev.view/fxml/
    │       │   ├── main-view.fxml
    │       │   ├── clientes-view.fxml
    │       │   ├── hoteles-view.fxml
    │       │   ├── habitaciones-view.fxml
    │       │   └── reservas-view.fxml
    │       ├── RoomServDev.view.css/styles.css
    │       └── bbdd/
    │           ├── install/schema.sql
    │           └── sample-data/data.sql
    └── test/java/RoomServDev/
        └── persistence/dao/jpa/   # además de las pruebas del paquete principal
```

### Responsabilidades de los paquetes

| Paquete | Responsabilidad |
| --- | --- |
| `RoomServDev` | Lanzador `Main` |
| `controller` | Controladores de negocio: validaciones y coordinación con los DAO; se conservan los menús de consola anteriores |
| `model` | Entidades y excepciones de la aplicación |
| `view` | Aplicación JavaFX, contrato de inyección y vistas de consola anteriores |
| `view.controller` | Navegación e interacción gráfica con formularios, tablas y mensajes |
| `util` | Configuración externa compartida, JPAUtil, validación y cálculo de importes |
| `persistence.dao` | Contratos de acceso a datos |
| `persistence.dao.jpa` | Persistencia, consultas y transacciones JPA |
| `persistence.dao.mysql` | DAO JDBC con SQL parametrizado y transacciones |
| `persistence.connection` | Apertura de conexiones JDBC con la configuración externa |
| `persistence.factory` | Creación de las implementaciones DAO |

## Arquitectura y persistencia

### Componentes principales

- **MVC:** las entidades representan el modelo. Los controladores de negocio existentes validan y coordinan las operaciones. La vista JavaFX utiliza FXML y CSS; sus controladores gráficos recogen datos, gestionan selección y mensajes y llaman a esos controladores de negocio sin acceder directamente a DAO ni EntityManager.
- **Main y MainApp:** `Main` es el lanzador del JAR y delega en `MainApp`, que crea la ventana JavaFX, obtiene la factoría e instancia los cuatro controladores de negocio. Al cerrar normalmente la aplicación, llama a `JPAUtil.close()`.
- **MainViewController y VistaControlable:** `MainViewController` carga cada pantalla mediante `FXMLLoader` e inyecta los controladores de negocio a través de `VistaControlable`. Si falla la apertura, conserva la pantalla anterior y muestra un mensaje; la excepción original queda en la salida de diagnóstico.
- **DAO:** los controladores dependen de interfaces y no contienen SQL, JPQL ni EntityManager.
- **Factory:** `MainApp` obtiene una `DAOFactory`, que selecciona `JPADAOFactory` por defecto o la implementación JDBC conservada, `MySQLDAOFactory`, mediante `roomservdev.persistence`. Las dos proporcionan los mismos cuatro contratos DAO.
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

### Maven no puede acceder al repositorio local

Si aparece `Could not create local repository at C:\.m2\repository`, revisa los permisos y la ubicación del repositorio local de Maven en tu entorno. Este bloqueo ocurre antes de compilar y no es un error de conexión con MySQL.

### Error al abrir una pantalla JavaFX

Revisa la salida de diagnóstico: distingue fallos de recurso FXML, carga, inicialización o inyección. Los FXML deben estar incluidos en `RoomServDev.view/fxml` dentro de los recursos y el CSS en `RoomServDev.view.css/styles.css`. Si el problema afecta a bibliotecas nativas de JavaFX, comprueba el sistema operativo y la arquitectura utilizados para resolver las dependencias.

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
