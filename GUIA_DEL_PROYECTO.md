# Guía del proyecto: Tutor Virtual ESUCAR

Explicación completa de la **app de celular** y del **backend**, pensada para alguien que recién empieza con
aplicaciones móviles. Léela de arriba hacia abajo: cada parte usa conceptos de la anterior.

---

## 1. La idea en una frase

Una app Android para estudiantes de **Trabajo de Título** de ESUCAR. Muestra las tareas con su material (PDF, Word,
fotos), el **calendario académico 2026** y los hitos de cada estudiante. Las cuentas de usuario y el calendario
están en un **backend** que corre en el notebook. El celular se conecta a él por la **misma red WiFi**.

---

## 2. Conceptos básicos (glosario rápido)

| Palabra | Qué significa, en simple |
|---|---|
| **App (frontend)** | Lo que el usuario ve y toca en el celular. Está hecha en **Kotlin** con **Jetpack Compose**. |
| **Backend** | Un programa que corre en el notebook y guarda los datos compartidos. Está hecho en **Java** con **Spring Boot**. |
| **API REST** | Las "puertas" del backend. Cada puerta es una dirección, por ejemplo `POST /api/v1/auth/iniciar-sesion`. |
| **Endpoint** | Una de esas puertas (método + ruta). |
| **JSON** | El formato de texto en que viajan los datos. Ejemplo: `{"correo": "ana@esucar.cl", "password": "..."}` |
| **Métodos HTTP** | `GET` = leer · `POST` = crear · `PUT` = modificar · `DELETE` = borrar (esto es el **CRUD**). |
| **Código de estado** | El número que responde el backend: `200` OK · `400` datos malos · `401` sin sesión · `403` sin permiso · `404` no existe · `409` repetido. |
| **Token JWT** | Un "pase" firmado que entrega el backend al iniciar sesión. La app lo manda en cada petición para demostrar quién es. |
| **Hash (BCrypt)** | La contraseña cifrada que se guarda. No se puede volver atrás para obtener la contraseña real. |
| **Base de datos** | Donde se guardan los datos. El backend usa **H2**; el celular usa **Room** (SQLite). |
| **IP** | La "dirección" de un equipo en la red, por ejemplo `192.168.1.83`. |
| **MVVM** | La forma de ordenar la app: **M**odelo (datos) – **V**ista (pantalla) – **V**iew**M**odel (lógica). |

---

## 3. Cómo se conectan las piezas

```
   CELULAR (app Android)                                NOTEBOOK (backend Spring Boot)
 ┌──────────────────────────────┐        WiFi         ┌───────────────────────────────┐
 │ Pantallas (Compose)          │                     │ Controllers  (las rutas /api) │
 │        ↕                     │   HTTP + JSON       │        ↕                      │
 │ ViewModels (lógica)          │  ───────────────►   │ Services     (reglas)         │
 │        ↕                     │  ◄───────────────   │        ↕                      │
 │ Repositorios ──► Retrofit ───┼─────────────────────┤ Repositories (JPA)            │
 │        ↕                     │  "Bearer <token>"   │        ↕                      │
 │ Room / DataStore / archivos  │                     │ Base de datos H2 (./data)     │
 └──────────────────────────────┘                     └───────────────────────────────┘
              │
              └──► Internet: API pública de feriados de Chile (date.nager.at)
```

### ¿Qué se guarda en cada lugar?

| Dato | Dónde | Por qué |
|---|---|---|
| Usuarios y contraseñas | **Backend** (H2) | Así ninguna clave queda en el celular. El backend verifica todo. |
| Calendario académico | **Backend** (H2) + copia en Room | Es el mismo para todos. La copia permite verlo sin conexión. |
| Tareas | **Celular** (Room) | Se pidió mantenerlas en el celular. |
| PDF, Word, fotos | **Celular** (carpeta privada `files/material`) | Solo la app puede leerlos. El estudiante no puede modificarlos. |
| Hitos del estudiante | **Celular** (Room) | Son personales. |
| Token, perfil, IP del servidor, ajustes | **Celular** (DataStore) | Son datos simples de tipo clave–valor. |
| Feriados | **API externa** (internet) | Cumple el requisito de usar una API pública. |

---

## 4. El backend (carpeta `backend-springboot`)

### 4.1 Estructura

