# GUÍA EXAMEN – API (Retrofit) y Base de datos (Room)

**Cómo usar:** copia cada bloque y reemplaza:
- `Xxx` → el nombre con mayúscula (ej. `Perro`)
- `xxx` → el mismo nombre con minúscula (ej. `perro`)

**Crear un archivo:** clic derecho en la carpeta → New → Kotlin Class/File → **File** → nombre → Enter.
Deja la línea `package ...` que aparece arriba y pega el código **debajo**.
Si sale "Add file to Git" → **Cancel**. Si algo sale rojo → cursor encima → **Alt+Enter** → Import.

⚠️ Nombres de archivo **sin espacios** (`PerroRepositorio`, no `Perro Repositorio`).

Carpetas (panel izquierdo, vista Android):
```
app > kotlin+java > com.example.gestorequipos
   ├ datos/remoto       → Dto, Api, Cliente
   ├ datos/local/entidades → Entity
   ├ datos/local/dao    → Dao
   ├ datos/repositorio  → Repositorio
   ├ modelo             → Model
   ├ di                 → ContenedorApp
   └ ui/viewmodel       → ViewModel, FabricaViewModel
```

---

# A) API con Retrofit (8 pasos)

**Antes:** abre la URL en el navegador. Si no carga → pide otra API.
Anota: **BASE URL** (hasta el último `/` antes de la ruta), **RUTA** (lo que sigue), y **2 o 3 campos** del JSON.

Ejemplo: `https://dog.ceo/api/breeds/image/random` → `{"message":"https://...jpg","status":"success"}`
- BASE URL = `https://dog.ceo/`
- RUTA = `api/breeds/image/random`
- CAMPOS = `message`, `status`

### 1. DTO → carpeta `datos/remoto` → archivo `XxxDto`
```kotlin
import com.example.gestorequipos.modelo.Xxx
import com.google.gson.annotations.SerializedName

data class XxxDto(
    @SerializedName("CAMPO1") val campo1: String?,
    @SerializedName("CAMPO2") val campo2: String?
)

fun XxxDto.toModel() = Xxx(dato1 = campo1 ?: "", dato2 = campo2 ?: "")
```
📝 **Qué cambiar y de dónde sale:**
- `Xxx` → tu nombre (ej. `Perro`). Sale del enunciado.
- `"CAMPO1"`, `"CAMPO2"` → nombres **exactos** de las llaves del JSON que viste en el navegador (ej. `"message"`, `"status"`). Una línea `@SerializedName` por cada campo que quieras usar; los demás del JSON se ignoran.
- `campo1`, `campo2` → nombre de la variable en Kotlin. Pon el mismo del JSON para no confundirte (ej. `message`, `status`).
- `String?` → el tipo según el valor del JSON: `"texto"` → `String?`, `12` → `Int?`, `12.5` → `Double?`, `true` → `Boolean?`.
- En el mapper: `dato1`, `dato2` → los nombres que pondrás en el **Model (paso 4)**; `campo1`, `campo2` → las variables de este DTO.
- `Xxx` saldrá **rojo** hasta crear el paso 4. Normal.

### 2. Api → carpeta `datos/remoto` → archivo `XxxApi`
```kotlin
import retrofit2.http.GET

interface XxxApi {
    @GET("RUTA")
    suspend fun obtener(): XxxDto
}
```
📝 **Qué cambiar y de dónde sale:**
- `Xxx` → tu nombre.
- `RUTA` → la **segunda mitad** de la URL, lo que va **después** de la BASE URL, **sin** `/` al inicio.
  ```
  https://dog.ceo/  +  api/breeds/image/random
  └ BASE (paso 3) ┘    └──── RUTA (aquí) ────┘
  ```
- ❌ No pongas la URL completa aquí.

### 3. Cliente → carpeta `datos/remoto` → archivo `ClienteRetrofitXxx`
```kotlin
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClienteRetrofitXxx {
    private const val BASE_URL = "BASE_URL_AQUI/"

    val api: XxxApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(XxxApi::class.java)
    }
}
```
📝 **Qué cambiar y de dónde sale:**
- `Xxx` → tu nombre (2 veces: `ClienteRetrofitXxx` y `XxxApi`, también en `XxxApi::class.java`).
- `"BASE_URL_AQUI/"` → la **primera mitad** de la URL, entre comillas y **terminando en `/`** (ej. `"https://dog.ceo/"`).
- ❌ **No toques** `.baseUrl(BASE_URL)`: se queda tal cual (es el nombre de la constante de arriba).
- Todo lo demás es igual siempre.

