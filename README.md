# Sphere Music

Reproductor Android nativo de música local, inspirado en la facilidad de uso de
Spotify en su claridad y navegación, con diseño e identidad propios, sin copiar
su marca ni sus pantallas. Kotlin, Jetpack Compose y Media3.
Interfaz en español, tema oscuro, acentos violeta/verde y portadas generativas
cuando el archivo no tiene una portada disponible.

## Qué incluye esta versión

- Apariencia personalizable: cuatro paletas de color, estilos Vinilo/Portada/Flotante,
  intensidad del fondo dinámico y movimiento opcional. Las preferencias se guardan
  localmente en el teléfono.
- Portadas y metadatos opcionales de MusicBrainz/Cover Art Archive cuando no hay
  portada local. El audio no se sube ni se modifica.
- Integración con Android Auto: catálogo por canciones, álbumes, favoritos y
  playlists, con reproducción mediante el mismo MediaSession de la app.
- Interfaz refinada: superficies grafito, tipografía jerarquizada, buscador sin
  bordes recargados y navegación con acentos violeta. Mantiene el inicio directo
  a la biblioteca, sin recomendaciones ficticias ni contenido online.
- Álbumes con portadas cuadradas y playlists con portada de una canción de la
  lista. Los contadores distinguen canciones, álbumes y playlists, y responden
  a la búsqueda; no cuentan archivos que ya no están en el dispositivo.
- Mini-reproductor flotante con control de reproducción destacado y progreso
  dibujado sin recomponer la biblioteca. El reproductor conserva el vinilo,
  incorpora favoritos junto al título y muestra el origen local del audio.
- Los cambios de posición no vuelven a filtrar, agrupar ni ordenar la biblioteca.
  Selección y conteos usan índices recordados; el vinilo y el ecualizador
  actualizan dibujo/capas gráficas sin recomposición por fotograma.
  Esto reduce trabajo de interfaz, pero la fluidez depende también del dispositivo
  y del tamaño de la biblioteca; no se garantiza una tasa de fotogramas.
- WhatsApp y WhatsApp Business excluidos por carpeta (no se borran archivos).
- Selección múltiple sin perder las portadas: mantén pulsada una canción o usa
  **Seleccionar canciones**; reproduce a continuación, agrega a playlist, comparte
  o borra con confirmación. **Seleccionar todas** usa el filtro visible.
  Reproducir a continuación respeta el orden de la lista, sin duplicar la canción
  actual ni reiniciarla. Compartir envía todos los audios seleccionados.
- Fondo oscuro adaptado al color dominante de la portada, con transición.
- Textos y controles claros también sobre fondos adaptados a la portada.
- Barra de reproducción limpia con degradado, avance suavizado, control ampliado
  al arrastrar y área táctil de al menos 48 dp.
- Ecualizador a la izquierda de **Desliza para ver letras**: bandas del dispositivo,
  presets Normal/Rock/Pop/Clásica/Graves/Voz y ajustes recordados. Disponible cuando
  Android proporciona un efecto para la sesión; informa si no puede aplicarlo.
- La cola se abre en la canción actual. **Reproducir a continuación** mueve o inserta
  un audio después del actual sin reiniciarlo; desactiva mezcla/repetir una para
  respetar la elección.
  Esta acción no se ofrece para la canción que ya está sonando.
- **Compartir canción** abre el selector de Android con el archivo de audio y
  un permiso temporal de lectura, no con su ruta privada.

- Biblioteca del dispositivo mediante MediaStore: canciones, álbumes y búsqueda.
- Inicio simplificado con buscador y lista, sin cartel promocional.
- La canción activa se destaca en las listas con un ecualizador animado mientras
  reproduce, y un indicador quieto al pausar.
- Reproductor sin pestañas: portada en disco de vinilo que gira al reproducir
  y conserva el ángulo al pausar. Desliza hacia arriba para leer las letras debajo
  de los controles, o toca **Desliza para ver letras**. Las animaciones se detienen
  al salir de la app y respetan la escala de animación del sistema.
- **Abrir cola de reproducción**, abajo a la derecha de los controles, abre la
  cola con reproducción, favoritos, acciones y arrastre. Atrás vuelve al
  reproductor sin reiniciar la canción. Las letras sincronizadas siguen la
  posición solamente cuando estás leyendo esa sección, sin saltar desde la portada.
- Barra de hora/batería oculta (reaparece temporalmente al deslizar desde arriba).
  Reproductor desplazable en pantallas pequeñas, horizontal o con letras grandes.
