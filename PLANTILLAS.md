# Plantillas de práctica: Retrofit y Room

Dos moldes pequeños y aislados para copiar y adaptar en el examen:

- **Molde 1 – Retrofit:** "Consejo del día" (API `https://api.adviceslip.com/advice`).
- **Molde 2 – Room:** "Notas" (tabla `notas`, solo en el celular, no va a la nube).

Se abren desde **Mi perfil → "Práctica: API" / "Práctica: Room"**.

Rutas relativas a `app/src/main/java/com/example/gestorequipos/`.

---

## 1. La cadena de capas

```
            RETROFIT (internet)                         ROOM (celular)
  ┌──────────────────────────────┐        ┌──────────────────────────────┐
  │ ClienteRetrofitConsejo       │        │ AppDatabase (+ notaDao())    │
  │   └─ ConsejoApi  (@GET)      │        │   └─ NotaDao (@Query/@Insert)│
  │        devuelve DTO          │        │        devuelve Entity       │
  │   RespuestaConsejoDto        │        │   NotaEntity  (@Entity)      │
  └──────────────┬───────────────┘        └──────────────┬───────────────┘
                 │ toModel()                             │ toModel()
                 ▼                                       ▼
          Consejo (Model)                          Nota (Model)
                 │                                       │
                 ▼                                       ▼
        ConsejoRepositorio                       NotaRepositorio
                 │                                       │
                 ▼                                       ▼
   ConsejoViewModel (StateFlow<UiState>)   NotasViewModel (stateIn → StateFlow)
                 │                                       │
                 ▼                                       ▼
           ConsejoScreen                            NotasScreen

   ContenedorApp  → crea los repositorios una sola vez
   FabricaViewModel → crea los ViewModels pasándoles su repositorio
   Navegacion     → elige la pantalla, conecta ViewModel ↔ Screen
```

Regla de oro: **cada capa solo conoce a la de abajo**. La pantalla no sabe de
Retrofit ni de Room; solo recibe Models y llama funciones.

---

## 2. Archivos de cada molde (en el orden en que se crean)

### Molde 1 – Retrofit "Consejo del día"

| # | Archivo | Para qué sirve |
|---|---------|----------------|
| 1 | `datos/remoto/ConsejoDto.kt` | `RespuestaConsejoDto` + `ConsejoDto`: misma forma que el JSON, con `@SerializedName`. Incluye el mapper `ConsejoDto.toModel()`. |
| 2 | `datos/remoto/ConsejoApi.kt` | Interface de Retrofit con `@GET("advice")`. |
| 3 | `datos/remoto/ClienteRetrofitConsejo.kt` | `object` con `Retrofit.Builder()`, base URL `https://api.adviceslip.com/` y `GsonConverterFactory`. |
| 4 | `modelo/Consejo.kt` | Model `Consejo(id, texto)` que usa la app. |
| 5 | `datos/repositorio/ConsejoRepositorio.kt` | Llama a la API y devuelve `Consejo` (DTO → Model). |
| 6 | `ui/viewmodel/ConsejoViewModel.kt` | `ConsejoUiState(consejo, cargando, error)` en `StateFlow`; `cargar()` con try/catch. |
| 7 | `ui/pantallas/ConsejoScreen.kt` | Texto del consejo, botón "Otro consejo", ruedita de carga y error. |
| 8 | `di/ContenedorApp.kt` | `val consejoRepositorio = ConsejoRepositorio(ClienteRetrofitConsejo.api)` |
| 9 | `ui/viewmodel/FabricaViewModel.kt` | `initializer { ConsejoViewModel(contenedor().consejoRepositorio) }` |
| 10 | `ui/Navegacion.kt` | `Pantalla.PRACTICA_API` y su rama en el `when`. |

### Molde 2 – Room "Notas"