```
backend-springboot/
├── pom.xml                              ← librerías del proyecto (Maven)
└── src/main/
    ├── resources/application.properties ← puerto 8080, base de datos H2, clave del JWT
    └── java/cl/duoc/tutorvirtual/backend/
        ├── TutorVirtualBackendApplication.java  ← el main: arranca el servidor
        ├── models/        ← TABLAS de la base de datos
        │   ├── Usuario.java             (nombre, rut, correo, password cifrada, rol...)
        │   └── EventoCalendario.java    (titulo, fechas, categoria...)
        ├── repositories/  ← consultas a la base de datos (Spring las genera solas)
        │   ├── UsuarioRepository.java   (findByCorreo, existsByRut...)
        │   └── EventoRepository.java    (findAllByOrderByFechaInicioAsc)
        ├── dtos/          ← la FORMA del JSON que entra y sale
        │   ├── LoginDTO, RegistroDTO, PerfilDTO, PasswordDTO, RecuperarDTO, RolDTO   (entrada)
        │   └── UsuarioDTO, SesionDTO, RespuestaDTO, ErrorDTO                          (salida)
        ├── services/      ← REGLAS del negocio
        │   ├── AuthService.java         (login, registro, recuperar contraseña)
        │   ├── UsuarioService.java      (mi perfil, cambiar clave, administrar usuarios)
        │   ├── CalendarioService.java   (crear / editar / borrar actividades)
        │   ├── JwtService.java          (crear y leer tokens)
        │   └── RutValidador.java        (dígito verificador del RUT)
        ├── controllers/   ← las RUTAS de la API (reciben la petición y llaman al service)
        │   ├── AuthController.java      (/api/v1/auth/... y /api/v1/salud)
        │   ├── UsuarioController.java   (/api/v1/usuarios/...)
        │   └── CalendarioController.java(/api/v1/calendario/...)
        ├── config/
        │   ├── SecurityConfig.java      ← QUIÉN puede usar cada ruta (según su rol)
        │   ├── ApplicationConfig.java   ← BCrypt y cómo buscar un usuario
        │   └── DatosIniciales.java      ← al iniciar: 4 usuarios + calendario 2026
        ├── filters/JwtFilter.java       ← lee el token de cada petición
        ├── exceptions/                  ← errores → JSON con "mensaje"
        └── enums/                       ← Rol, Asignatura, CategoriaEvento
```

### 4.2 El camino de una petición (ejemplo: iniciar sesión)

1. La app envía `POST /api/v1/auth/iniciar-sesion` con `{"correo": "...", "password": "..."}`.
2. **SecurityConfig** permite esa ruta sin token (es pública).
3. **AuthController** recibe el JSON como un `LoginDTO`. `@Valid` revisa que el correo y la clave no vengan vacíos.
4. **AuthService** busca el usuario con **UsuarioRepository** y compara la clave con `passwordEncoder.matches(...)`.
5. Si la clave está bien, **JwtService** crea un token y se responde `{"token": "...", "usuario": {...}}`.
6. Si está mal, se lanza `ErrorNegocioException(401, "Correo o contraseña incorrectos")`. El **ManejadorErrores**
   la transforma en `{"status": 401, "mensaje": "Correo o contraseña incorrectos"}`.

### 4.3 El camino de una petición CON token (ejemplo: crear una actividad)

1. La app envía `POST /api/v1/calendario` con el header `Authorization: Bearer eyJhbGci...`.
2. **JwtFilter** lee el token, saca el correo y busca el rol del usuario (por ejemplo `PROFESOR_GUIA`).
3. **SecurityConfig** revisa la regla: escribir en el calendario exige `PROFESOR_GUIA` o `ADMIN`.
   - Si es estudiante, responde **403** y la app muestra "Tu rol no tiene permiso".
4. **CalendarioController** llama a **CalendarioService**, que revisa que la fecha de fin no sea anterior a la de
   inicio y guarda con `eventoRepository.save(...)`.

### 4.4 Los 4 roles