- Favoritos guardados localmente.
- Playlists locales: crear, renombrar, agregar/quitar canciones y eliminar listas.
  El menú de tres puntos está disponible en la biblioteca, cola y reproductor.
- Borrado real del audio desde ese menú, con confirmación previa y autorización
  de Android cuando corresponde. Se limpia la cola, favoritos y playlists;
  no se borran archivos de letras. Eliminar una playlist nunca borra sus audios.
- Orden predeterminado por fecha de incorporación a Android (más reciente
  primero), con opción A–Z. La elección se recuerda; no cambia una cola activa.
- Reproducción en segundo plano, notificación multimedia y controles de pantalla
  bloqueada; pausa al desconectar auriculares y gestión del foco de audio.
- Cola de reproducción, avance/retroceso, búsqueda temporal, mezcla y repetición.
- Arrastra el asa a la derecha de una canción en **Cola** para reordenarla, con
  desplazamiento automático en los bordes. TalkBack ofrece subir/bajar.
  Reordenar desactiva mezcla para respetar el orden manual, sin reiniciar el audio.
- Portadas de álbum disponibles en MediaStore.
- Letras incrustadas **USLT en MP3 ID3v2.3/v2.4**, o archivos `.lrc` / `.txt`
  vinculados desde el selector de archivos.
- Letras LRC sincronizadas, múltiples marcas de tiempo, offsets y salto al tocar
  una línea. Letras sin marcas de tiempo se muestran como texto.
- **Buscar letra** abre Google en tu navegador con `lyric + título + artista`.
  Copia el texto que quieras y vuelve a Sphere Music para revisarlo, editarlo
  y guardarlo como letra de la canción buscada.
- Sin anuncios, cuentas ni servidores propios. El acceso a Internet es opcional
  y solo se usa para la pestaña Streaming, las actualizaciones, y LRCLIB o
  MusicBrainz/Cover Art Archive cuando los activas.
- **Streaming y descargas** de canciones completas con licencia abierta desde
  Internet Archive y desde extensiones compatibles.

## Descargar e instalar en Android

Requiere **Android 8.0 o posterior**.

