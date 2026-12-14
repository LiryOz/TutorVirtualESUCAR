# Tutor Virtual ESUCAR

Aplicación Android (Kotlin + Jetpack Compose) que funciona como **tutor virtual para Trabajo de Título I, II y III**
de la Escuela de Suboficiales de Carabineros (ESUCAR). Se conecta a un **backend propio en Spring Boot** que corre en
el notebook; el celular llega a él por la **misma red WiFi**.

> 📘 Explicación completa para principiantes (estructura, flujo y cómo conectar el celular): [`GUIA_DEL_PROYECTO.md`](GUIA_DEL_PROYECTO.md)

Proyecto de la **Evaluación Final Transversal (EFT)** de DSY1105 – Desarrollo de Aplicaciones Móviles (Duoc UC).

## Equipo

| Integrante | GitHub |
|---|---|
| _Nombre Apellido_ | _usuario_ |
| _Nombre Apellido_ | _usuario_ |

> Completar con los nombres reales antes de la entrega.

## ¿Qué problema resuelve?

Los estudiantes de Trabajo de Título avanzan con material disperso (PDF del programa, calendario en imagen, pautas)
y sin una herramienta en el celular para revisar plazos o dudas de metodología. La app reúne en un solo lugar:

- las **tareas y el material** que publican los docentes (PDF, Word o fotos), **solo lectura** para el estudiante;
- el **Calendario Académico 2026** de ESUCAR como calendario real y **editable por los docentes**;
- la guía metodológica, las preguntas frecuentes y el seguimiento personal de **hitos** con recordatorios.

## Funcionalidades

| Módulo | Qué hace |
|---|---|
| **Inicio de sesión / Registro / Recuperar contraseña** | Usuarios y contraseñas en Spring Boot (BCrypt). La app guarda solo el **token JWT**. Recuperación con código de 6 dígitos. La IP del backend se configura en el login ("Servidor · Cambiar"). |
| **Inicio** | Saludo según rol, alertas de hitos, avance, próxima entrega, **próximas actividades del calendario** y accesos rápidos. |
| **Tareas y material** (en el celular) | Lista por asignatura (TT1/TT2/TT3). Incluye la tarea **"Trabajo de Título I"** con el **PDF del programa** (viene en la app). El estudiante abre el material en un **visor de solo lectura**; el docente publica tareas y **agrega/quita PDF, Word o fotos** (archivo o cámara), que se guardan en la carpeta privada del celular. |
| **Calendario académico** | Grilla mensual dibujada con datos (no es una imagen): 47 actividades del calendario 2026, colores por tipo, **feriados de Chile (API externa)**, deslizar para cambiar de mes. Los docentes **crean, editan y eliminan** actividades. |
| **Mis hitos** | Entregas propias del estudiante guardadas solo en el teléfono (Room), con checklist, foto de evidencia y deshacer. |
| **Guía metodológica y FAQ** | Contenido local, funciona sin internet. |
| **Perfil** | Modificación de perfil (se guarda en el servidor), **cambio de contraseña**, foto (cámara/galería), ajustes y **cerrar sesión**. |
| **Usuarios y roles** (solo Administrador) | Ver usuarios, **asignar roles** y eliminar cuentas. |

### Los 4 roles

| Rol | Privilegios |
|---|---|
| **Estudiante** | Ve tareas, material y calendario (solo lectura). Gestiona sus hitos. |
| **Profesor guía** | + Publica tareas y material **propios**, edita el calendario, aprueba hitos. |
| **Administrador** | + Modifica las tareas de **todos** los docentes y administra usuarios y roles. |
| **Visita** | Solo mira (para demostraciones): recorre toda la app, pero no crea, edita ni borra nada, ni su perfil. |

En la app los roles son una jerarquía de clases (`data/model/Perfil.kt`): `Rol → Docente → ProfesorGuia / Administrador` (más `Estudiante` y `Visita`),
cada una sobrescribe sus permisos (**herencia y polimorfismo**). El backend aplica las mismas reglas (`@PreAuthorize` + reglas de propiedad).

### Usuarios de prueba (se crean al iniciar el backend)

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@esucar.cl` | `Admin2026` |
| Profesor guía | `profesor@esucar.cl` | `Profe2026` |
| Estudiante (TT1) | `estudiante@esucar.cl` | `Alumno2026` |
| Visita (demo) | `visita@esucar.cl` | `Visita2026` |

## Datos: dónde se guarda cada cosa

| Dónde | Qué se guarda |
|---|---|
| **Backend** (Spring Boot + H2, en el notebook) | Usuarios y contraseñas (hash BCrypt) y calendario académico |
| **Room** (celular) | Tareas, datos de los adjuntos, hitos y una copia del calendario (para verlo sin conexión) |
| **Carpeta privada** `files/material` (celular) | Los PDF, Word y fotos. Solo la app puede leerlos |
| **DataStore** (celular) | Token JWT, copia del perfil, IP del servidor y ajustes |
| **API externa** | Feriados de Chile (`date.nager.at`) |

## Endpoints usados

### Propios (backend en el notebook, ver `backend-springboot/README.md`)

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/api/v1/salud` | Público ("Probar conexión") |
| POST | `/api/v1/auth/iniciar-sesion` · `/registro` · `/recuperar` · `/restablecer` | Público |
| GET/PUT | `/api/v1/usuarios/me` · PUT `/api/v1/usuarios/me/password` | Con token |
| GET · PUT `/{id}/rol` · DELETE `/{id}` | `/api/v1/usuarios` | Administrador |
| GET · POST · PUT `/{id}` · DELETE `/{id}` | `/api/v1/calendario` | GET con token; escritura docentes |

