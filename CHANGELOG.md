# Novedades de actualizaciones

Todos los cambios relevantes del proyecto RoomServDev se documentan en este fichero, siguiendo la evolución de los productos de la asignatura FP447.

## [Unreleased]

### Producto 4 — Persistencia ORM con JPA e Hibernate

#### Added

- Incorporación de la persistencia ORM mediante Jakarta Persistence (JPA) e Hibernate sobre MySQL.
- Mapeo de las siete entidades del modelo mediante anotaciones, relaciones entre entidades y herencia JOINED para las habitaciones Simple, Doble y Suite.
- Implementación de `JPADAOFactory` y de los DAO JPA para clientes, hoteles, habitaciones y reservas.
- Implementación de `GenericDAO` y `GenericDAOImpl` para reutilizar las operaciones comunes de persistencia.
- Incorporación de consultas JPQL parametrizadas y transacciones locales.
- Nuevas opciones de búsqueda de clientes por apellidos y email, y consulta de reservas activas por hotel.
- Recuperación de la implementación JDBC del Producto 3, adaptándola a los modelos y contratos DAO actuales.
- Selección del mecanismo de persistencia mediante DAO Factory, utilizando JPA por defecto o JDBC mediante `-Droomservdev.persistence=jdbc`.
- Configuración externa compartida mediante `ConfiguracionBD` para ambas implementaciones.
- Incorporación de pruebas de interoperabilidad y concurrencia entre JDBC y JPA.

#### Changed

- Adaptación de los cuatro módulos a la persistencia ORM, manteniendo los patrones MVC, DAO y Factory.
- Organización de las implementaciones de persistencia en los paquetes `persistence/dao/jpa` y `persistence/dao/mysql`.
- Adaptación de los modelos para representar las relaciones entre entidades.
- Sustitución de los tipos de fechas anteriores por `LocalDate` y de los importes monetarios por `BigDecimal`.
- Optimización de las consultas de hoteles y habitaciones mediante filtros ejecutados directamente en la base de datos.
- Carga de relaciones mediante `JOIN FETCH` en las consultas JPA que necesitan acceder a los datos asociados.
- Centralización de la gestión de recursos, excepciones y rollback.
- Cálculo definitivo del importe de las reservas dentro de la transacción, utilizando el precio y suplemento vigentes.
- Adaptación del empaquetado mediante Maven Shade para incluir ambas implementaciones en un único JAR ejecutable.
- Externalización de las credenciales de conexión, manteniendo el fichero privado fuera del repositorio y del JAR.
- Actualización de los datos demostrativos para utilizar fechas relativas al día de ejecución e importes coherentes con las reglas de negocio.
- Ampliación de las pruebas automatizadas hasta 29 casos, superados tanto con JPA como con JDBC.
- Actualización del README con la instalación, configuración, arquitectura, ejecución y pruebas del proyecto.

#### Fixed

- Corrección de la gestión de borrados de hoteles con habitaciones y de clientes o habitaciones con reservas asociadas, incluidas las canceladas.
- Gestión explícita de errores al intentar modificar o eliminar entidades inexistentes.
- Validación de la capacidad y del estado operativo de las habitaciones dentro de las transacciones de reserva.
- Prevención de solapamientos mediante bloqueos compatibles entre JDBC y JPA, permitiendo reservas consecutivas.
- Corrección de las lecturas JPA posteriores a una espera de bloqueo para detectar cambios confirmados desde JDBC.
- Reconocimiento del subtipo real de las habitaciones en JPA para calcular correctamente los suplementos de las habitaciones dobles.
- Corrección del recálculo del importe al cancelar una reserva, conservando el importe original.
- Validación de la coherencia entre la categoría de una habitación y su subtipo.
- Mejora de la lectura de valores booleanos en los menús, solicitando nuevamente los datos cuando la entrada no es válida.
- Corrección de la ausencia de la restricción de unicidad del email en la base de datos existente, garantizando su coherencia con el esquema de instalación.

#### Removed

- Eliminación del modelo de gestión de datos en memoria, sustituido por la persistencia en MySQL.
- Eliminación de las pruebas manuales de conexión y persistencia, sustituidas por pruebas automatizadas.
- Eliminación del procedimiento almacenado de comprobación de solapamientos, trasladando esta responsabilidad a las implementaciones DAO.
- Eliminación de métodos, constructores y conversiones de compatibilidad que habían dejado de utilizarse.
- Eliminación de campos transitorios duplicados del modelo Reserva.
- Eliminación de la configuración de pruebas separada y de las rutas alternativas de búsqueda de credenciales.
- Eliminación del `Class-Path` heredado del manifiesto del JAR y de configuraciones de empaquetado redundantes.

#### Validation

- 29 pruebas superadas utilizando JPA como mecanismo de persistencia.
- 29 pruebas superadas utilizando JDBC como mecanismo de persistencia.
- Validación de las operaciones CRUD, restricciones, relaciones, herencia, transacciones y rollback.
- Validación de la lectura y modificación de datos entre ambas implementaciones.
- Validación de la concurrencia cruzada en altas, modificaciones y reactivaciones de reservas.
- Generación y ejecución del mismo JAR con JDBC y JPA.
- Comprobación de que la ejecución mediante JDBC no inicializa Hibernate.
- Validación realizada con Java 25 y MySQL 9.7.0, manteniendo Java 21 como objetivo de compilación.

## [0.3.0] - 2026-11-14

### Producto 3 — Persistencia mediante JDBC

