<p align="center"><img src="docs/icono-512.png" width="128" alt="Ícono de Gestor de Equipos"></p>

# Gestor de Equipos

App Android para organizar proyectos en equipo: ciclos con una meta, tareas con responsable y fecha
límite, estimación de pesos por votación, entregas con archivos y un informe de contribución al cerrar
cada ciclo. Desde la versión 2.0 todo se comparte en la nube entre los miembros del equipo.

## Novedades de la 2.0

- **Todo en la nube y compartido**: los proyectos, ciclos, tareas y entregas se ven igual en el teléfono de cada miembro.
- **Buscar y agregar miembros** por nombre o correo, como "agregar amigos", sin invitaciones.
- **Permisos claros**: el creador del proyecto administra miembros y ciclos; el coordinador del ciclo reparte las tareas.
- **Descripción** opcional en las tareas.
- **Fechas validadas** al escribirlas a mano (`d/m/aaaa`): que existan, que el fin no sea antes del inicio, que no hayan pasado y como máximo un año.
- **Plantillas de peso de todos**: cualquiera puede crear una; el creador del proyecto elige cuál usar.
- **Archivos y enlaces** en las entregas: archivos de cualquier tipo (hasta 5 MB por entrega) y enlaces que se pueden tocar.
- **Sin anuncios**. Planes Gratis (hasta 3 proyectos creados) y Premium (ilimitados, pago simulado).

## Quién puede hacer qué

| Acción | Quién |
|---|---|
| Agregar / quitar miembros, borrar el proyecto | Creador del proyecto |
| Abrir ciclos, elegir o cambiar al coordinador | Creador del proyecto |
| Activar estimación de pesos y recompensas, elegir la plantilla | Creador del proyecto |
| Crear tareas, asignarlas, cerrar el ciclo | Coordinador del ciclo |
| Votar el peso (un voto), entregar, revisar entregas ajenas, salir del proyecto | Cualquier miembro (el creador no puede salir: puede borrar el proyecto) |
| Crear plantillas de peso | Cualquier usuario |
| Borrar una plantilla | Quien la creó, si ningún proyecto la usa |

## Arquitectura

- **SQLite Cloud** (base `listaAvatares.sqlite`, API REST Weblite con Retrofit) es la fuente de verdad.
- **Room** es solo una copia local: `SincronizadorNube` copia la nube en Room cada 5 s mientras una pantalla observa datos, con una sola consulta JSON. Cada cambio se escribe primero en la nube y luego se sincroniza.
- **MVVM sin Hilt**: las dependencias se arman a mano en `di/ContenedorApp.kt` y `ui/viewmodel/FabricaViewModel.kt`.
- **Firebase Authentication** para las cuentas (correo y contraseña) y **DiceBear** para los avatares.
- Kotlin 2.2, Jetpack Compose (Material 3), Room 2.8 (KSP), AGP 9, minSdk 28.

## Cómo compilar

1. Abrir el proyecto en Android Studio.
2. En `local.properties` (en la raíz, junto a `sdk.dir`) agregar la API key de SQLite Cloud.
   Pídansela al equipo y **nunca la suban** al repositorio:

   ```properties
   SQLITECLOUD_API_KEY=<tu-api-key>
   ```

3. Compilar y correr las pruebas:

   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```

## Documentación

- [`docs/api/sqlitecloud-gestor.yaml`](docs/api/sqlitecloud-gestor.yaml): Swagger de los datos de la app en SQLite Cloud.
- [`docs/api/sqlitecloud-historial.yaml`](docs/api/sqlitecloud-historial.yaml): Swagger del historial de avatares.
- [`docs/api/esquema-gestor.sql`](docs/api/esquema-gestor.sql): esquema completo de la base (11 tablas).
- [`docs/distribucion-app-distribution.md`](docs/distribucion-app-distribution.md): cómo compilar el APK firmado y repartirlo con Firebase App Distribution.

## Si la app dice que el servidor está en pausa

La base de SQLite Cloud es de plan gratis y se **pausa sola por inactividad**. Mientras está en pausa
la app muestra "El servidor de la app está en pausa…" y no puede leer ni guardar nada. Para reactivarla:
entrar a [dashboard.sqlitecloud.io](https://dashboard.sqlitecloud.io) → **Databases** → el nodo → reanudar.
En uno o dos minutos la app vuelve a funcionar.

## Equipo

- Ernesto ([ernesto-24](https://github.com/ernesto-24))
- Kadir Miranda
- Mauricio Tapia
- Rodri
- Tito
