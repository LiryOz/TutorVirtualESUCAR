# Tutor Virtual ESUCAR

Aplicación Android (Kotlin + Jetpack Compose) que funciona como **tutor virtual para la asignatura Trabajo de Título I, II y III**
de la Escuela de Suboficiales de Carabineros (ESUCAR). Se conecta a un **backend propio en Spring Boot** que corre en el
notebook; el celular llega a él por la **misma red WiFi**.

Proyecto de la **Evaluación Final Transversal (EFT)** de DSY1105 – Desarrollo de Aplicaciones Móviles (Duoc UC).

> **Rama `production-render` (prueba):** esta versión de la app se conecta al backend publicado en Render
> (`https://tutorvirtual-backend.onrender.com`), así que funciona desde cualquier red, sin el notebook.
> El plan gratuito de Render duerme el backend tras 15 minutos sin uso: el primer inicio de sesión puede tardar
> cerca de un minuto (la app muestra "Esperando respuesta del servidor…").
>
> **Descargar el APK:** https://github.com/LiryOz/TutorVirtualESUCAR/raw/production-render/apk/TutorVirtualESUCAR-release.apk

## Equipo

| Integrante | GitHub |
|---|---|
| Deborah Palma | [Wenchispop](https://github.com/wenchispop) |
| Paola Pozo | [LiryOz](https://github.com/LiryOz) |

## ¿Qué problema resuelve?

Los estudiantes de Trabajo de Título avanzan de forma autónoma con material disperso (PDF del programa, calendario en
imagen, pautas) y no tienen una herramienta en el celular para resolver dudas rápidas de metodología, revisar plazos o
conversar con su profesor guía sobre cada entrega. Por eso los profesores guía reciben muchas consultas repetidas.

La app reúne en un solo lugar:

- las **tareas y el material** que publican los docentes (PDF, Word o fotos), en **solo lectura** para el estudiante;
- el **Calendario Académico 2026** de ESUCAR, **editable por los docentes** y con los feriados de Chile;
- la **guía metodológica**, el **banco de preguntas** y el **Sargento**, un asistente que responde dudas;
- el seguimiento de **hitos** con recordatorios y una **conversación por hito** entre estudiante y profesor guía.

## Cuentas de prueba

Se crean automáticamente al iniciar el backend con la base de datos vacía.

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@esucar.cl` | `Admin2026` |
| Profesor guía | `profesor@esucar.cl` | `Profe2026` |
| Estudiante (TT1) | `estudiante@esucar.cl` | `Alumno2026` |
| Visita (demostración) | `visita@esucar.cl` | `Visita2026` |

En la versión de prueba (debug), el login tiene un botón discreto **"Usuario de prueba"** que rellena el correo y la
contraseña del rol elegido.

### Los 4 roles

| Rol | Privilegios |
|---|---|
| **Estudiante** | Ve tareas, material y calendario (solo lectura). Gestiona sus hitos y comenta en ellos. |
| **Profesor guía** | Además publica tareas y material **propios**, edita el calendario, aprueba hitos y responde comentarios. |
| **Administrador** | Además modifica las tareas de **todos** los docentes, **crea usuarios**, asigna roles, elimina cuentas y modera comentarios. |
| **Visita** | Solo mira (para demostraciones): recorre toda la app, pero no crea, edita ni borra nada, ni su perfil. |

En la app los roles son una jerarquía de clases (`data/model/Perfil.kt`): `Rol → Docente → ProfesorGuia / Administrador`
(más `Estudiante` y `Visita`). Cada una sobrescribe sus permisos (**herencia y polimorfismo**). El backend aplica las
mismas reglas en `SecurityConfig`.

## Funcionalidades

| Módulo | Qué hace |
|---|---|
| **Inicio de sesión / Registro / Recuperar contraseña** | Usuarios y contraseñas en Spring Boot (BCrypt). La app guarda solo el **token JWT** en DataStore. Recuperación con código de 6 dígitos. Fondo animado, logo, tarjeta que se sacude ante un error. La IP del backend se configura en el login ("Servidor · Cambiar"). |
| **Inicio** | Saludo según rol, alertas de hitos, avance, próxima entrega, **próximas actividades del calendario** y accesos rápidos. |
| **Tareas y material** | Lista por asignatura (TT1/TT2/TT3). Incluye la tarea **"Trabajo de Título I"** con el **PDF del programa**. El estudiante abre el material en un **visor de solo lectura**; el docente publica tareas y **agrega o quita PDF, Word o fotos** (archivo o cámara). |
| **Calendario académico** | Grilla mensual dibujada con datos: 47 actividades del calendario 2026, colores por tipo, **feriados de Chile (API externa)** y deslizar para cambiar de mes. Los docentes **crean, editan y eliminan** actividades. |
| **Mis hitos** | Entregas guardadas en el teléfono (Room) con estado, fecha límite, checklist, foto de evidencia, "Deshacer" y **contador de comentarios**. |
| **Detalle del hito y conversación** | Al tocar un hito se abre su detalle con una **conversación**: el estudiante comenta avances o dudas y **adjunta archivos** (PDF, Word o imagen; máx. 10 MB); el profesor guía responde. La Visita solo lee; el administrador puede borrar comentarios. |
| **Sargento (asistente)** | Pestaña disponible para **todos los roles**. Chat con el Sargento, perro de Carabineros de Chile: responde las preguntas del banco aunque se escriban con otras palabras (palabras clave, sin tildes), sugiere preguntas relacionadas y, si la consulta está fuera de contexto, responde "No tengo respuesta para eso". Funciona sin conexión. |
| **Banco de preguntas** | Se abre desde el chat del Sargento. Buscador que ignora mayúsculas y tildes, con filtro por categoría. |
| **Guía metodológica** | Etapas del trabajo de título con paso a paso y pauta de evaluación desplegable. Funciona sin internet. |
| **Cuenta (esquina superior derecha)** | Botón con la foto o la inicial del usuario: muestra quién inició sesión y abre **Mi perfil**, **Usuarios y roles** (administrador) y **Cerrar sesión** (con confirmación). |
| **Perfil y ajustes** | Modificación de perfil (se guarda en el servidor), **cambio de contraseña**, foto de perfil con **cámara o galería**, recordatorios y texto grande. |
| **Usuarios y roles** (solo Administrador) | Ver usuarios, **crear cuentas con cualquiera de los 4 roles** (botón "Nuevo usuario"; asignatura y profesor guía solo si es estudiante), **asignar roles** y eliminar cuentas. |
| **Notificaciones** | Al abrir la app, avisa si hay hitos vencidos o que vencen en 3 días o menos. |

## Requisitos de la evaluación y dónde se cumplen

| Requisito | Implementación |
|---|---|
| POO: clases, herencia, polimorfismo, excepciones | `Rol` (jerarquía sellada), `ErrorApi` (excepciones por tipo de error HTTP), repositorios por **interfaz** con implementación remota y falsa |
| Interfaz completa y navegación clara | NavHost + TopAppBar + NavigationBar (teléfono) / NavigationRail (tablet), menú de cuenta arriba a la derecha |
| Formularios validados con íconos y mensajes | `CampoValidado`, `CampoPassword`, `CampoFecha`: borde rojo, ícono de error u "ok", mensaje y contador |
| Validaciones desde la lógica | `validation/` (Kotlin puro), usadas por los ViewModels |
| Animaciones funcionales | Transiciones entre pantallas, fondo y logo animados, sacudida ante errores, `AnimatedVisibility`/`AnimatedContent`, colores y progreso animados, "escribiendo..." del Sargento |
| Estructura modular + persistencia local | MVVM; **Room v4** (tareas, adjuntos, hitos, comentarios, copia del calendario) y **DataStore** (token, perfil, servidor, ajustes) |
| Recursos nativos | **Cámara**, **galería / selector de documentos**, **almacenamiento privado**, **notificaciones** y visor PDF nativo (`PdfRenderer`) |
| Backend propio con CRUD | Spring Boot + H2: usuarios (crear, leer, cambiar rol, eliminar) y calendario (CRUD completo) |
| API externa vía Retrofit | Nager.Date (feriados de Chile), mostrada en el calendario |
| Login, registro, recuperación, perfil | `ui/screens/auth/` y `PerfilScreen`, todo contra el backend con JWT |
| 4 roles con privilegios diferenciados | Estudiante, Profesor guía, Administrador y Visita |
| Pruebas unitarias ≥ 80 % | **142 pruebas, 0 fallas** (JUnit + corrutinas de prueba, con repositorios y DAO falsos). Cobertura de líneas de la lógica (viewmodel, validation, model, remote, repository, bot): **94,7 %** (JaCoCo) |
| APK firmado | `keystore/tutorvirtual-release.jks` + `keystore.properties` + `signingConfigs` en `app/build.gradle.kts` |

## Datos: dónde se guarda cada cosa

| Dónde | Qué se guarda |
|---|---|
| **Backend** (Spring Boot + H2, en el notebook) | Usuarios y contraseñas (hash BCrypt) y calendario académico |
| **Room** (celular) | Tareas, datos de los adjuntos, hitos, comentarios de los hitos y una copia del calendario (para verlo sin conexión) |
| **Carpeta privada** `files/` (celular) | Los PDF, Word y fotos del material y de los comentarios. Solo la app puede leerlos |
| **DataStore** (celular) | Token JWT, copia del perfil, IP del servidor y ajustes |
| **API externa** | Feriados de Chile (`date.nager.at`) |

## Endpoints usados

### Propios

Código fuente del backend: https://github.com/wenchispop/backend-springboot (ver su `README.md`).

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/api/v1/salud` | Público ("Probar conexión") |
| POST | `/api/v1/auth/iniciar-sesion` · `/registro` · `/recuperar` · `/restablecer` | Público |
| GET/PUT | `/api/v1/usuarios/me` · PUT `/api/v1/usuarios/me/password` | Con token |
| GET · POST · PUT `/{id}/rol` · DELETE `/{id}` | `/api/v1/usuarios` | Administrador (POST = crear usuario con rol) |
| GET · POST · PUT `/{id}` · DELETE `/{id}` | `/api/v1/calendario` | GET con token; escritura docentes |

### Externo

| API | Uso |
|---|---|
| `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados de Chile en el calendario (Retrofit) |

## Tecnologías

- Kotlin, Jetpack Compose, Material 3 y Material 3 Window Size Classes
- Arquitectura MVVM (ViewModel + StateFlow)
- Navigation Compose
- Room (SQLite) con KSP
- DataStore Preferences
- Retrofit + Gson + OkHttp (backend propio y API externa)
- Coil (carga de la foto de perfil)
- ActivityResult API (cámara, galería, documentos y permisos)
- JUnit 4 + kotlinx-coroutines-test (pruebas unitarias) y JaCoCo (cobertura)
- Backend: Spring Boot, Spring Security, JPA, H2, JJWT, Swagger

Los íconos son vectores XML propios (`res/drawable/ic_*.xml`).

## Cómo ejecutar

1. Instalar Android Studio (versión reciente) con el SDK de Android 37.
2. Clonar los repositorios:
   ```
   git clone https://github.com/LiryOz/TutorVirtualESUCAR.git
   git clone https://github.com/wenchispop/backend-springboot.git
   ```
3. **Backend:** dentro de `backend-springboot` ejecutar `./mvnw spring-boot:run`. Para comprobarlo:
   `http://localhost:8080/api/v1/salud`.
4. **App:** abrir la carpeta `TutorVirtualESUCAR` en Android Studio y esperar la sincronización de Gradle.
5. Crear un emulador en Device Manager (Android 8.0 / API 26 o superior) o conectar un teléfono con depuración USB.
6. Presionar **Run ▶** (configuración `app`). También se puede instalar el APK de `apk/`.

**Celular físico (misma WiFi):**
1. Buscar la IP del notebook con `ipconfig` (*Adaptador Wi-Fi → Dirección IPv4*, por ejemplo `192.168.1.83`).
2. Abrir el puerto en el firewall (PowerShell como administrador, una sola vez):
   `netsh advfirewall firewall add rule name="TutorVirtual backend 8080" dir=in action=allow protocol=TCP localport=8080`
3. En el login tocar **"Servidor: ... · Cambiar"**, escribir la IP y tocar **Guardar y probar**.
   En Android 17 hay que aceptar el permiso de **red local / dispositivos cercanos**.

En el emulador la IP es `10.0.2.2` (viene por defecto, definida en `gradle.properties`).

Desde la terminal:

```bash
./gradlew assembleDebug                          # APK de prueba
./gradlew testDebugUnitTest                      # 142 pruebas unitarias
./gradlew createDebugUnitTestCoverageReport      # reporte en app/build/reports/coverage/test/debug/index.html
./gradlew assembleRelease                        # APK firmado → app/build/outputs/apk/release/app-release.apk
```

## APK firmado

- APK: `apk/TutorVirtualESUCAR-release.apk`. Funciona con cualquier IP: se configura desde la app.
- Keystore: `keystore/tutorvirtual-release.jks` (alias `tutorvirtual`), claves en `keystore.properties`.
- Configuración: bloque `signingConfigs` de `app/build.gradle.kts`.

> El enunciado pide dejar el `.jks` en el repositorio. En un proyecto real nunca se publica.

## Estructura del proyecto

```
app/src/main/java/cl/duoc/tutorvirtual/
├── MainActivity.kt / TutorApp.kt   ← arranque, sesión y creación de repositorios
├── data/model/                     ← modelos (Rol, Perfil, Tarea, EventoCalendario, Hito, Comentario...)
├── data/remote/                    ← Retrofit: TutorApi (propia), FeriadosApi (externa), DTOs, ErrorApi
├── data/local/room/                ← Room: entidades, DAO y base de datos (con migraciones)
├── data/local/datastore/           ← DataStore: token, perfil, IP del servidor y ajustes
├── data/repository/                ← repositorios (única puerta a los datos)
├── data/bot/                       ← lógica del Sargento (búsqueda por palabras clave)
├── validation/                     ← reglas de validación (Kotlin puro)
├── viewmodel/                      ← lógica de presentación (StateFlow)
├── nativo/                         ← cámara, archivos y notificaciones
└── ui/                             ← pantallas, componentes, navegación y tema
```

## Evidencia colaborativa

- Commits por integrante: https://github.com/LiryOz/TutorVirtualESUCAR/commits
- Planificación en Trello: https://trello.com/invite/b/6b20b316acd416accc1aea43/ATTIc9f194bcf9811a46e3ba9c1dcf4db6c2A8FA4144/aplicacion-tutorvirtualesucar

## Notas

- El contenido de la guía, las preguntas frecuentes y las pautas es de ejemplo; debe reemplazarse por el material
  autorizado de ESUCAR (`GuiaRepository.kt` y `FaqRepository.kt`).
- Los hitos y sus comentarios se guardan en el teléfono (Room): la conversación se ve en el mismo dispositivo.
- Más detalles en `GUIA_DEL_PROYECTO.md`, `PLAN.md` y `DEFENSA.md`.

## Archivos generados con IA

Archivos de la app **creados** con asistencia de IA:

- `data/model/Comentario.kt`
- `data/local/room/ComentarioEntity.kt`
- `data/repository/ComentarioRepository.kt`
- `validation/ComentarioValidator.kt`
- `validation/NuevoUsuarioValidator.kt`
- `viewmodel/HitoDetalleViewModel.kt`
- `ui/screens/HitoDetalleScreen.kt`
- Pruebas: `validation/ComentarioValidatorTest.kt`, `validation/NuevoUsuarioValidatorTest.kt`,
  `viewmodel/ComentariosYSargentoTest.kt`

Archivos de la app **modificados** con asistencia de IA:

- `MainActivity.kt`, `TutorApp.kt`
- `data/local/room/AppDatabase.kt` (versión 4 y migración 3 → 4)
- `data/remote/TutorApi.kt`, `data/remote/Dtos.kt`, `data/repository/UsuariosRepository.kt`
- `viewmodel/UsuariosViewModel.kt`, `viewmodel/HitosViewModel.kt`
- `ui/TutorVirtualApp.kt` (menú de cuenta), `ui/navigation/Rutas.kt`, `ui/navigation/AppNavHost.kt`
- `ui/components/Decoracion.kt`
- `ui/screens/auth/AuthScreens.kt` (diseño del login y selector de usuario de prueba)
- `ui/screens/InicioScreen.kt`, `ui/screens/HitosScreen.kt`, `ui/screens/UsuariosScreen.kt`
- `res/xml/file_paths.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`
- Pruebas: `testutil/Fakes.kt`, `testutil/FakesRemotos.kt`, `repository/RepositoriosRemotosTest.kt`,
  `viewmodel/TareasViewModelTest.kt`

Backend (`backend-springboot`):

- Creado: `dtos/NuevoUsuarioDTO.java`
- Modificados: `controllers/UsuarioController.java`, `services/UsuarioService.java`
