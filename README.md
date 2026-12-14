# AppCorpaliv - Alba Lab

Aplicación móvil desarrollada en Android para apoyar la gestión de **CORPALIV (Alba Lab)**, permitiendo registrar beneficiarios, recibir solicitudes de alianza de empresas y consultar los servicios e iniciativas disponibles.

## Integrantes
* Javier Jorquera
* Vicente Pérez

## ¿Qué hace la app?

* **Registro de Beneficiarios:** Formulario con validación de datos (nombre, RUT, correo, teléfono) y opción para adjuntar una foto desde la cámara o galería del teléfono.
* **Vinculación Empresarial:** Formulario para que empresas o instituciones puedan solicitar alianzas de inclusión laboral (RSE) o capacitaciones.
* **Catálogo de Servicios:** Pantalla que muestra las iniciativas, programas y servicios disponibles en tiempo real.
* **Respaldo sin conexión:** Si no hay conexión al servidor al registrar un beneficiario, los datos quedan guardados localmente en el teléfono.

## Tecnologías usadas

* **Lenguaje:** Kotlin
* **Interfaz:** Jetpack Compose
* **Arquitectura:** MVVM (ViewModel + StateFlow) y Navigation Compose
* **Conexión a backend:** Retrofit (conectado a los microservicios `ms-contenidos`, `ms-vinculacion` y `ms-donaciones`)
* **Base de datos local:** Room (SQLite)
* **Pruebas:** JUnit 5 y MockK

## Endpoints usados

### Microservicios propios (Spring Boot)
* **`ms-contenidos` (puerto `9091`):** `/api/contenidos` (`GET`, `POST`, etc. según controlador)
* **`ms-vinculacion` (puerto `9092`):** `/api/solicitudes` (`GET`, `POST`, `PUT /{id}/estado`, `DELETE /{id}`)
* **`ms-donaciones` (puerto `9093`):** `/api/donaciones` (`GET`, `GET /total-recaudado`, `POST`, `PUT /{id}/confirmar`, `DELETE /{id}`)

## Cómo ejecutar el proyecto

1. **Backend (Spring Boot):** Desde la carpeta de cada microservicio (`ms-contenidos`, `ms-vinculacion`, `ms-donaciones`), ejecutar en Windows `.\mvnw.cmd spring-boot:run` (o `./mvnw spring-boot:run` en Linux/macOS).
2. **Pruebas unitarias del backend:** Ejecutar `.\mvnw.cmd test` en cada microservicio.
3. **App móvil (Android Studio):** Abrir el proyecto `AppCorpaliv`, sincronizar Gradle y ejecutar en un emulador o dispositivo físico (asegurando que el backend esté activo para consultar las iniciativas y servicios).

## Estructura del proyecto

* `navigation/`: Manejo de rutas entre pantallas (`Screen.kt`).
* `network/`: Configuración de Retrofit, modelos de datos y llamadas a los microservicios.
* `data/`: Base de datos local con Room (`AppDatabase`, entidades y DAOs).
* `viewmodel/`: Lógica de negocio y estados de los formularios.
* `ui/screens/`: Pantallas principales (`HomeScreen`, `FormularioScreen`, `ContactoEmpresaScreen`, `CatalogoScreen`).