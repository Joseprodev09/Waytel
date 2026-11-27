# Waytel · Áurea Ciudad

App Android (Kotlin + Jetpack Compose) de **BAQ ÁUREA**, el programa del equipo Jesús Effect para el
reto QUIJAM 2034. Es la parte pública, **Áurea Ciudad**: toma tu ubicación actual y te dice qué ruta de
Transmetro te sirve para llegar a tu hotel o a un lugar turístico, dónde conseguir la tarjeta del bus y
dónde hay hidratación, sanitarios, descanso y asistencia.

*La Puerta de Oro hacia el mundo.*

## Dos modos

**Diseño ¡Ey, BAQ!:** los colores salen del logo y cada uno tiene una función fija: azul = moverse,
amarillo = tarjeta, verde = Encuentro (agua, sombra), rojo = avisos y contingencias, azul marino = textos.
Títulos con Baloo 2 (licencia OFL, `res/font`). Los corredores llevan pictograma (✈ B01, ⚽ B02, ciudad B03,
olas B04, mapa B05) y hay un botón **ES / EN** para cambiar el idioma dentro de la app.

**Modo Ciudadano** (abierto, sin registro):

| Pestaña | Pilar | Qué hace |
|---|---|---|
| **Cómo llegar** | Áurea Rumbo | Desde tu ubicación (o un punto de partida de prueba) hasta un hotel o lugar: opciones directas o con transbordo, pasos a pie y en bus, el corredor de orientación (B01–B05) y el punto de tarjeta. Botón **Cómo volver** (invierte origen y destino) y **Guía rápida Áurea Pass**. Al inicio: destinos con un toque, atajos a Agua, Tarjeta y Paradas, y "¿Por qué ir en Transmetro?". En cada viaje muestra los puntos Encuentro en el camino. Muestra arriba los avisos de evento activo y de contingencia. Si Transmetro no llega (aeropuerto, Puerto Colombia) no inventa una ruta: indica la parada más cercana y el corredor. |
| **Explorar** | Áurea Encuentro | Filtros por necesidad: **Paradas** (todas las paradas con las rutas que pasan), **Agua**, **Baños**, **Sombra y descanso**, **Información bilingüe**, **Tarjetas** (taquillas reales y quioscos de tarjeta precargada), **Comercio local**, **Turismo**, **Circuitos Rumbo Explora** (Centro/Barrio Abajo, Gran Malecón, Puerto Mocho/Mallorquín, con transporte, aforo y horario), hoteles y corredores. Con un evento activo aparece **Evento** (puntos de articulación y lanzaderas). Cada punto Encuentro tiene ficha: nivel **Esencial / Integral / Inteligente**, estado (**Disponible / Alta demanda / Contingencia**) y accesibilidad. |
| **Avisos** | Áurea Pulso | Avisos, cierres y rutas suspendidas; canales de emergencia (123); formulario para **reportar un problema** (señalización, accesibilidad, infraestructura, servicio) sin cuenta, que se revisa antes de publicarse. Botón **Admin** para entrar a BAQ Pulso. |

**BAQ Pulso · portal administrativo** (usuario y contraseña, misma base de datos que el portal ciudadano):

| Módulo | Qué hace |
|---|---|
| **Panel** | Evento seleccionado, demanda frente a capacidad libre por servicio (barra y semáforo), servicios con déficit, intervenciones pendientes e incidencias activas (contingencias, puntos fuera de servicio, rutas suspendidas, reportes por revisar). |
| **Simulador** | Crear, editar, borrar y comparar escenarios (asistentes, fechas, días, % colectivo, pasajeros por viaje, rotaciones, huéspedes simultáneos, personas por habitación, litros y kg por persona, capacidad operativa, reserva del residente y compromisos por servicio). Evalúa transporte de ida, transporte de regreso, alojamiento, agua y residuos; los resultados se recalculan con cada cambio. Para agregar otro servicio basta con definirlo en `Servicios.TODOS`. |
| **Soluciones** | Convierte cada déficit en una intervención (problemática, solución, ubicación, responsable, capacidad adicional, recursos, fecha límite, costo opcional, evidencia) con 5 estados: Pendiente → En evaluación → Aprobada → Recursos confirmados → Ejecución verificada. Muestra el déficit actual, el proyectado (si se ejecutan todas) y el verificado (solo las ejecutadas). Sin evidencia no se puede verificar. Se puede comunicar a la ciudadanía como aviso. |
| **Territorio** | Encuentro/agua/descanso, puntos BAQ Pass, alojamientos (disponibilidad reportada), destinos turísticos, comercio local, señalización, rutas y avisos e incidencias (reportes ciudadanos, contingencias, modo evento y avisos). Crear, editar, habilitar y deshabilitar; los cambios se ven al instante en el portal ciudadano (un punto deshabilitado aparece "Temporalmente fuera de servicio"). |