1. Abre [Actions → Android APK](https://github.com/retr0zer07/Music-Play/actions/workflows/android.yml).
2. Selecciona una ejecución exitosa y descarga **Sphere-Music-Android** en
   Artifacts (GitHub requiere iniciar sesión para descargar artifacts).
3. Extrae el ZIP y abre `Sphere-Music.apk` en el teléfono.
4. Autoriza la instalación desde ese navegador o gestor de archivos si Android
   lo solicita. Abre Sphere Music y permite el acceso a música.
5. Copia música al teléfono, por ejemplo a la carpeta `Music`, y toca actualizar.

Las versiones etiquetadas `v*` también publican el APK en
[Releases](https://github.com/retr0zer07/Music-Play/releases), sin necesidad de
descargar un artifact. GitHub aloja el código y el APK, **no ejecuta la app**;
GitHub Pages no es necesario para una aplicación nativa.

### Streaming y descargas

En **Explorar → Streaming**, busca una canción o artista. Los resultados de
Internet Archive (obras con licencia declarada y conciertos de su archivo de
música en vivo) y de tus extensiones son canciones completas; los de iTunes son
previews de 30 segundos y no se descargan.

- Al tocar una canción completa, los demás resultados completos forman la cola.
  Suena en segundo plano y con los controles de la notificación, igual que la
  música local. La siguiente canción se carga antes de que termine la actual.
- Se mantienen hasta dos minutos de audio en memoria y hasta 512 MB en caché
  para tolerar cortes breves de red. Un corte más largo sí detiene el audio.
- El botón de descarga guarda el archivo en `Music/Sphere Music`, y aparece en tu
  biblioteca. Si la conexión se corta, la descarga se reanuda; un archivo
  incompleto nunca se guarda. Toca el progreso para cancelar.
- Los MP3 sin etiquetas reciben título, artista, álbum y portada.

Favoritos y playlists son para música del dispositivo: descarga la canción para
usarlos. La licencia de cada obra la declara quien la publica en Internet Archive.

### Registros de extensiones

Desde **Perfil → Extensiones de música** se puede importar un registro JSON
HTTPS. Los enlaces `github.com/.../blob/...` se convierten automáticamente a
su URL `raw.githubusercontent.com`. Sphere nunca descarga ni ejecuta paquetes
JavaScript o `.sflx`; los proveedores que usen esos formatos se muestran como
requieren un adaptador.

Un proveedor compatible usa un manifiesto sin código:

```json
{
  "version": 1,
  "extensions": [{
    "id": "mi-proveedor",
    "display_name": "Mi proveedor",
    "description": "Música autorizada",
    "icon_url": "https://music.example/icon.png",
    "endpoints": {
      "search": "https://music.example/search",
      "stream": "https://music.example/stream/{id}",
      "download": false
    }
  }]
}
```

El registro se limita a 2 MB y 100 proveedores. Solo se aceptan endpoints HTTPS.
Las extensiones compatibles pueden habilitarse individualmente; esta versión
se buscan junto con el catálogo de previews. El endpoint `search` recibe
`?q=...` y debe devolver `{"results":[{"id":"...","title":"...","artist":"...",
"album":"...","artworkUrl":"https://...","streamUrl":"https://..."}]}`.
`streamUrl` puede omitirse si `endpoints.stream` contiene `{id}`. El botón de
descarga solo aparece si el proveedor declara `"download": true`. Sphere solo
acepta resultados y streams HTTPS; no ejecuta código de terceros.

### Actualizaciones desde la app

En **Perfil → Actualizaciones**, toca **Buscar** para consultar la release
estable más reciente de este repositorio. Si hay una versión nueva, la app
descarga el APK y abre el instalador de Android. Las preferencias, favoritos,
playlists y estadísticas se conservan. La primera vez Android puede pedir que
autorices a Sphere Music a instalar aplicaciones.

Las actualizaciones solamente funcionan entre APK firmados con la misma clave.
Los APK de desarrollo descargados desde Actions usan una clave de depuración y
no se pueden actualizar sobre un APK de release estable. La primera transición
desde una versión de depuración requiere instalar el release estable una vez;
las versiones posteriores se actualizan sin desinstalar.

Para publicar releases, el repositorio necesita una única keystore guardada como
secrets de GitHub Actions:

- `SPHERE_KEYSTORE_BASE64`: contenido Base64 de la keystore.
- `SPHERE_KEYSTORE_PASSWORD`: contraseña del almacén.
- `SPHERE_KEY_ALIAS`: alias de la clave.
- `SPHERE_KEY_PASSWORD`: contraseña de la clave.

La misma keystore debe reutilizarse en todos los tags `v*`. Cambiarla obliga a
Android a tratar el APK como otra aplicación y rompería las actualizaciones.

### Archivos que aparecen en la biblioteca

La biblioteca incluye el audio indexado por Android en almacenamiento
compartido, **excepto las carpetas de WhatsApp/WhatsApp Business**, aunque Android no lo marque como música; también puede incluir
grabaciones, tonos y podcasts. No se aplica un límite de duración ni de cantidad.
El botón actualizar vuelve a consultar el índice de audio, incluyendo los
volúmenes externos que Android expone en MediaStore.

Los archivos en carpetas privadas de otras apps, carpetas con `.nomedia`,
descargas offline cifradas o archivos todavía no indexados no son accesibles
mediante ese permiso. Si falta un archivo, cópialo a una carpeta pública como
`Music`, espera a que Android lo indexe y actualiza la biblioteca. No solicitamos
acceso total al almacenamiento ni prometemos acceso a archivos protegidos.

### Portadas y letras

Las portadas dependen de que Android haya indexado el arte del álbum. Si no están
disponibles, aparece una portada generada por la app. Para letras externas:

1. Reproduce una canción y abre **Letras**.
2. Toca **Vincular letras (.lrc / .txt)** y selecciona el archivo correspondiente.
3. La vinculación permanece guardada para esa canción. Cuando hay letra, los
   botones de vincular/cambiar carpeta se ocultan. Para sustituir una letra,
   usa **Vincular letras** en el menú de tres puntos del reproductor; la carpeta
   sigue disponible en la cabecera de la biblioteca.

### Letras automáticas por nombre

Toca la carpeta en la cabecera o **Carpeta de letras automáticas** en Letras.
Autoriza una carpeta una sola vez: se buscan archivos `.lrc` en ella y sus
subcarpetas, con permiso recordado. En Android 10+ se consulta primero **la misma
carpeta del archivo de audio**, si está dentro de la carpeta autorizada, usando
su ubicación y volumen de MediaStore. Autoriza la carpeta de tu música o una
carpeta superior; el permiso de audio por sí solo no permite leer los `.lrc`.
En otros proveedores/Android 8–9 se mantiene la búsqueda por nombre dentro del
árbol autorizado.

Se compara primero el nombre del archivo de audio sin extensión y luego su
título, sin distinguir mayúsculas. También se admite la variante de SnapTube
`nombre_private.lrc`, con preferencia por `nombre.lrc`. Ejemplo:
`Mi tema.mp3` → `Mi tema.lrc`. Se conserva la puntuación y se normaliza Unicode.
Si dos archivos tienen el mismo nombre, vincula uno manualmente para evitar
mostrar una letra incorrecta. Los vínculos manuales tienen prioridad; después
van los LRC automáticos y, si no hay coincidencia, las letras incrustadas.
La carpeta vecina se consulta al cargar la canción y las búsquedas sin resultado
refrescan el índice para detectar nuevas descargas. Toca actualizar para volver
a cargar letras de una canción que ya esté abierta. Si revocas el permiso o borras
archivos vinculados, la app avisa; vuelve a seleccionar la carpeta/archivo.

El selector admite proveedores locales y de documentos. El límite es **1 MB**;
se admiten UTF-8 y UTF-16 con BOM. Android moderno restringe el acceso directo
a archivos vecinos al audio: solo se buscan automáticamente `.lrc` dentro de
la carpeta autorizada y no se solicita acceso total al almacenamiento. Android
puede impedir seleccionar la raíz de almacenamiento o Descargas; usa una
subcarpeta como `Music/Letras` y concede acceso mediante el selector.

### Buscar y guardar texto copiado

En Letras, cuando no hay letra cargada, **Buscar letra** aparece junto a vincular
y cambiar carpeta. También está en el menú de tres puntos, incluso si ya hay
letra. Google recibe solamente la búsqueda `lyric + título + artista` mediante
el navegador externo; Sphere Music no descarga ni extrae texto de páginas web.

Selecciona y copia el texto en el navegador, luego regresa a la app. Aparece
una vista previa editable vinculada a la canción que buscaste, aunque haya
avanzado la reproducción. Toca **Guardar** para crear un `.txt` UTF-8 privado
de Sphere Music (máximo 1 MB). Tiene prioridad como letra vinculada y permanece
tras reiniciar. No modifica el audio ni sobrescribe archivos LRC/TXT externos.
Sin marcas de tiempo se muestra texto; no se generan tiempos automáticamente.
Los archivos privados desaparecen al desinstalar o borrar los datos de la app.

El portapapeles se consulta solamente al iniciar una búsqueda, al volver con
una búsqueda pendiente o al tocar **Pegar texto copiado** en la vista previa;
nunca en segundo plano ni fuera de ese flujo. Si no hay texto nuevo, no se
importa el contenido anterior automáticamente. Puedes pegar explícitamente,
editar o cancelar sin cambiar la letra anterior.

La búsqueda no limita la cola al resultado visible: al seleccionar una canción
se carga la colección actual (biblioteca, álbum o favoritos) para poder activar
la mezcla dentro del reproductor. La selección de mezcla se conserva al elegir
otra canción durante la sesión.
Al activar mezcla se genera un nuevo recorrido desde la canción actual, sin
reiniciarla; la siguiente no será la sucesora del orden normal si hay al menos
tres canciones. Cada canción se visita una vez por recorrido. Activar mezcla
también desactiva repetir una sola canción; puedes volver a elegir repetición.

### Playlists y borrado

En **Playlists**, toca **Crear playlist** y escribe un nombre único. Desde los
tres puntos de una canción, **Agregar a playlist** permite elegir una lista
existente o crear una con esa canción. Las listas conservan el orden de adición,
no duplican una canción y se guardan en el teléfono. Sus opciones permiten
renombrarlas o eliminarlas; dentro de una lista puedes quitar una canción sin
borrar su archivo.

**Borrar del teléfono** elimina solamente el audio seleccionado. Cancelar
cualquiera de las confirmaciones conserva el archivo y sus referencias.
Android 11+ muestra su diálogo de borrado; Android 10 puede pedir permiso
específico sobre el archivo. Android 8–9 requiere permiso de escritura en
almacenamiento, solicitado únicamente al intentar borrar.

El logo e icono adaptativo se generan a partir de `logo.svg`, conservando sus
formas, colores y degradado. Android 13+ también admite icono temático.

Ejemplo de LRC (texto original de demostración):

```text
[ti:Mi universo]
[ar:Sphere]
[offset:0]
[00:02.00]Una luz en mi universo
[00:06.50]Cada nota encuentra su lugar
```

## Desarrollo y validación

Necesitas JDK 17 y Android SDK con la plataforma 35 y build-tools 34.0.0.
Abre el proyecto en Android Studio o configura `ANDROID_HOME` / `local.properties`.

En Windows:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

En Linux/macOS:

```sh
bash ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.
Las pruebas cubren el parser LRC, lectura acotada de letras MP3 y formato de tiempo.
También cubren coincidencias de nombre, prioridad de archivo sobre título,
Unicode y rechazo de letras ambiguas.
Con un teléfono o emulador conectado, `:app:connectedDebugAndroidTest` comprueba
que también se incluya audio con `IS_MUSIC=0` y que la biblioteca coincida con
todo el índice accesible de MediaStore. El test crea un WAV silencioso temporal
y lo elimina al terminar. CI compila este APK de pruebas, pero su ejecución
requiere un dispositivo.

### GitHub Actions y publicación

El workflow se ejecuta en cada push a `main`, pull request y ejecución manual.
Compila, ejecuta pruebas y lint, y conserva el APK durante 30 días.
Para una versión descargable permanente, crea y sube una etiqueta:

```sh
git tag v0.1.0
git push origin v0.1.0
```

**Los APK publicados son previews de depuración**, no una distribución de
producción ni una publicación en Google Play. Para producción se necesita una
clave de firma estable guardada en GitHub Secrets, nunca en el repositorio,
y un flujo de firma de release. Los APK debug de ejecuciones diferentes pueden
usar claves distintas: Android podría exigir desinstalar una preview anterior
antes de instalar otra, perdiéndose favoritos y vínculos de letras.

## Alcance y comprobación en dispositivo

Esta primera versión no incluye descargas de letras,
ecualizador, playlists editables ni lectura de letras incrustadas en formatos
distintos de USLT MP3. El streaming admite archivos de audio directos, no HLS ni
DASH. Los formatos reproducibles dependen de los decodificadores de Android/Media3.
La última canción local y su posición se restauran en pausa al volver a abrir la app.
La cola se reconstruye a partir de la biblioteca cuando el proceso fue cerrado.

Antes de distribuir, comprobar en un teléfono Android 8 y uno Android 13+:

- Permiso concedido, denegado y habilitado desde ajustes.
- Biblioteca vacía, búsqueda, álbumes, favoritos y actualización tras copiar música.
- Portadas presentes/ausentes, audio dañado o archivo eliminado.
- Reproducción con pantalla apagada, controles de notificación y auriculares.
- Mezcla, repetición, cola y desplazamiento temporal.
- Letras USLT y LRC con offsets, selección de TXT y vínculo conservado al reabrir.
- Tamaños de pantalla pequeños, orientación horizontal y fuentes grandes.

La preview inicial se comprobó en un Samsung SM-S906U1 con Android 16:
inicio, permiso denegado/concedido, indexación y portadas, reproducción de un WAV
original de prueba, favoritos, mezcla, repetición, cola, servicio en segundo plano,
pausa y vinculación de un LRC mediante el selector de Android. Tocar una línea
del LRC desplazó la reproducción a su marca exacta de 30 segundos. GitHub Actions
ejecuta las 11 pruebas unitarias, lint y la compilación del APK. Esto no sustituye
la comprobación de todos los dispositivos y casos de la lista anterior.

En 0.1.1 se añadieron pruebas instrumentadas del índice de audio completo y del
orden de los controles (sin solaparse con las pestañas). El reproductor también
se verifica en vertical y horizontal con un WAV silencioso temporal, restaurando
la orientación original del dispositivo al terminar.

En 0.1.2 hay 15 pruebas unitarias y 4 instrumentadas. En el teléfono se comprobó
el orden reciente/A–Z y su persistencia, la autorización de una carpeta y la
carga automática de LRC en subcarpetas después de reiniciar el proceso. También
se verificó que arrastrar cambie el siguiente audio de la cola real y que mover
la canción actual conserve identidad, estado de pausa y posición exacta de
30 segundos. El nuevo logo SVG se comprobó visualmente en la cabecera.

La app solo accede al audio autorizado y a los documentos seleccionados.
Favoritos y vínculos se guardan en preferencias privadas, sin copia de seguridad.
No incluye música, portadas comerciales ni letras protegidas: usa tus propios
archivos y contenido que tengas derecho a utilizar.