| Rol | Puede |
|---|---|
| `ESTUDIANTE` | Ver el calendario, ver tareas y material, manejar sus hitos. |
| `PROFESOR_GUIA` | Lo anterior + editar el calendario + publicar tareas y material **propios** + aprobar hitos. |
| `ADMIN` | Todo lo anterior + editar las tareas de **todos** los docentes + ver usuarios, cambiar roles y eliminar cuentas. |
| `VISITA` | **Solo mirar** (para una demo): ve tareas, material, calendario y hitos, pero no crea, edita ni borra nada, ni su perfil o contraseña. |

El registro público siempre crea un **ESTUDIANTE**. Solo un ADMIN puede convertir a alguien en docente.

### 4.5 Endpoints

| Método | Ruta | Quién |
|---|---|---|
| GET | `/api/v1/salud` | Todos (la app lo usa para "Probar conexión") |
| POST | `/api/v1/auth/iniciar-sesion` | Todos |
| POST | `/api/v1/auth/registro` | Todos |
| POST | `/api/v1/auth/recuperar` | Todos (genera un código de 6 dígitos) |
| POST | `/api/v1/auth/restablecer` | Todos (correo + código + nueva clave) |
| GET | `/api/v1/usuarios/me` | Con sesión (ver mi perfil) |
| PUT | `/api/v1/usuarios/me` · `/api/v1/usuarios/me/password` | Con sesión, excepto VISITA |
| GET | `/api/v1/usuarios` | ADMIN |
| PUT | `/api/v1/usuarios/{id}/rol` | ADMIN |
| DELETE | `/api/v1/usuarios/{id}` | ADMIN |
| GET | `/api/v1/calendario` | Con sesión |
| POST · PUT `/{id}` · DELETE `/{id}` | `/api/v1/calendario` | Docentes y ADMIN |

Para probarlos sin la app, abre en el navegador `http://localhost:8080/swagger-ui.html`.

> **Recuperar contraseña:** no hay servidor de correo, así que el backend devuelve el código en la respuesta
> (`codigoDemo`) y la app lo muestra en pantalla. En un sistema real ese código se enviaría por email.

---

## 5. La app de celular (carpeta `TutorVirtualESUCAR`)

### 5.1 Estructura (MVVM)

```
app/src/main/
├── AndroidManifest.xml      ← permisos: internet, red local, cámara, notificaciones
├── assets/material/         ← PDF de los programas de Título I y II (vienen dentro de la app)
└── java/cl/duoc/tutorvirtual/
    ├── MainActivity.kt      ← arranca la app: sin sesión → login · con sesión → app completa
    ├── TutorApp.kt          ← crea los repositorios UNA sola vez (y las tareas iniciales con su PDF)
    │
    ├── data/                          ←────────── M: MODELO / DATOS
    │   ├── model/           ← clases de datos: Perfil y Rol, Tarea, Adjunto, EventoCalendario, Hito...
    │   ├── remote/          ← conexión con el backend (Retrofit)
    │   │   ├── TutorApi.kt          (lista de endpoints)
    │   │   ├── ClienteHttp.kt       (cambia la IP y agrega el token en cada petición)
    │   │   ├── Dtos.kt              (forma del JSON)
    │   │   └── ErrorApi.kt          (tipos de error: sin conexión, 401, 403...)
    │   ├── local/room/      ← base de datos del celular: hitos, tareas, adjuntos, copia del calendario
    │   ├── local/datastore/ ← claves de DataStore (token, IP del servidor, ajustes)
    │   └── repository/      ← "puerta única" a los datos; los ViewModels solo hablan con estos
    │       ├── AuthRepository       (login, registro, perfil → backend)
    │       ├── CalendarioRepository (backend + copia en Room + feriados)
    │       ├── UsuariosRepository   (administración → backend)
    │       ├── TareaRepository      (tareas y archivos → SOLO celular)
    │       └── HitoRepository, PreferenciasRepository, GuiaRepository, FaqRepository
    │
    ├── validation/                    ← reglas de los formularios (RUT, contraseña, fechas, IP...)
    ├── viewmodel/                     ←────────── VM: VIEWMODEL (lógica de cada pantalla)
    ├── ui/                            ←────────── V: VISTA (pantallas Compose)
    │   ├── screens/auth/    (login, registro, recuperar contraseña)
    │   ├── screens/         (inicio, tareas, visor PDF, calendario, hitos, perfil, usuarios...)
    │   ├── components/      (campos con validación, selector de foto, selector de fecha...)
    │   └── navigation/      (rutas y barra inferior)
    └── nativo/                        ← recursos del teléfono: cámara, archivos, notificaciones
```

