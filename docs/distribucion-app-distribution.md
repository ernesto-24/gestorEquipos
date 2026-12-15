# Distribuir la app con Firebase App Distribution

Guía para compilar el APK firmado y enviárselo a los testers. Se distribuye **solo como APK**, sin Play Store.

## 1. Requisitos (una sola vez por computadora)

- La llave de firma `upload-keystore.jks` guardada **fuera del proyecto** (por ejemplo `~/Claves/gestorequipos/`).
- En la raíz del proyecto, un archivo `keystore.properties` con la ruta absoluta de la llave:

  ```properties
  storeFile=/home/USUARIO/Claves/gestorequipos/upload-keystore.jks
  storePassword=...
  keyAlias=upload
  keyPassword=...
  ```

- En `local.properties`, la llave de SQLite Cloud: `SQLITECLOUD_API_KEY=...`

> `keystore.properties`, `*.jks`, `*.keystore`, `*.apk` y `*.aab` están en `.gitignore`: **nunca** se suben a GitHub.
> Si se pierde la llave, los testers tendrán que desinstalar la app para instalar versiones firmadas con una llave nueva.

## 2. Compilar el APK firmado

```bash
./gradlew assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`.
Si el archivo se llama `app-release-unsigned.apk`, Gradle no encontró `keystore.properties`.

Para cada versión nueva, suban `versionCode` (y si quieren `versionName`) en `app/build.gradle.kts`;
si no, Android no deja instalar la actualización encima de la anterior.

## 3. Subirlo a App Distribution

1. Entrar a la [consola de Firebase](https://console.firebase.google.com/) → proyecto **gestor-equipos-upb**.
2. Menú izquierdo: **DevOps y participación → App Distribution** → **Comenzar** (solo la primera vez).
3. Elegir la app Android `com.example.gestorequipos`.
4. Arrastrar `app-release.apk` a la zona de **Versiones**.
5. En **Testers y grupos**, escribir los correos de los testers (o crear el grupo `equipo` y usarlo).
6. En **Notas de la versión**, escribir qué cambió.
7. **Distribuir**.

## 4. Lo que hace cada tester

1. Abre el correo de invitación de Firebase **desde el teléfono** y acepta.
2. Instala la app **App Tester** de Firebase cuando se lo pida (o descarga el APK desde el enlace).
3. Permite instalar apps de fuentes desconocidas si Android lo pregunta.
4. Instala *Gestor de Equipos*. Las versiones nuevas llegan por correo y aparecen en App Tester.

## 5. Probar antes de distribuir

- Instalar el APK release en un teléfono propio (`adb install -r app/build/outputs/apk/release/app-release.apk`).
- Revisar: registro e inicio de sesión, recuperar contraseña, crear proyecto, avatar e historial, y **Eliminar mi cuenta** (en *Mi perfil*).

## 6. Publicar una versión nueva

1. Antes de compilar, en `app/build.gradle.kts` suban:
   - `versionCode`: un número entero **siempre mayor** que el de la versión anterior. Si no, los teléfonos no actualizan.
   - `versionName`: el nombre que ven los usuarios (por ejemplo `"2.0"`).
2. Compilar el APK firmado:

   ```bash
   ./gradlew assembleRelease
   ```

3. Subir `app/build/outputs/apk/release/app-release.apk` a App Distribution (pasos de la sección 3), con sus notas de la versión.
4. Los testers reciben el aviso por correo y en App Tester, y actualizan **sin desinstalar**, siempre que el APK
   se firme con la misma llave (`upload-keystore.jks`).

## 7. Notas de la versión 2.0

Para pegar en **Notas de la versión** de Firebase App Distribution:

```text
- Ahora todo se guarda en la nube: tu equipo ve los mismos proyectos, tareas y entregas en su teléfono.
- Busca a tus compañeros por nombre o correo y agrégalos al proyecto, sin invitaciones.
- El creador del proyecto abre los ciclos y elige al coordinador; el coordinador crea y reparte las tareas.
- Las tareas pueden tener descripción, y las fechas se revisan para que no haya errores.
- Cualquiera puede crear plantillas para votar el peso de las tareas.
- En las entregas puedes adjuntar archivos (hasta 5 MB) y enlaces que se abren con un toque.
- La app ya no tiene anuncios.
```