Escenario de demostración (hipotético): 65.000 asistentes, 65 % en transporte colectivo, 140 pasajeros por viaje,
20.000 huéspedes simultáneos, 2 personas por habitación → transporte 42.250 / 30.800 / déficit 11.450 plazas (82 viajes
equivalentes de ida, no necesariamente 82 vehículos); alojamiento 10.000 / 7.200 / 2.800 habitaciones; agua 65.000 /
80.000 L / sin déficit; residuos 32,5 / 25 / 7,5 t. Semáforo: verde suficiente, amarillo sobre el umbral configurable
(85 % por defecto), rojo déficit, gris dato desconocido.

## Acceso al modo Gestión

La app **no pide login al entrar**: residentes y visitantes la usan sin registrarse. En la pestaña
**Avisos** está el botón **Admin**, que pide usuario y contraseña.

Acceso de demostración: usuario `admin` · contraseña `aurea2034`.
En el código solo se guarda la huella SHA-256 de la contraseña (`ui/AdminAvisos.kt`).

Es una demostración: avisos, escenarios, intervenciones, ajustes territoriales, reportes y el modo evento se guardan en el teléfono (una sola base local que comparten los dos portales). En la versión real los
guardaría la base de datos de Áurea Pulso, con usuarios y permisos en el servidor.

Alcance: no hay pagos dentro de la app, no usa GPS de buses en tiempo real ni sensores, no exige cuenta
al ciudadano, y los puntos operativos (Encuentro, hidratación, tarjetas, comercio, lanzaderas) están solo
dentro del Distrito de Barranquilla. Puerto Colombia aparece únicamente como información turística y el
aeropuerto y el Portal de Soledad solo como conexiones del corredor B01.

Idiomas: español e inglés (según el idioma del teléfono). No requiere registro.

## Qué es real y qué no

Cada dato muestra su fuente con una etiqueta:

| Etiqueta | Qué incluye |
|---|---|
| **Dato real** | Rutas R1, B1, S1, GM, M, VM, A9-3 y A9-4 y estaciones troncales (OpenStreetMap); taquillas de las estaciones; hoteles y lugares |
| **Estimado** | Tiempos de viaje (no hay información en tiempo real) |
| **Pendiente de verificación** | Paraderos de las alimentadoras (no están en OpenStreetMap: se ubicaron cerca de lugares, hoteles y cruces) y sus horarios |
| **Simulado** | Puntos Áurea Encuentro, incluidas las 10 **Paradas Áurea** en paradas intermedias de las rutas (ubicación, nivel, estado, accesibilidad), hidratación, quioscos de tarjeta precargada, comercios vinculados, puntos de articulación de evento, aforos de los circuitos, capacidades del simulador, rutas alternas de contingencia y algunos avisos de demostración |

Los corredores **B01–B05** son señalización de orientación territorial, **no rutas nuevas de bus**:
B01 Aeropuerto · B02 Estadio · B03 Ciudad · B04 Costa · B05 Región.

## Abrir y ejecutar

1. Abre esta carpeta en **Android Studio** (Ladybug o más reciente) y espera a que sincronice Gradle.
2. Ejecuta en un teléfono o emulador (Android 8.0 / API 26 o superior).
   En el emulador puedes fijar la ubicación en **Extended controls → Location**
   (por ejemplo 10.90742, -74.80030, el Portal de Soledad).