### 5.2 ¿Qué es MVVM? (con un ejemplo real: el login)

- **Vista** (`AuthScreens.kt → LoginScreen`): dibuja los campos y el botón. No decide nada. Cuando el usuario
  escribe, llama a `viewModel.onCorreoChange(...)`.
- **ViewModel** (`AuthViewModels.kt → LoginViewModel`): guarda el **estado** (`LoginUiState`: correo, errores,
  si está cargando...). Valida con `AuthValidator` y llama al repositorio.
- **Repositorio** (`AuthRepositoryRemoto`): llama al backend con Retrofit y guarda el token en DataStore.
- Cuando el token se guarda, `SesionViewModel` lo detecta y `MainActivity` cambia del login a la app.

Ventaja: la lógica no está mezclada con el diseño, así que se puede **probar con JUnit** sin abrir el celular.

### 5.3 Las tareas y sus archivos (todo en el celular)

1. Al abrir la app por primera vez, `TutorApp` llama a `cargarTareasIniciales()`. Se crean
   **"Trabajo de Título I"** y **"Trabajo de Título II"**, y su PDF se copia desde `assets` a la carpeta privada.
2. Un **docente** abre la tarea y toca **Archivo** (PDF / Word / imagen) o **Foto** (cámara).
   `TareaRepositoryLocal.agregarAdjunto` copia el archivo a `files/material/` y guarda su ruta en la tabla `adjuntos`.
3. Un **estudiante** ve la lista y toca un archivo:
   - **PDF** → se dibuja dentro de la app con `PdfRenderer` (pantalla `VisorDocumentoScreen`, de solo lectura).
   - **Imagen** → se muestra con zoom, sin opción de editar.
   - **Word** → se abre en otra app (Word / Docs) con permiso **solo de lectura**.
4. El estudiante **no ve** los botones Agregar / Quitar / Editar. Eso lo decide el **polimorfismo** de `Rol`
   (`rol.puedeEditarTarea(...)`). Los archivos están en la carpeta privada, así que nadie más puede tocarlos.

### 5.4 El calendario

- `CalendarioRepository.sincronizar()` descarga las actividades del backend y las guarda en Room.
  Si no hay conexión, la pantalla muestra lo último guardado.
- La pantalla dibuja una **grilla de mes**. No es una imagen: cada día es un elemento y los puntos de color
  indican el tipo de actividad. Se desliza con el dedo para cambiar de mes.
- Los **feriados** (en rosado) vienen de la API pública `date.nager.at`.
- Si el rol es docente aparece **"Nueva actividad"**, y cada actividad muestra los botones editar y eliminar.

### 5.5 POO en el proyecto (lo que pide el IE 1.3.1)

| Concepto | Dónde verlo |
|---|---|
| **Clases** | `Tarea`, `Adjunto`, `Perfil`, `EventoCalendario`... |
| **Herencia** | `Rol` → `Docente` → `ProfesorGuia` / `Administrador` (además `Estudiante` y `Visita`) (`data/model/Perfil.kt`) |
| **Polimorfismo** | Cada rol responde distinto a `puedeEditarCalendario`, `puedeEditarTarea`, `puedeModificarDatos`, `describirPrivilegios()` |
| **Interfaces** | `TareaRepository` tiene una versión real (`TareaRepositoryLocal`) y una falsa para las pruebas |
| **Excepciones** | `ErrorApi` (`SinConexion`, `NoAutorizado`, `SinPermiso`...) en la app y `ErrorNegocioException` en el backend |

---

## 6. Cómo ejecutarlo todo en tu notebook + celular (misma WiFi)

### Paso 1 · Iniciar el backend
En IntelliJ, abre `backend-springboot` y ejecuta `TutorVirtualBackendApplication`. También puedes hacerlo desde
una terminal:
```bash
cd backend-springboot
./mvnw spring-boot:run
```
Espera a que aparezca `Started TutorVirtualBackendApplication`. Para comprobarlo, abre
`http://localhost:8080/api/v1/salud` en el navegador del notebook; debe responder `{"mensaje":"OK"}`.