#### Added

- Incorporación de MySQL como sistema gestor de bases de datos.
- Creación de los scripts SQL para definir el esquema de la base de datos y cargar datos de prueba.
- Incorporación del conector MySQL Connector/J al proyecto Maven.
- Implementación de una clase de conexión a la base de datos mediante JDBC.
- Creación de las interfaces DAO para clientes, hoteles, habitaciones y reservas.
- Implementación de los DAO específicos para MySQL.
- Incorporación del patrón DAO Factory mediante `DAOFactory` y `MySQLDAOFactory`.
- Implementación de consultas SQL parametrizadas mediante `PreparedStatement`.
- Incorporación de transacciones para las operaciones que requieren mantener la integridad de los datos.
- Implementación de comprobaciones de solapamiento de reservas.
- Incorporación de pruebas de conexión e integración con la base de datos.
- Configuración de Maven Shade para generar un JAR ejecutable con las dependencias necesarias.
- Documentación de la configuración de la base de datos en el README.

#### Changed

- Adaptación progresiva de los modelos, vistas y controladores para trabajar con la persistencia JDBC.
- Migración de la gestión de clientes, hoteles, habitaciones y reservas desde el almacenamiento en memoria hacia MySQL.
- Reorganización de los paquetes relacionados con el acceso a datos y la conexión.
- Adaptación de `Main` para obtener las implementaciones DAO mediante la factoría.
- Separación de los contratos DAO respecto a sus implementaciones concretas.
- Mejora de la gestión de excepciones y errores relacionados con las operaciones de persistencia.
- Reestructuración de la implementación del patrón Factory.

#### Fixed

- Corrección de las claves foráneas entre hoteles y habitaciones en el esquema SQL.
- Corrección de errores de sintaxis en las consultas SQL de reservas.
- Corrección de las condiciones utilizadas para comprobar los solapamientos de reservas.
- Corrección de la gestión del estado de las habitaciones al realizar reservas.
- Corrección de errores de integración entre los distintos módulos de la aplicación.

## [0.2.0] - 2026-10-25

### Producto 2 — Desarrollo de la aplicación MVC

#### Added

- Organización de la aplicación mediante el patrón Modelo-Vista-Controlador (MVC).
- Implementación de las vistas de consola para interactuar con el usuario.
- Incorporación de los controladores para coordinar las operaciones de la aplicación.
- Implementación de los menús de navegación y gestión.
- Gestión de clientes, hoteles, habitaciones y reservas mediante colecciones en memoria.
- Incorporación de pruebas unitarias mediante JUnit.
- Incorporación de Maven para gestionar la compilación y las dependencias del proyecto.

#### Changed

- Adaptación de las clases del modelo a las necesidades de los controladores y las vistas.
- Ampliación de la clase `Datos` para gestionar la información de la aplicación en memoria.
- Estandarización de la estructura de directorios del proyecto siguiendo la organización de Maven.
- Integración de los módulos desarrollados por los distintos integrantes del equipo.
- Actualización de la configuración y documentación del repositorio.

#### Fixed

- Corrección de errores de compilación.
- Corrección de conflictos producidos durante la integración de las ramas de desarrollo.
- Corrección de la configuración inicial del proyecto.

#### Removed

- Eliminación de archivos temporales y carpetas innecesarias.
- Eliminación del manifiesto anterior tras la reorganización del proyecto.

## [0.1.0] - 2026-10-18

### Producto 1 — Modelado inicial

#### Added

- Desarrollo inicial de las clases del dominio de gestión hotelera.
- Definición de las clases Cliente, Hotel, Habitacion y Reserva.
- Implementación de la clase base Habitacion y de los subtipos Simple, Doble y Suite.
- Aplicación de los conceptos de programación orientada a objetos y herencia.
- Incorporación de colecciones mediante `Map` y `List` para gestionar los datos de la aplicación.
- Incorporación de excepciones propias del modelo.
- Organización inicial de los paquetes y del trabajo colaborativo mediante GitHub.

#### Changed

- Ampliación de las clases iniciales para completar el modelo de la aplicación.
- Actualización de la documentación y de la información de los integrantes del equipo.

## [0.0.2] - 2026-10-18

### Added

- Añadido - [CHANGELOG.md](/CHANGELOG.md).
- Añadido - [AUTHORS](/AUTHORS).

### Fixed

- Corrección del fichero `.gitignore`.
- Corrección de los ficheros generales del repositorio.

### Changed

- Editado - [README.md](/README.md).
- Actualización de la información y los enlaces del equipo.

### Removed

- Eliminación de los archivos de configuración de IntelliJ IDEA y de las carpetas de compilación.

## [0.0.1] - 2026-10-16

### Added

- Creación del repositorio inicial del proyecto.
- Añadido - [.gitignore](/.gitignore).
- Añadido - [README.md](/README.md).
- Incorporación de las primeras clases del proyecto:
  - Cliente.java.
  - Hotel.java.
  - Habitacion.java.
  - Simple.java.
  - Doble.java.
  - Suite.java.
  - Reserva.java.
  - Clase principal de la aplicación.

## Atribución

El formato de este documento está basado en [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) y utiliza como referencia el sistema de versionado [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Las versiones documentadas representan los principales hitos del desarrollo académico del proyecto. No corresponden necesariamente a etiquetas o publicaciones creadas en GitHub.

[Unreleased]: https://github.com/Rigui73/hotel-booking-system/compare/0fcaa1e...HEAD