| # | Archivo | Para qué sirve |
|---|---------|----------------|
| 1 | `datos/local/entidades/NotaEntity.kt` | `@Entity(tableName = "notas")` con `id` autogenerado, `texto`, `creadaEn`. Incluye `NotaEntity.toModel()`. |
| 2 | `datos/local/dao/NotaDao.kt` | `observarTodas(): Flow`, `insertar` (`@Insert`), `borrar` (`@Delete`). |
| 3 | `datos/local/AppDatabase.kt` | `NotaEntity::class` en `entities`, `abstract fun notaDao()`, versión 10 → **11**. |
| 4 | `modelo/Nota.kt` | Model `Nota(id, texto, creadaEn)`. |
| 5 | `datos/repositorio/NotaRepositorio.kt` | `notas: Flow<List<Nota>>` (Entity → Model), `agregar`, `borrar`. |
| 6 | `ui/viewmodel/NotasViewModel.kt` | `notas` con `stateIn(...)`; funciones `agregar` y `borrar`. |
| 7 | `ui/pantallas/NotasScreen.kt` | Campo de texto + "Agregar" y lista con botón borrar. |
| 8 | `di/ContenedorApp.kt` | `val notaRepositorio = NotaRepositorio(baseDatos.notaDao())` |
| 9 | `ui/viewmodel/FabricaViewModel.kt` | `initializer { NotasViewModel(contenedor().notaRepositorio) }` |
| 10 | `ui/Navegacion.kt` | `Pantalla.PRACTICA_ROOM` y su rama en el `when`. |

Además, `ui/pantallas/PerfilScreen.kt` tiene los parámetros `onPracticaApi` y
`onPracticaRoom` y los dos botones.

---

## 3. Receta para el examen

### A) API nueva con Retrofit (ejemplo: "chiste", "perro", "clima"...)

1. **Mira el JSON** en el navegador (o en la consigna). Anota la forma exacta:
   ¿es un objeto `{ }` o una lista `[ ]`? ¿Hay objetos dentro de objetos?
2. **DTO** – copia `ConsejoDto.kt` como `XxxDto.kt`:
   - Una `data class` por cada `{ }` del JSON.
   - Cada campo con `@SerializedName("nombre_en_el_json")`.
   - Cambia el mapper: `fun XxxDto.toModel() = Xxx(...)`.
3. **Api** – copia `ConsejoApi.kt` como `XxxApi.kt`:
   - En `@GET("...")` pon solo la parte de la ruta **después** de la base URL.
   - Tipo de retorno = el DTO de afuera (o `List<XxxDto>` si es lista).
4. **Cliente** – copia `ClienteRetrofitConsejo.kt` como `ClienteRetrofitXxx.kt`:
   - Cambia `BASE_URL` (¡que termine en `/`!) y `XxxApi::class.java`.
5. **Model** – copia `modelo/Consejo.kt` como `modelo/Xxx.kt` con los campos que la pantalla necesita.
6. **Repositorio** – copia `ConsejoRepositorio.kt`: cambia la API y el `.toModel()`.
7. **ViewModel** – copia `ConsejoViewModel.kt`:
   - `XxxUiState(dato: Xxx? = null, cargando, error)`.
   - En `cargar()` llama a tu repositorio.
8. **Screen** – copia `ConsejoScreen.kt` y cambia los textos y los campos que se muestran.
9. **ContenedorApp** – `val xxxRepositorio = XxxRepositorio(ClienteRetrofitXxx.api)`.
10. **FabricaViewModel** – `initializer { XxxViewModel(contenedor().xxxRepositorio) }`.
11. **Navegacion** – agrega `XXX` al `enum Pantalla`, su rama en el `when`, y un botón que haga `pantallaActual = Pantalla.XXX`. Si vuelve al perfil, agrégala en `volver`.
12. Compila: `./gradlew assembleDebug`.

### B) Tabla nueva con Room (ejemplo: "contactos", "gastos", "libros"...)

1. **Entity** – copia `NotaEntity.kt` como `XxxEntity.kt`:
   - `@Entity(tableName = "xxx")` (nombre de tabla en plural, minúsculas).
   - `@PrimaryKey(autoGenerate = true) val id: Long = 0` + tus columnas.
   - Mapper `fun XxxEntity.toModel() = Xxx(...)`.
2. **Dao** – copia `NotaDao.kt` como `XxxDao.kt`:
   - En el `@Query` cambia `notas` por **el mismo nombre** de `tableName`.
3. **AppDatabase**:
   - Agrega `XxxEntity::class` a `entities = [...]`.
   - Agrega `abstract fun xxxDao(): XxxDao`.
   - **Sube `version` en 1.**