### 4. Model → carpeta `modelo` → archivo `Xxx`
⚠️ Al crear: **Kotlin Class/File → File** (no Java). El archivo debe terminar en **`.kt`**.
```kotlin
data class Xxx(
    val dato1: String,
    val dato2: String
)
```
📝 **Qué cambiar y de dónde sale:**
- `Xxx` → tu nombre.
- `dato1`, `dato2` → **los MISMOS nombres que usaste en el mapper del paso 1** (`Xxx(dato1 = ..., dato2 = ...)`). Si no coinciden, sale rojo.
  Ej.: mapper `Perro(imagenUrl = ..., estado = ...)` → aquí `val imagenUrl: String`, `val estado: String`.
- Nombres en español, como quieres que los use la app. Sin `?` (el mapper ya puso `""` si venía null).

### 5. Repositorio → carpeta `datos/repositorio` → archivo `XxxRepositorio`
```kotlin
import com.example.gestorequipos.datos.remoto.XxxApi
import com.example.gestorequipos.datos.remoto.toModel
import com.example.gestorequipos.modelo.Xxx

class XxxRepositorio(private val api: XxxApi) {
    suspend fun obtener(): Xxx = api.obtener().toModel()
}
```
📝 **Qué cambiar:** solo `Xxx` → tu nombre (usa **Ctrl+R → Replace All**).
- Si el JSON tiene "caja" afuera (ver variantes, sección C): `api.obtener().caja.toModel()`.
- Si es lista `[ ]`: ver sección C.

### 6. ViewModel → carpeta `ui/viewmodel` → archivo `XxxViewModel`
```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestorequipos.datos.repositorio.XxxRepositorio
import com.example.gestorequipos.modelo.Xxx
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class XxxUiState(
    val dato: Xxx? = null,
    val cargando: Boolean = false,
    val error: String? = null
)

class XxxViewModel(private val repositorio: XxxRepositorio) : ViewModel() {
    private val _estado = MutableStateFlow(XxxUiState())
    val estado: StateFlow<XxxUiState> = _estado.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _estado.value = XxxUiState(cargando = true)
            try {
                _estado.value = XxxUiState(dato = repositorio.obtener())
            } catch (e: Exception) {
                _estado.value = XxxUiState(error = "Error: ${e.message}")
            }
        }
    }
}
```
📝 **Qué cambiar:** solo `Xxx` → tu nombre (**Ctrl+R → Replace All**). Nada más.

### 7. Conectar en `di/ContenedorApp.kt` (debajo de `val consejoRepositorio = ...`)
```kotlin
    val xxxRepositorio = XxxRepositorio(ClienteRetrofitXxx.api)
```
📝 `xxx` minúscula y `Xxx` mayúscula → tu nombre. Si sale rojo → Alt+Enter → Import.

### 8. Conectar en `ui/viewmodel/FabricaViewModel.kt` (debajo de `initializer { ConsejoViewModel(...) }`)
```kotlin
        initializer { XxxViewModel(contenedor().xxxRepositorio) }
```
📝 Igual: `Xxx`/`xxx` → tu nombre. El nombre `xxxRepositorio` debe ser **idéntico** al del paso 7.

✅ Terminal: `./gradlew assembleDebug`

---

# B)
Base de datos con Room (8 pasos)

**Antes:** decide el nombre de la tabla y sus columnas (ej. tabla `gastos`: `descripcion`, `monto`).

### 1. Entity → carpeta `datos/local/entidades` → archivo `XxxEntity`
```kotlin
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "xxxs")
data class XxxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val columna1: String,
    val columna2: Double
)
```
📝 **Qué cambiar y de dónde sale:**
- `Xxx` → tu nombre (ej. `Gasto`).
- `"xxxs"` → nombre de la tabla en minúscula y plural (ej. `"gastos"`). Lo eliges tú o sale del enunciado.
- `columna1`, `columna2` → los datos que pide el enunciado (ej. `descripcion`, `monto`). Agrega o quita líneas según cuántos datos sean.
- Tipo de cada columna: `String` texto, `Int` entero, `Double` decimal, `Boolean` sí/no, `Long` fechas/números grandes.
- ❌ La línea `id` se queda igual.

### 2. Dao → carpeta `datos/local/dao` → archivo `XxxDao`
```kotlin
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface XxxDao {
    @Query("SELECT * FROM xxxs")
    fun observarTodos(): Flow<List<XxxEntity>>

    @Insert
    suspend fun insertar(item: XxxEntity)

    @Query("DELETE FROM xxxs WHERE id = :id")
    suspend fun borrar(id: Long)
}
```
📝 **Qué cambiar:**
- `Xxx` → tu nombre.
- `xxxs` (aparece 2 veces, dentro del SQL) → **exactamente** el `tableName` del paso 1 (ej. `gastos`).

