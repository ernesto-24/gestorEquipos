# Diseño · Versión simple con DiceBear (MVVM + Retrofit + Room)

| Archivo | Contenido |
|---|---|
| `01_diagrama_clases` (.puml/.png/.svg) | Diagrama de clases con las capas MVVM |
| `02_bd_room` (.puml/.png/.svg) | Base de datos local Room |
| `03_secuencia_cache_avatar` (.puml/.png/.svg) | Cómo funciona la caché de avatares |

## Reparto de los requisitos

| Requisito | Qué hace |
|---|---|
| **Retrofit** | Descarga avatares PNG de `https://api.dicebear.com/9.x/{estilo}/png?seed={correo}` (gratis, sin clave) |
| **Room con caché** | Tabla `avatares`: guarda el PNG; sin internet se muestra el guardado |
| **Room local** | Proyectos, ciclos, tareas, entregas y usuarios. `DatosEjemplo` solo se usa para la carga inicial |
| **MVVM** | Pantalla → ViewModel (`StateFlow`) → Repositorio → Room / Retrofit |

## Lo nuevo en la app

- `ElegirAvatarScreen`: el usuario prueba estilos (adventurer, bottts, fun-emoji, lorelei, initials) y elige uno.
- `AvatarUsuario`: componente que muestra el avatar en listas de miembros, tareas y entregas
  (si no hay imagen, dibuja las iniciales).
- Login local: contraseña guardada con hash SHA-256 + sal en la tabla `usuarios`.

## Limitaciones (sin servidor)

- Los datos viven solo en el teléfono: los compañeros no ven los cambios de los demás.
- La fecha de entrega usa el reloj del teléfono.
