# Waytel

App Android (Kotlin + Jetpack Compose) del programa **Barranquilla 360 (BAQ360)**.
Toma tu ubicación actual y te dice qué ruta de bus te sirve para llegar a tu hotel o a un
lugar turístico de Barranquilla: dónde subir, dónde bajar, cuánto caminar y dónde comprar
o recargar la tarjeta del bus.

## Qué hace

1. **Tu ubicación**: pide permiso de ubicación y la usa como punto de partida.
   Si estás fuera de Barranquilla (o sin GPS) puedes elegir un punto de partida de prueba:
   Aeropuerto, Portal de Soledad, estación Joe Arroyo, zona hotelera norte o Centro.
2. **Destino**: buscas un hotel o lugar turístico (con o sin tildes); los más cercanos salen primero.
3. **Cómo llegar**: hasta 4 opciones ordenadas por tiempo total:
   - directas, con 1 transbordo o, para destinos lejanos, con 2;
   - si el destino está cerca, también "Ve caminando";
   - cuando dos rutas hacen el mismo tramo se muestran juntas ("R1 o B1").
4. **Detalle**: pasos a pie y en bus, paradas intermedias, horario de la ruta y el
   **punto de tarjeta** donde comprarla o recargarla antes de subir (en el bus no se paga en efectivo).
5. **Mapa** (Google Maps): tramos a pie punteados, tramos en bus con el color de la ruta,
   paradas de subida y bajada, y punto de tarjeta.

Idiomas: español, inglés y portugués (según el idioma del teléfono).

## Abrir y ejecutar

1. Abre esta carpeta en **Android Studio** (Ladybug o más reciente) y espera a que sincronice Gradle.
2. Crea una clave de **Google Maps SDK for Android** en Google Cloud Console
   (APIs y servicios → Credenciales → Crear clave de API, y activa "Maps SDK for Android").
3. En la raíz del proyecto, abre o crea `local.properties` y agrega:
   ```
   MAPS_API_KEY=tu_clave_aqui
   ```
   `local.properties` no se sube a git. Sin clave la app funciona, pero el mapa sale en gris.
4. Ejecuta en un teléfono o emulador (Android 8.0 / API 26 o superior).
   En el emulador puedes fijar la ubicación en **Extended controls → Location**
   (por ejemplo 10.8866, -74.7766, el aeropuerto).

Pruebas del buscador de rutas: `./gradlew test`.

## Estructura

```
app/src/main/
├── assets/data/             Datos copiados de la web BAQ360 (data/*.json)
│   ├── estaciones.json      Paradas, paradas frente a hoteles y puntos de tarjeta
│   ├── rutas.json           Recorridos sobre calles reales y paradas de cada ruta
│   ├── hoteles.json
│   └── lugares.json
└── java/co/baq360/waytel/
    ├── MainActivity.kt
    ├── data/                Lógica sin Android (se prueba con JUnit)
    │   ├── Modelos.kt       Formato de los JSON y modelo de la app
    │   ├── Geo.kt           Distancias en metros
    │   ├── ConstructorRed.kt  JSON → rutas con sus paradas ubicadas sobre el trazado
    │   └── Planificador.kt  Búsqueda de opciones (directas y con transbordo)
    └── ui/
        ├── AppWaytel.kt     Permiso y lectura de la ubicación, navegación
        ├── PantallaPlan.kt  Mapa + origen, destino y opciones
        ├── TarjetaOpcion.kt Resumen y pasos de cada opción
        ├── PantallaDestino.kt  Buscador de hoteles y lugares
        ├── Mapa.kt          Dibujo del viaje en Google Maps
        ├── RutasViewModel.kt
        └── Tema.kt          Colores BAQ360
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

Los archivos de `app/src/main/assets/data/` son los mismos de la carpeta `data/` de la web
BAQ360. Si cambian allá, cópialos aquí y vuelve a compilar.

## Créditos

Mapa © Google. Recorridos sobre calles de OpenStreetMap (© colaboradores de OpenStreetMap, ODbL).
Proyecto del equipo Jesús Effect para el reto QUIJAM 2034 (escenario hipotético).