### 3. Registrar en `datos/local/AppDatabase.kt`
- En `entities = [ ... ]` agrega `XxxEntity::class,`
- Sube `version = N` en **1** (ej. 11 → 12)
- Agrega dentro de la clase:
```kotlin
    abstract fun xxxDao(): XxxDao
```
📝 Está en `datos/local/AppDatabase.kt`. Mira cómo están las otras (`NotaEntity::class`, `notaDao()`) y agrega la tuya igual. **Sin subir la versión la app se cae.**

### 4. Model → carpeta `modelo` → archivo `Xxx`
```kotlin
data class Xxx(val id: Long, val columna1: String, val columna2: Double)
```
Y el mapper (puede ir en el mismo archivo, debajo):
```kotlin
fun XxxEntity.toModel() = Xxx(id, columna1, columna2)
```
📝 **Qué cambiar:** `Xxx` → tu nombre; `columna1, columna2` → **las mismas columnas del paso 1, en el mismo orden**. Si agregaste más columnas, agrégalas aquí también (con su tipo).

### 5. Repositorio → carpeta `datos/repositorio` → archivo `XxxRepositorio`
```kotlin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class XxxRepositorio(private val dao: XxxDao) {
    val todos: Flow<List<Xxx>> = dao.observarTodos().map { lista -> lista.map { it.toModel() } }

    suspend fun agregar(columna1: String, columna2: Double) =
        dao.insertar(XxxEntity(columna1 = columna1, columna2 = columna2))

    suspend fun borrar(id: Long) = dao.borrar(id)
}
```
📝 **Qué cambiar:** `Xxx` → tu nombre; `columna1, columna2` y sus tipos → los del paso 1. Si `Xxx`/`XxxEntity` salen rojos → Alt+Enter → Import.

### 6. ViewModel → carpeta `ui/viewmodel` → archivo `XxxViewModel`
```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class XxxViewModel(private val repositorio: XxxRepositorio) : ViewModel() {
    val lista: StateFlow<List<Xxx>> =
        repositorio.todos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun agregar(columna1: String, columna2: Double) =
        viewModelScope.launch { repositorio.agregar(columna1, columna2) }

    fun borrar(id: Long) = viewModelScope.launch { repositorio.borrar(id) }
}
```
📝 **Qué cambiar:** `Xxx` → tu nombre; `columna1, columna2` y tipos → los del paso 1 (en `agregar`).

### 7. Conectar en `di/ContenedorApp.kt` (debajo de `val notaRepositorio = ...`)
```kotlin
    val xxxRepositorio = XxxRepositorio(baseDatos.xxxDao())
```
📝 `xxxDao()` → el nombre de la función que agregaste en el paso 3.

### 8. Conectar en `ui/viewmodel/FabricaViewModel.kt` (debajo de `initializer { NotasViewModel(...) }`)
```kotlin
        initializer { XxxViewModel(contenedor().xxxRepositorio) }
```
📝 Igual que en la API: `Xxx`/`xxx` → tu nombre.

✅ Terminal: `./gradlew assembleDebug`

---

# C) Variantes (solo si el JSON es distinto)

**1. El JSON tiene una "caja" afuera:** `{"slip": {"id":1, "advice":"..."}}`
→ Haz 2 DTO: uno de afuera y uno de adentro.
```kotlin
data class RespuestaXxxDto(@SerializedName("slip") val slip: XxxDto)
```
En Api devuelves `RespuestaXxxDto`, y en Repositorio: `api.obtener().slip.toModel()`

**2. El JSON empieza con `[` (es una lista):**
→ En Api: `suspend fun obtener(): List<XxxDto>`
→ En Repositorio: `suspend fun obtener(): List<Xxx> = api.obtener().map { it.toModel() }`
→ En el UiState: `val dato: List<Xxx> = emptyList()`

**3. La URL tiene algo después de `?`** (ej. `...?country=BO`):
```kotlin
@GET("RUTA")
suspend fun obtener(@Query("country") pais: String): XxxDto
```

**4. La URL tiene un dato en medio** (ej. `.../users/5`):
```kotlin
@GET("users/{id}")
suspend fun obtener(@Path("id") id: Int): XxxDto
```

---

# D) Errores típicos
| Error | Solución |
|---|---|
| Palabra en rojo | Alt+Enter → Import |
| BUILD FAILED | Sube en la terminal y busca la línea que empieza con `e:` (dice archivo y línea) |
| `package` repetido | Borra uno |
| App se cae al abrir | Olvidaste el paso 7 u 8, o no subiste `version` (Room) |
| Dato llega vacío | El nombre en `@SerializedName` no es igual al del JSON |
| URL no carga en el navegador | La API está caída → pide otra |
| Archivo creado como `.java` | Bórralo y créalo con **Kotlin Class/File → File** |
| Rojo en el Model/mapper | Los nombres del Model (paso 4) no son iguales a los del mapper (paso 1) |