### Externo

| API | Uso |
|---|---|
| `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados de Chile en el calendario (Retrofit). |

## Requisitos del encargo y dónde se cumplen

| Requisito | Implementación |
|---|---|
| POO: clases, herencia, polimorfismo, excepciones | `Rol` (jerarquía sellada), `ErrorApi` (excepciones por tipo HTTP), repositorios por **interfaz** con implementación remota y falsa |
| MVVM + persistencia local | `viewmodel/` con `StateFlow`; Room v2 (migración que conserva los hitos) y DataStore |
| Recursos nativos | **Cámara**, **galería/selector de documentos**, **almacenamiento privado**, **notificaciones**, visor PDF nativo (`PdfRenderer`) |
| Backend propio con CRUD | Spring Boot: usuarios y calendario con base de datos H2 |
| API externa vía Retrofit | Nager.Date (feriados) |
| Login, registro, recuperación, perfil | Pantallas `ui/screens/auth/` + `PerfilScreen`, todo contra el backend con JWT |
| 4 roles con privilegios diferenciados | Estudiante, Profesor guía, Administrador, Visita |
| Formularios validados con íconos | `CampoValidado`, `CampoPassword`, `CampoFecha` + validadores en `validation/` |
| Animaciones | Transiciones de navegación, `AnimatedContent` (meses, pasos, botones), colores animados, barra de fortaleza, ícono que gira al sincronizar |
| Pruebas unitarias ≥ 80 % | **112 pruebas** (JUnit + corrutinas de prueba). Cobertura de la lógica (viewmodel, validation, model, remote, repository): **≈ 94 %** |
| APK firmado | `keystore/tutorvirtual-release.jks` + `keystore.properties` + `signingConfigs` en `app/build.gradle.kts` |

## Cómo ejecutar (notebook + celular en la misma WiFi)

1. **Backend:** `cd backend-springboot` y luego `./mvnw spring-boot:run`. Para comprobarlo:
   `http://localhost:8080/api/v1/salud`.
2. **IP del notebook:** ejecuta `ipconfig` y busca *Adaptador Wi-Fi → Dirección IPv4* (por ejemplo `192.168.1.83`).
3. **Firewall** (PowerShell como administrador, una sola vez):
   `netsh advfirewall firewall add rule name="TutorVirtual backend 8080" dir=in action=allow protocol=TCP localport=8080`
4. **App:** instálala con **Run ▶** de Android Studio o con el APK de `apk/`.
5. En el login toca **"Servidor: ... · Cambiar"**, escribe la IP y toca **Guardar y probar**.
   En Android 17 hay que aceptar el permiso de **red local / dispositivos cercanos**.

En el emulador la IP es `10.0.2.2` (es la que viene por defecto, definida en `gradle.properties`).
Hay más detalles y una sección "Si no conecta" en [`GUIA_DEL_PROYECTO.md`](GUIA_DEL_PROYECTO.md).

```bash
./gradlew assembleDebug                          # APK de prueba
./gradlew testDebugUnitTest                      # 112 pruebas unitarias
./gradlew createDebugUnitTestCoverageReport      # reporte en app/build/reports/coverage/test/debug/index.html
./gradlew assembleRelease                        # APK firmado → app/build/outputs/apk/release/app-release.apk
```

## APK firmado

- Keystore: `keystore/tutorvirtual-release.jks` (alias `tutorvirtual`), claves en `keystore.properties`.
- Configuración: bloque `signingConfigs` de `app/build.gradle.kts`.
- APK: `apk/TutorVirtualESUCAR-release.apk`. Funciona con cualquier IP: se configura desde la app.

> El enunciado pide dejar el `.jks` en el repositorio. En un proyecto real nunca se publica.

## Estructura del proyecto

```
app/src/main/java/cl/duoc/tutorvirtual/
├── MainActivity.kt / TutorApp.kt   ← arranque, sesión y creación de repositorios
├── data/model/                     ← modelos (Rol, Perfil, Tarea, EventoCalendario, Hito...)
├── data/remote/                    ← Retrofit: TutorApi (propia), FeriadosApi (externa), DTOs, ErrorApi
├── data/local/room/                ← Room: hitos, tareas, adjuntos y copia del calendario
├── data/local/datastore/           ← DataStore: token, perfil, IP del servidor y ajustes
├── data/repository/                ← repositorios (interfaces + implementaciones)
├── validation/                     ← reglas de validación (Kotlin puro)
├── viewmodel/                      ← lógica de presentación (StateFlow)
├── nativo/                         ← cámara, archivos y notificaciones
└── ui/                             ← pantallas, componentes, navegación y tema
```

## Evidencia colaborativa

Historial de commits por integrante en GitHub y tablero de Trello (agregar enlace): _https://trello.com/..._
