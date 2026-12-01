# ESFOCAR Estudio — Documentación Técnica

Aplicación móvil académica desarrollada en **Kotlin** y **Jetpack Compose** para la asignatura **DSY1105 (Desarrollo de Aplicaciones Móviles)**. Su objetivo es ofrecer una herramienta de estudio, gestión de apuntes y autoevaluación con arquitectura **Offline-First**, permitiendo estudiar y rendir evaluaciones sin conexión a internet y sincronizando el progreso automáticamente al recuperar la red.

---

## 1. Arquitectura del Sistema

El proyecto sigue el patrón arquitectónico **MVVM (Model - View - ViewModel)** combinado con el patrón **Repository** e inyección manual de dependencias mediante un contenedor central (`AppContainer`):

* **Capa de Presentación (`ui/`):** Interfaces declarativas construidas con **Jetpack Compose (Material 3)**. Cada pantalla observa estados inmutables (`StateFlow`) expuestos por su `ViewModel` correspondiente.
* **Capa de Lógica y Estado (`ViewModel`):** Gestiona la lógica de negocio, validación de respuestas, cálculo de puntajes y transiciones de pantalla sobreviviendo a cambios de configuración.
* **Capa de Datos (`data/`):** Unifica el acceso a la base de datos local **Room (SQLite)** y el consumo de servicios externos (**API REST**), priorizando la disponibilidad local (*Offline-First*).
* **Utilidades de Sistema (`util/`):** Monitorización reactiva de conectividad de red (`NetworkMonitor`).

---

## 2. Stack Tecnológico

| Componente | Tecnología / Librería | Uso en el proyecto |
| :--- | :--- | :--- |
| **Lenguaje** | Kotlin | Lógica de negocio, corrutinas y flujos reactivos (`Flow` / `StateFlow`). |
| **Interfaz de Usuario** | Jetpack Compose + Material 3 | Pantallas, navegación (`Navigation Compose`), animaciones y componentes reactivos. |
| **Persistencia Local** | Room (`@Entity`, `@Dao`, `@Database`) | Almacenamiento offline de usuarios, documentos, preguntas, casos e historial de intentos. |
| **Red y API Externa** | Retrofit / Coroutines | Consumo de recursos externos (`PostsScreen`) y sincronización de resultados. |
| **Conectividad** | Android `ConnectivityManager` | Detección en tiempo real de pérdida y recuperación de conexión Wi-Fi / datos. |
| **Pruebas Unitarias** | JUnit 4 + `kotlinx-coroutines-test` | Validación automatizada de puntajes, estados y persistencia mediante DAOs en memoria. |

---

## 3. Estructura de Paquetes

```text
com.example.myapplication/
├── EsfocarApplication.kt          # Inicialización global de AppContainer
├── MainActivity.kt                # Punto de entrada y configuración de Compose
├── data/                          # Capa de datos y persistencia local (Room)
│   ├── AppContainer.kt            # Contenedor de dependencias (Repositorios, Sesión, Red)
│   ├── AppDatabase.kt             # Configuración de Room y entidades registradas
│   ├── Usuario.kt / UsuarioDao.kt # Gestión de cuentas locales
│   ├── Documento.kt / DocumentoDao.kt # Gestión de archivos PDF y Word locales
│   ├── Pregunta.kt                # Entidad de preguntas de autoevaluación y trivia
│   ├── CasoAplicado.kt            # Entidad de escenarios operativos simulados
│   ├── IntentoEvaluacion.kt       # Registro de resultados y estado de sincronización
│   ├── EvaluacionDao.kt           # Consultas SQL y operaciones reactivas de evaluación
│   └── EvaluacionRepository.kt    # Precarga offline, consultas y sincronización pendiente
├── ui/
│   ├── auth/                      # Inicio de sesión y registro (LoginScreen, RegistroScreen)
│   ├── documentos/                # Carga y lectura de apuntes (DocumentosScreen)
│   ├── evaluacion/                # Módulo de práctica y evaluación
│   │   ├── EvaluacionScreen.kt    # Vistas de menú, cuestionario, caso aplicado y resultados
│   │   └── EvaluacionViewModel.kt # Lógica de evaluación, retroalimentación y estadísticas
│   ├── externo/                   # Consumo de API externa (PostsScreen)
│   ├── main/                      # Contenedor principal y dashboard
│   │   ├── MainScreen.kt          # Scaffold, Drawer, BottomBar, banner offline y NavHost
│   │   └── InicioScreen.kt        # Resumen de progreso, métricas y accesos directos
│   └── navigation/                # Rutas y grafo principal (AppNavigation, Rutas)
└── util/
    └── NetworkMonitor.kt          # Observador del estado de conexión a internet
```