4. **Model** – copia `modelo/Nota.kt`.
5. **Repositorio** – copia `NotaRepositorio.kt`: cambia el Dao, el Entity y el Model.
6. **ViewModel** – copia `NotasViewModel.kt`: cambia el repositorio y el tipo de la lista.
7. **Screen** – copia `NotasScreen.kt`: un `OutlinedTextField` por cada campo que el usuario escribe.
8. **ContenedorApp** – `val xxxRepositorio = XxxRepositorio(baseDatos.xxxDao())`.
9. **FabricaViewModel** – `initializer { XxxViewModel(contenedor().xxxRepositorio) }`.
10. **Navegacion** – igual que en la receta de la API.
11. Compila: `./gradlew assembleDebug`.

---

## 4. Variantes frecuentes

### El JSON es una lista `[ ]`

```json
[ {"id": 1, "nombre": "Ana"}, {"id": 2, "nombre": "Luis"} ]
```

```kotlin
data class PersonaDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String
)

interface PersonaApi {
    @GET("personas")
    suspend fun obtenerTodas(): List<PersonaDto>   // ← List, sin "caja" de afuera
}

// Repositorio: convertir toda la lista
suspend fun obtenerTodas(): List<Persona> = api.obtenerTodas().map { it.toModel() }

// UiState
data class PersonasUiState(
    val personas: List<Persona> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)
```

Si la lista viene **dentro** de un objeto (`{"results": [ ... ]}`):

```kotlin
data class RespuestaPersonasDto(@SerializedName("results") val resultados: List<PersonaDto>)
// y en el repositorio: api.obtenerTodas().resultados.map { it.toModel() }
```

### Parámetros con `@Query` (lo que va después de `?`)

URL: `https://api.ejemplo.com/buscar?nombre=ana&limite=10`

```kotlin
@GET("buscar")
suspend fun buscar(
    @Query("nombre") nombre: String,
    @Query("limite") limite: Int = 10
): List<PersonaDto>
```

### Parámetros con `@Path` (parte de la ruta)

URL: `https://api.adviceslip.com/advice/117`

```kotlin
@GET("advice/{id}")
suspend fun obtenerPorId(@Path("id") id: Int): RespuestaConsejoDto
```

El nombre entre `{ }` debe ser igual al de `@Path("...")`.

### API con key

Opción 1 – como parámetro de la URL (`?apikey=...`):

```kotlin
@GET("weather")
suspend fun clima(
    @Query("q") ciudad: String,
    @Query("appid") clave: String = BuildConfig.CLIMA_API_KEY
): ClimaDto
```

Opción 2 – en un header:

```kotlin
@GET("datos")
suspend fun datos(@Header("Authorization") token: String = "Bearer ${BuildConfig.MI_KEY}"): DatosDto
```

Dónde guardar la key (igual que `SQLITECLOUD_API_KEY` en este proyecto):
1. En `local.properties`: `CLIMA_API_KEY=abc123` (no se sube a git).
2. En `app/build.gradle.kts`, dentro de `defaultConfig`:
   ```kotlin
   buildConfigField("String", "CLIMA_API_KEY", "\"${propiedadesLocales.getProperty("CLIMA_API_KEY", "")}\"")
   ```
3. Usar `BuildConfig.CLIMA_API_KEY` (import `com.example.gestorequipos.BuildConfig`).

En un examen rápido también vale ponerla directo en una constante, pero dilo.

### Room: buscar por id

```kotlin
// En el Dao
@Query("SELECT * FROM notas WHERE id = :id")
suspend fun buscarPorId(id: Long): NotaEntity?          // una vez, puede ser null

@Query("SELECT * FROM notas WHERE id = :id")
fun observarPorId(id: Long): Flow<NotaEntity?>          // se actualiza sola

// En el Repositorio
suspend fun buscarPorId(id: Long): Nota? = notaDao.buscarPorId(id)?.toModel()
```

El `:id` del SQL debe llamarse igual que el parámetro de la función.

Buscar por texto:

```kotlin
@Query("SELECT * FROM notas WHERE texto LIKE '%' || :busqueda || '%'")
fun buscar(busqueda: String): Flow<List<NotaEntity>>
```