El mapa es **OpenStreetMap** (librería osmdroid): no necesita clave de API ni cuenta de pago,
solo conexión a internet para descargar el mapa la primera vez.

> Evita guardar el proyecto dentro de **OneDrive**: bloquea los archivos que Gradle genera al compilar.

Pruebas del buscador de rutas: `./gradlew test`.

Puntos de partida de prueba (tocando **Cambiar**): Portal de Soledad, Joe Arroyo, Hotel El Prado, zona hotelera norte, Centro y Aeropuerto.

## Estructura

```
app/src/main/
├── assets/data/               Datos (ver "Qué es real y qué no")
│   ├── rutas.json             Rutas reales de Transmetro con su recorrido y paradas
│   ├── estaciones.json        Estaciones, paraderos y taquillas
│   ├── hoteles.json, lugares.json
│   ├── corredores.json        Corredores de orientación B01–B05
│   ├── encuentro.json         Puntos Áurea Encuentro (nivel, estado, accesibilidad)
│   ├── articulacion.json      Lanzaderas y puntos de articulación de evento
│   ├── circuitos.json         Circuitos Rumbo Explora
│   ├── senales.json           Señalización de orientación propuesta
│   ├── comercios.json
│   └── avisos.json
└── java/co/baq360/waytel/
    ├── MainActivity.kt
    ├── data/                  Lógica sin Android (se prueba con JUnit)
    │   ├── Modelos.kt         Formato de los JSON, fuentes de datos y modelo
    │   ├── Geo.kt             Distancias en metros
    │   ├── ConstructorRed.kt  JSON → red de rutas, destinos, corredores, puntos y avisos
    │   ├── Movilidad.kt       Rutas que pasan por cada parada
    │   ├── Planificador.kt    Búsqueda de opciones (directas y con transbordo)
    │   ├── Simulador.kt       Simulador urbano (5 servicios), escenarios, intervenciones y proyección
    │   └── Territorio.kt      Ajustes del administrador sobre el mapa y reportes ciudadanos
    └── ui/
        ├── AppWaytel.kt       Ubicación, pestañas y navegación
        ├── PantallaPlan.kt    Cómo llegar (mapa + opciones)
        ├── TarjetaOpcion.kt   Resumen y pasos de cada opción
        ├── PantallaDestino.kt Buscador de hoteles y lugares
        ├── PantallaExplorar.kt  Filtros por necesidad, fichas Encuentro, circuitos y evento
        ├── PantallaAvisos.kt
        ├── PantallaAdmin.kt   Login y modo Gestión (4 pestañas)
        ├── PantallaGestion.kt Panel, Simulador, Soluciones y Territorio de BAQ Pulso
        ├── AdminAvisos.kt     Acceso de demostración y datos de gestión guardados en el teléfono
        ├── Mapa.kt            Mapa OpenStreetMap (osmdroid) y dibujo del viaje
        ├── Comunes.kt         Marca, etiqueta de fuente, código de corredor
        ├── RutasViewModel.kt
        └── Tema.kt            Colores BAQ ÁUREA
```

## Cómo se calculan los tiempos

Son estimados y fijos (`Planificador.kt`):

| Valor | Usado |
|---|---|
| Velocidad a pie | 75 m/min; la distancia en línea recta × 1,3 |
| Velocidad del bus | 22 km/h + 20 s por parada |
| Espera | 6 min al subir, 5 min en cada transbordo |
| Caminata máxima a una parada | 1,3 km (2,6 km si no aparece nada) |
| Caminata máxima en un transbordo | 400 m (2 km en la búsqueda ampliada) |

No hay información de buses en tiempo real.

## Actualizar los datos

Los archivos de `app/src/main/assets/data/` se pueden editar a mano; vuelve a compilar después.
Las rutas vienen de las relaciones de OpenStreetMap 2382291 (R1), 2382289 (B1), 2382290 (S1),
17808836 (GM), 17808888 (M), 17808915 (VM), 6049076 (A9-3) y 6049077 (A9-4).

## Créditos

Mapa y recorridos © colaboradores de OpenStreetMap (ODbL).
BAQ ÁUREA · Equipo Jesús Effect · QUIJAM 2034 (escenario hipotético).