### Paso 2 · Averiguar la IP del notebook
En una terminal (cmd o PowerShell) escribe:
```
ipconfig
```
Busca **"Adaptador de LAN inalámbrica Wi-Fi" → Dirección IPv4**, por ejemplo `192.168.1.83`.
(No uses la de "Ethernet 2 / 192.168.56.x": esa es de VirtualBox.)

### Paso 3 · Permitir el puerto 8080 en el firewall de Windows (una sola vez)
Abre PowerShell **como administrador** y ejecuta:
```
netsh advfirewall firewall add rule name="TutorVirtual backend 8080" dir=in action=allow protocol=TCP localport=8080
```
Para comprobarlo, en el navegador **del celular** abre `http://192.168.1.83:8080/api/v1/salud`. Si ves
`{"mensaje":"OK"}`, el celular ya llega al notebook.

### Paso 4 · Instalar la app en el celular
Conecta el celular por USB (con depuración USB activada) y presiona **Run ▶** en Android Studio.
También puedes copiar el APK `apk/TutorVirtualESUCAR-release.apk` al celular e instalarlo.

### Paso 5 · Decirle a la app dónde está el backend
1. Abre la app. Si es Android 17, acepta el permiso de **dispositivos cercanos / red local**.
2. En el login, abajo, toca **"Servidor: ... · Cambiar"**.
3. Escribe la IP del paso 2 (ejemplo `192.168.1.83`) y toca **"Guardar y probar"**.
   Si aparece **"Conectado a http://192.168.1.83:8080/"**, ya está.
4. Inicia sesión con un usuario de prueba.

> Si cambias de red WiFi (por ejemplo en Duoc), la IP del notebook cambia: repite los pasos 2 y 5.
> No hace falta volver a compilar la app.

### Usuarios de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@esucar.cl` | `Admin2026` |
| Profesor guía | `profesor@esucar.cl` | `Profe2026` |
| Estudiante | `estudiante@esucar.cl` | `Alumno2026` |
| Visita (demo) | `visita@esucar.cl` | `Visita2026` |

### Si no conecta, revisa en este orden
1. ¿El backend está corriendo? (`http://localhost:8080/api/v1/salud` en el notebook)
2. ¿El celular y el notebook están en la **misma** WiFi? Las redes de invitados o las de algunas instituciones
   aíslan a los equipos entre sí. En ese caso usa el **hotspot del celular** y conecta el notebook a él.
3. ¿Abriste el puerto 8080 en el firewall? (paso 3)
4. ¿La IP en la app es la del adaptador **Wi-Fi**?
5. En el emulador de Android Studio la IP es siempre `10.0.2.2`.

---

## 7. Pruebas unitarias

```bash
./gradlew testDebugUnitTest                    # 112 pruebas
./gradlew createDebugUnitTestCoverageReport    # cobertura: app/build/reports/coverage/test/debug/index.html
```
Las pruebas están en `app/src/test`. Revisan los validadores, los roles, la lógica del calendario, los
ViewModels y los repositorios. En lugar del backend real usan versiones **falsas** (`testutil/Fakes.kt`), por eso
corren sin internet. La cobertura de la lógica es de aproximadamente **94 %** (el encargo pide 80 %).

---

## 8. Preguntas típicas de la defensa

- **¿Por qué las contraseñas no están en el celular?** Porque el backend es el único que las valida, y las guarda
  cifradas con BCrypt. El celular solo guarda el token.
- **¿Qué pasa si el token vence?** El backend responde 401. `InterceptorBackend` lo detecta y cierra la sesión, y
  la app vuelve al login.
- **¿Cómo sabe el backend qué rol tengo?** El token trae el correo. `JwtFilter` busca al usuario en la base de
  datos y obtiene su rol actual.
- **¿Cómo evitas que el estudiante modifique el PDF?** Los archivos están en la carpeta privada de la app. El visor
  es de solo lectura, y los botones de edición solo aparecen si el rol lo permite.
- **¿Dónde está la API externa?** En `FeriadosApi` (`TutorApi.kt`), que se consume con Retrofit. Los feriados
  aparecen en rosado en el calendario.
- **¿Qué recursos nativos usa?** Cámara, selector de archivos y galería, notificaciones y `PdfRenderer`.
- **¿Qué es `10.0.2.2`?** Es la dirección con la que el emulador ve al notebook. En un celular real se usa la IP
  WiFi del notebook.
