# Tutor Virtual ESUCAR

Aplicación Android (Kotlin + Jetpack Compose) que funciona como **tutor virtual para la asignatura Trabajo de Título I, II y III**
de la Escuela de Suboficiales de Carabineros (ESUCAR). Se conecta a un **backend propio en Spring Boot**.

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

- el seguimiento de **hitos** con recordatorios, el **material del profesor** en cada hito (PDF, Word o fotos, en
  **solo lectura** para el estudiante) y una **conversación por hito** entre estudiante y profesor guía;
- los **avisos masivos** que publican el profesor guía o el administrador y que el estudiante ve al abrir la app;
- el **Calendario Académico 2026** de ESUCAR, **editable por los docentes**, con **filtro por tipo** y feriados de Chile;
- la **guía metodológica**, el **banco de preguntas** y el **Sargento**, un asistente que responde dudas.

## Cuentas de prueba

Se crean automáticamente al iniciar el backend con la base de datos vacía.

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@esucar.cl` | `Admin2026` |
| Profesor guía | `profesor@esucar.cl` | `Profe2026` |
| Estudiante (TT1) | `estudiante@esucar.cl` | `Alumno2026` |
| Visita (demostración) | `visita@esucar.cl` | `Visita2026` |

El login tiene un botón discreto **"Usuario de prueba"** que rellena el correo y la contraseña del rol elegido.

### Los 4 roles

| Rol | Privilegios |
|---|---|
| **Estudiante** | Gestiona sus hitos y comenta en ellos. Ve el material del profesor, los avisos y el calendario (solo lectura). |
| **Profesor guía** | Además **sube material** (PDF, Word o fotos) a los hitos, **publica avisos masivos** (y borra los suyos), edita el calendario, aprueba hitos y responde comentarios. |
| **Administrador** | Además borra los avisos de **cualquier** docente, **crea usuarios**, asigna roles, elimina cuentas y modera comentarios. |
| **Visita** | Solo mira (para demostraciones): recorre toda la app, pero no crea, edita ni borra nada, ni su perfil. |

En la app los roles son una jerarquía de clases (`data/model/Perfil.kt`): `Rol → Docente → ProfesorGuia / Administrador`
(más `Estudiante` y `Visita`). Cada una sobrescribe sus permisos (**herencia y polimorfismo**). El backend aplica las
mismas reglas en `SecurityConfig`.

## Funcionalidades

| Módulo | Qué hace |
|---|---|
| **Inicio de sesión / Registro / Recuperar contraseña** | Usuarios y contraseñas en Spring Boot (BCrypt). La app guarda solo el **token JWT** en DataStore. Recuperación con código de 6 dígitos. Fondo animado, logo, tarjeta que se sacude ante un error. En esta rama la app usa siempre el backend de Render. |
| **Inicio** | Saludo según rol, **avisos del profesor** arriba de todo, alertas de hitos, avance, próxima entrega, **próximas actividades del calendario** y accesos rápidos. |
| **Avisos masivos** | El profesor guía y el administrador tocan **"Nuevo aviso"** en el inicio, escriben título y mensaje (validados) y el aviso aparece al inicio de **todos los estudiantes**, con autor y fecha. El profesor borra sus avisos; el administrador, cualquiera. Se guardan en el backend, así llegan a todos los celulares. |
| **Calendario académico** | Grilla mensual dibujada con datos: 47 actividades del calendario 2026, colores por tipo, **feriados de Chile (API externa)** y deslizar para cambiar de mes. Al tocar un tipo en la leyenda (**Evaluación**, **Trabajo de título**, etc.) el calendario **se filtra** y muestra solo esas actividades; "Todas" o tocarlo de nuevo quita el filtro. Los docentes **crean, editan y eliminan** actividades. |
| **Mis hitos** | Entregas guardadas en el teléfono (Room) con estado, fecha límite, checklist, foto de evidencia, "Deshacer", **cantidad de archivos del profesor** y **contador de comentarios**. |
| **Detalle del hito: material y conversación** | Al tocar un hito se abre su detalle. Arriba, el **material del profesor**: el docente **agrega o quita PDF, Word o fotos** (archivo o cámara, máx. 10 MB) y el estudiante los abre en un **visor de solo lectura**. Como ejemplo, "Avance 1" trae el **PDF del programa de Trabajo de Título I** y "Informe final" el de **Título II**. Abajo, la **conversación**: el estudiante comenta avances o dudas y adjunta archivos; el profesor guía responde. La Visita solo lee; el administrador puede borrar comentarios. |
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
| Estructura modular + persistencia local | MVVM; **Room v5** (hitos, material de los hitos, comentarios, copia del calendario) con migraciones que no borran datos, y **DataStore** (token, perfil, ajustes) |
| Recursos nativos | **Cámara**, **galería / selector de documentos**, **almacenamiento privado**, **notificaciones** y visor PDF nativo (`PdfRenderer`) |
| Backend propio con CRUD | Spring Boot + H2: usuarios (crear, leer, cambiar rol, eliminar), calendario (CRUD completo) y avisos masivos (crear, leer, eliminar) |
| API externa vía Retrofit | Nager.Date (feriados de Chile), mostrada en el calendario |
| Login, registro, recuperación, perfil | `ui/screens/auth/` y `PerfilScreen`, todo contra el backend con JWT |
| 4 roles con privilegios diferenciados | Estudiante, Profesor guía, Administrador y Visita |
| Pruebas unitarias ≥ 80 % | **142 pruebas** (JUnit + corrutinas de prueba, con repositorios y DAO falsos). La cobertura se mide con JaCoCo (`createDebugUnitTestCoverageReport`) |
| APK firmado | `keystore/tutorvirtual-release.jks` + `keystore.properties` + `signingConfigs` en `app/build.gradle.kts` |

## Datos: dónde se guarda cada cosa

| Dónde | Qué se guarda |
|---|---|
| **Backend** (Spring Boot + H2, en Render) | Usuarios y contraseñas (hash BCrypt), calendario académico y avisos masivos |
| **Room** (celular) | Hitos, material de cada hito, comentarios y una copia del calendario (para verlo sin conexión) |
| **Carpeta privada** `files/` (celular) | Los PDF, Word y fotos del material y de los comentarios. Solo la app puede leerlos |
| **DataStore** (celular) | Token JWT, copia del perfil y ajustes |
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
| GET · POST · DELETE `/{id}` | `/api/v1/avisos` | GET con token; publicar y borrar: profesor guía y administrador |
| GET · HEAD | `/api/v1/status` | Público (monitoreo con UptimeRobot) |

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

**Opción rápida:** descargar e instalar el APK (enlace al inicio). La app se conecta sola al backend de Render.

**Desde Android Studio:**

1. Instalar Android Studio (versión reciente) con el SDK de Android 37.
2. Clonar el repositorio y cambiarse a esta rama:
   ```
   git clone https://github.com/LiryOz/TutorVirtualESUCAR.git
   cd TutorVirtualESUCAR
   git checkout production-render
   ```
3. Abrir la carpeta en Android Studio y esperar la sincronización de Gradle.
4. Crear un emulador en Device Manager (Android 8.0 / API 26 o superior) o conectar un teléfono con depuración USB.
5. Presionar **Run ▶** (configuración `app`).

La dirección del backend está en `gradle.properties` (`tutor.api.url`). Para trabajar con el backend en el notebook
(misma red WiFi) se usa la rama `main`.

Desde la terminal:

```bash
./gradlew assembleDebug                          # APK de prueba
./gradlew testDebugUnitTest                      # pruebas unitarias
./gradlew createDebugUnitTestCoverageReport      # reporte en app/build/reports/coverage/test/debug/index.html
./gradlew assembleRelease                        # APK firmado → app/build/outputs/apk/release/app-release.apk
```

## Despliegue

- **Backend:** Render, servicio Docker definido en `render.yaml` del repositorio del backend, que despliega la rama
  `production-render`. La clave del JWT va en la variable de entorno `JWT_CLAVE_SECRETA` (no se sube a GitHub).
  Las tablas nuevas (por ejemplo `avisos`) se crean solas al arrancar (`ddl-auto=update`).
- **Monitoreo:** UptimeRobot consulta `GET /api/v1/status`, que responde sin token.
- **App:** se publica el APK firmado en `apk/TutorVirtualESUCAR-release.apk` (versión 1.1).
  Al instalarlo sobre la versión anterior se conservan los hitos y comentarios (migración de Room 4 → 5).

## APK firmado

- APK: `apk/TutorVirtualESUCAR-release.apk`. Se conecta al backend de Render.
- Keystore: `keystore/tutorvirtual-release.jks` (alias `tutorvirtual`), claves en `keystore.properties`.
- Configuración: bloque `signingConfigs` de `app/build.gradle.kts`.

> El enunciado pide dejar el `.jks` en el repositorio. En un proyecto real nunca se publica.

## Estructura del proyecto

```
app/src/main/java/cl/duoc/tutorvirtual/
├── MainActivity.kt / TutorApp.kt   ← arranque, sesión y creación de repositorios
├── data/model/                     ← modelos (Rol, Perfil, Hito, Adjunto, Aviso, EventoCalendario, Comentario...)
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

Descargar usando QR:
<img width="1024" height="1024" alt="openqr-url-1797457958319" src="https://github.com/user-attachments/assets/dc1fe1db-f292-4227-8fb4-0ddc536954e2" />

Ver video promocional: https://drive.google.com/file/d/1OXP3oQp11nBaZ5oVWAMHOVqI22a3-4yW/view?usp=sharing

<img width="1024" height="1024" alt="openqr-url-1797458394237" src="https://github.com/user-attachments/assets/833f3506-d8b7-47fc-af46-d8852cc84dc5" />