---

## 4. Modelo de Datos Local (Room)

La base de datos `AppDatabase` opera de forma local en el dispositivo con las siguientes entidades principales:

1. **`usuarios` (`Usuario`):** Almacena perfil del estudiante (`id`, `nombre`, `correo`, `salt`, `contrasenaHash`, `fechaRegistro`).
2. **`documentos` (`Documento`):** Referencias locales a guías de estudio en formato PDF o Word subidas por el usuario.
3. **`preguntas` (`Pregunta`):** Banco precargado por unidad temática con 4 alternativas, índice de respuesta correcta, retroalimentación técnica y bandera `esTrivia`.
4. **`casos_aplicados` (`CasoAplicado`):** Situaciones prácticas con descripción del escenario, pregunta de decisión, 3 alternativas y fundamento procedimental.
5. **`intentos_evaluacion` (`IntentoEvaluacion`):** Registra cada práctica completada (`usuarioId`, `tipo`, `unidad`, `puntajeObtenido`, `puntajeTotal`, `fecha`, `sincronizado`).

---

## 5. Flujo Offline-First y Sincronización

1. **Precarga Automática:** Al iniciar `EvaluacionViewModel`, `EvaluacionRepository.inicializarDatosOfflineSiEsNecesario()` verifica si existen preguntas y casos en SQLite; si la base está vacía, inserta el banco inicial para permitir el estudio inmediato sin internet.
2. **Retroalimentación Inmediata:** Durante una autoevaluación, trivia o caso aplicado, al seleccionar una alternativa se bloquea el cambio de respuesta, se resalta visualmente el resultado (verde/rojo) y se despliega el fundamento técnico antes de avanzar.
3. **Resiliencia ante Cortes de Red:**
    * `NetworkMonitor` escucha los eventos `onAvailable` y `onLost` del sistema Android.
    * Si se pierde el Wi-Fi durante una práctica, `MainScreen` despliega una alerta temporal (*Snackbar*) y mantiene activo un banner superior de **Modo offline activo** sin interrumpir el cuestionario.
    * Cada intento finalizado sin conexión se guarda localmente con `sincronizado = false`.
    * Al restablecerse la conexión, `EvaluacionRepository.sincronizarPendientes()` envía automáticamente los registros pendientes y actualiza su estado a `sincronizado = true`, reflejando las métricas actualizadas en `InicioScreen`.

---

## 6. Pruebas Unitarias

Las pruebas se encuentran en `app/src/test/java/com/example/myapplication/` y utilizan implementaciones en memoria (`FakeEvaluacionDao`) para ejecutarse en la JVM sin depender de un emulador:

* **`EvaluacionViewModelTest.kt`:**
    * Verifica la precarga automática del banco de preguntas y casos offline.
    * Comprueba que el puntaje no pueda alterarse tras visualizar la retroalimentación inmediata.
    * Valida el registro persistente de intentos de `AUTOEVALUACION`, `TRIVIA` y `CASO` con estado `sincronizado = false`.
    * Verifica el reinicio limpio de estado al regresar al menú principal.

Para ejecutarlas desde Android Studio: clic derecho sobre la carpeta `app/src/test` > **Run 'Tests in 'myapplication''**.

---

## 7. Requisitos de Ejecución

* **Android Studio:** Ladybug (2024.2) o superior.
* **JDK:** 17 o superior.
* **SDK Mínimo / Objetivo:** Android 8.0 (API 26) / Android 15 (API 35).
* **Permisos requeridos (`AndroidManifest.xml`):**
    * `android.permission.INTERNET`
    * `android.permission.ACCESS_NETWORK_STATE`
* **Nota para emulador:** Si se ejecuta en un dispositivo virtual con aceleración por hardware inestable, configurar **Graphics > Software - GLES 2.0** en el *Device Manager*.