### Room: actualizar con `@Update`

```kotlin
// En el Dao
@Update
suspend fun actualizar(nota: NotaEntity)          // busca la fila por su id

// En el Repositorio
suspend fun editar(nota: Nota, textoNuevo: String) {
    notaDao.actualizar(NotaEntity(id = nota.id, texto = textoNuevo, creadaEn = nota.creadaEn))
}

// En el ViewModel
fun editar(nota: Nota, textoNuevo: String) {
    viewModelScope.launch { repositorio.editar(nota, textoNuevo) }
}
```

Otras opciones útiles: `@Upsert` (inserta o actualiza), `@Insert(onConflict = OnConflictStrategy.REPLACE)`,
o una consulta directa `@Query("UPDATE notas SET texto = :texto WHERE id = :id")`.

---

## 5. Errores típicos y cómo arreglarlos

| Síntoma | Causa | Arreglo |
|---------|-------|---------|
| `IllegalArgumentException: baseUrl must end in /` | Falta la `/` final | `"https://api.adviceslip.com/"` |
| `Unable to create converter for class ...` | No se agregó Gson | `.addConverterFactory(GsonConverterFactory.create())` |
| `Expected BEGIN_OBJECT but was BEGIN_ARRAY` | El JSON es lista `[ ]` y el DTO es objeto | Devolver `List<XxxDto>` |
| `Expected BEGIN_ARRAY but was BEGIN_OBJECT` | Al revés: el JSON es `{ }` con una lista adentro | Crear el DTO de afuera (`RespuestaXxxDto`) |
| Los campos llegan `null` / 0 / vacíos | El nombre no coincide con el JSON | Revisar `@SerializedName("...")` letra por letra |
| `UnknownHostException` / `SecurityException: Permission denied (missing INTERNET permission?)` | Sin internet o sin permiso | `<uses-permission android:name="android.permission.INTERNET"/>` en el Manifest (este proyecto ya lo tiene) |
| `NetworkOnMainThreadException` | Llamar sin `suspend` / fuera de corrutina | Función `suspend` en la Api y llamarla en `viewModelScope.launch` |
| La app se cierra al fallar la red | No hay try/catch | `try { ... } catch (e: Exception) { error = ... }` en el ViewModel |
| `HTTP 401` / `403` | Falta la API key o es incorrecta | Revisar `@Query`/`@Header` de la key |
| `HTTP 404` | Ruta mal escrita | Base URL + ruta de `@GET` deben formar la URL exacta |
| `Room cannot verify the data integrity... changed schema but forgot to update the version number` | Cambiaste una Entity sin subir la versión | Subir `version` en `AppDatabase` (aquí hay `fallbackToDestructiveMigration`) |
| `There is a problem with the query: no such table: xxx` | `tableName` y el `@Query` no coinciden, o falta la Entity en `entities = [...]` | Usar el mismo nombre en los dos y agregar la Entity |
| `Cannot access database on the main thread` | Función del Dao sin `suspend` | `suspend fun` (o devolver `Flow`) |
| `Unresolved reference: notaDao` | Falta `abstract fun notaDao()` en `AppDatabase` | Agregarlo |
| `Cannot create an instance of class XxxViewModel` | No está en `FabricaViewModel` | Agregar su `initializer { ... }` |
| La lista no se actualiza al insertar | El Dao devuelve `List` en vez de `Flow` | `fun observarTodas(): Flow<List<XxxEntity>>` |
| La pantalla nunca muestra datos | Se olvidó `collectAsStateWithLifecycle()` o no se llama `cargar()` | `val estado by vm.estado.collectAsStateWithLifecycle()` y `init { cargar() }` |
| `when` must be exhaustive en Navegacion | Agregaste un valor a `Pantalla` sin su rama | Agregar `Pantalla.XXX -> { ... }` |
| El consejo se repite al tocar rápido | adviceslip guarda la respuesta ~2 segundos | Esperar un poco; no es un error del código |

Nota de este proyecto: como `AppDatabase` usa `fallbackToDestructiveMigration`,
cada vez que sube la versión se borran los datos locales. Las tablas de la nube se
vuelven a llenar solas, pero las **notas se pierden** (solo viven en el celular).
