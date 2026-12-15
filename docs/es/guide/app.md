# La app para Android

La app recibe las estadísticas que compartes desde Ingress, las guarda en tu cuenta y las muestra
con tus medallas. Todo lo que muestra también está en el [sitio web](/es/guide/web).

## Inicio {#home}

<img src="/screenshots/app/es/home.webp" alt="Pantalla de inicio" class="shot-phone right">

Después de iniciar sesión, la pantalla de inicio resume tu cuenta:

- **Mis estadísticas**: tu agente, nivel, AP, la fecha de tu última subida y el número de subidas y
  de medallas especiales. **Abrir** las muestra completas.
- **Mi línea de tiempo**: subidas, eventos, viajes, banners y medallas en orden. **Abrir** la muestra.
- **Mis banners**: cuántos banners publicaste, completaste y tienes en tu lista de pendientes.
- **Tu perfil**: lo que otros usuarios ven de ti. **Cambiar** abre los ajustes.
- **Agentes**: los agentes que muestran su perfil.
- **Compartir desde Ingress**: un recordatorio de cómo subir.

Arriba, tu foto de perfil abre el menú de la cuenta (tu correo y rol, **Mis estadísticas**, **Mi línea de tiempo**,
**Mis banners**, **Importar estadísticas**, **Ajustes**, **Cerrar sesión**), y ☰ abre el menú de funciones con **Agentes** y
**Enlaces** (sin sesión, ☰ tiene **Enlaces** junto a **Iniciar sesión**).
Desliza hacia abajo en una pantalla para recargarla.

<div style="clear: both"></div>

## Compartir tus estadísticas {#share-your-stats}

1. En Ingress, abre tu perfil de agente y elige **ALL TIME**.
2. Toca el botón de compartir y elige **AgentTools**.

Las estadísticas se guardan al instante, aunque la app no estuviera abierta. Si aún no has iniciado
sesión, esperan hasta que lo hagas. Las mismas estadísticas no se pueden guardar dos veces, y las
de otro agente se rechazan.

### Mira qué cambió {#see-what-changed}

<img src="/screenshots/app/es/import-result.webp" alt="Qué cambió después de una subida" class="shot-phone right">

Después de cada subida, la app muestra qué cambió desde la anterior:

- **Medallas mejoradas**: las medallas que alcanzaron un nuevo nivel. Las medallas de ónix vuelven
  a contar cada vez que la estadística alcanza otra vez el valor de ónix (×2, ×3, …).
- Los **AP** ganados.
- Cada estadística que subió, con la medalla para la que cuenta y cuánto falta para el siguiente
  nivel (el número negativo).
- Tu nuevo nivel de agente, si alcanzaste uno.

**Cerrar** lo oculta; las estadísticas quedan guardadas.

<div style="clear: both"></div>

## Mis estadísticas {#my-stats}

<div class="shots">
  <img src="/screenshots/app/es/my-stats.webp" alt="Mis estadísticas con medallas" class="shot-phone">
  <img src="/screenshots/app/es/medal-details.webp" alt="Los detalles de una medalla" class="shot-phone">
  <img src="/screenshots/app/es/my-stats-medals.webp" alt="Medallas especiales y resúmenes" class="shot-phone">
</div>

**Mis estadísticas** muestra tu última subida como lo hace Ingress:

- tu nombre de agente con el logo de la facción y el nivel, y tus meses de suscripción C.O.R.E;
- tus **AP** y cada medalla con el nivel que alcanzan tus estadísticas, de bronce a ónix. Toca una
  medalla para ver la estadística detrás y los valores de cada nivel;
- las estadísticas de **Dronenet** y **Kinetics**, y la fecha de tu primera y última subida;
- tus **medallas especiales** (anomalías, anuales y de eventos);
- un resumen de tus **banners** y de tu **línea de tiempo** (subidas, eventos, viajes y banners).
  Tócalos para abrir esas pantallas.

## Medallas especiales {#custom-medals}

Las medallas de anomalías, anuales y de eventos no están en las estadísticas que comparte Ingress,
así que la app las lee de capturas de pantalla de tu cuadrícula de medallas:

1. En Ingress, abre tu perfil de agente y haz capturas de tus medallas: arriba, en el medio y
   abajo, para que cada fila esté en al menos una de ellas.
2. Selecciónalas todas en tu app de galería y compártelas con **AgentTools**.
3. Revisa las medallas que encontró la app. Desmarca las incorrectas y marca las atenuadas (de las
   que la app no estaba segura) que sean correctas.
4. Guarda. Las medallas se añaden a las que ya tienes, conservando el nivel más alto.

Las capturas se leen en tu teléfono; solo se suben las medallas que guardas. Funciona con los encabezados de sección de Ingress activados o no, en teléfonos y tabletas. Comparte las capturas originales: las apps de mensajería las comprimen y se pueden perder medallas.

## Importar estadísticas antiguas {#import-stats}

Menú de la cuenta → **Importar estadísticas** importa lo que guardaste antes de AgentTools, p. ej. en
4e-website (allí: menú de la cuenta → **Migrate**). Elige un archivo en tu teléfono:

- **Estadísticas en CSV** (**Export CSV**): una fila de encabezado con los nombres de columna
  (`datetime`, `nickname`, `faction`, `ap`, …) y una fila por subida. Se omiten las estadísticas que
  ya tienes y solo se importan las de tu agente.
- **Medallas especiales en JSON** (**Export custom medals**): se combinan con las tuyas; una medalla
  que ya tienes conserva el nivel más alto.

Un archivo de estadísticas se importa por partes, para que ni un archivo con años de subidas agote el
tiempo de espera. Luego la app muestra lo que importó, lo que omitió y lo que no pudo importar. Un
archivo puede tener hasta 5 MB.

## Línea de tiempo {#timeline}

<img src="/screenshots/app/es/timeline.webp" alt="La línea de tiempo" class="shot-phone right">

La línea de tiempo (Mis estadísticas → **Línea de tiempo**) cuenta tu historia en Ingress, lo más
reciente primero, con una etiqueta para cada año:

- tus **subidas** con lo que cambió: la primera subida, nuevos niveles, recursiones y medallas
  mejoradas (se omiten las subidas en las que solo cambiaron los AP);
- tus propios **eventos**, p. ej. una anomalía o un día de misiones, y **viajes**: eventos de
  varios días, con una línea junto a las entradas durante el viaje;
- los **banners** que completaste, el día en que los completaste;
- tus **medallas especiales** el día en que terminó su evento, en el nivel que alcanzaste, una vez terminado: XM Anomalies, temporadas, operaciones y años de Ingress. Tienen su propio filtro **Medallas de eventos**..

El gráfico de arriba muestra tus AP a lo largo del tiempo, con una bandera para cada evento y una
franja para cada viaje. Toca una marca para ver sus detalles.

Debajo del gráfico, **Todo el período** elige un rango de fechas en un calendario donde solo se
pueden elegir los días con una subida; el gráfico se acerca a él. Los filtros muestran u ocultan
medallas mejoradas, nuevos niveles, eventos, viajes y banners.

Si la línea de tiempo abarca más de un año, al principio solo está abierto el primero de la lista.
Toca un año para abrir o contraer sus entradas.

### Comparar estadísticas {#compare-stats}

**Comparar**, junto al rango de fechas, muestra en lugar de la lista lo que ganaste entre dos
subidas: nuevo nivel, medallas mejoradas, ónix otra vez, C.O.R.E, recursiones y cada estadística
que subió. Compara la primera subida del primer día del rango con la última de su último día; con
todo el período, tu primera subida con la más reciente. En un día con varias subidas eliges la hora
(una lista si hay más de cuatro); la subida más antigua es siempre el inicio.

**Añadir evento** añade un evento con su día y su texto. Ponle una fecha de fin para convertirlo en
un viaje. Los viajes no pueden superponerse. Toca un evento para cambiarlo o eliminarlo.

<div style="clear: both"></div>

## Banners {#banners}

<img src="/screenshots/app/es/banners.webp" alt="Mis banners con el mapa" class="shot-phone right">

**Mis banners** muestra tus banners de [Bannergress](https://bannergress.com):

1. Toca **Iniciar sesión en Bannergress** e inicia sesión en la página que se abre.
2. La app sincroniza los banners que **publicaste** (con una misión de tu agente), toda tu lista de
   **completados** y tu lista de **pendientes**, y los guarda en tu cuenta.

El mapa tiene un punto donde empieza cada banner: completados, pendientes y publicados, cada uno
con su color. Los botones debajo del mapa muestran u ocultan cada lista. Debajo están las listas
en el mismo orden, la de completados abierta; toca un encabezado para plegar o abrir una.

Toca un banner completado para indicar el día en que lo hiciste: así aparece en tu línea de tiempo.
Los banners de eventos reciben el primer día del evento al sincronizarse.

Vuelve a sincronizar cada vez que cambien tus listas. Cerrar sesión en Google también cierra la
sesión en Bannergress.

<div style="clear: both"></div>

## Agentes {#agents}

<div class="shots">
  <img src="/screenshots/app/es/agents.webp" alt="La lista de agentes" class="shot-phone">
  <img src="/screenshots/app/es/agent-profile.webp" alt="El perfil de un agente" class="shot-phone">
</div>

☰ → **Agentes** lista a los agentes que muestran su perfil, con facción y nivel. Toca uno para ver
las partes de su perfil que eligió mostrar: sus estadísticas más recientes con medallas, sus
medallas especiales, su historial de estadísticas y sus banners. Como en **Mis estadísticas**,
su línea de tiempo y sus banners aparecen resumidos: toca **Línea de tiempo** o **Banners** para
abrirlos en una pantalla propia.

Los administradores tienen además ☰ → **Administrar agentes**: cada usuario con lo que muestra.

## Eventos {#events}

<div class="shots">
  <img src="/screenshots/app/es/events.webp" alt="El calendario de eventos" class="shot-phone">
  <img src="/screenshots/app/es/events-timeline.webp" alt="La línea de tiempo de eventos con detalles" class="shot-phone">
</div>

☰ → **Eventos** muestra los eventos de Ingress en todo el mundo, también sin iniciar sesión, como
en la [web](/es/guide/web#events): el calendario del mes con un punto por cada tipo de evento de un
día, las medallas de los eventos que empiezan ese día y una línea de color por cada evento de
varios días. Toca un día para ver solo sus eventos, y otra vez para todo el mes; **Hoy** va al día
actual. Desmarca **Eventos de pago** o **Mission Days** para ocultarlos.

Bajo el calendario los eventos forman una línea de tiempo, los más antiguos primero, con **Hoy**
marcado. Un evento de varios días tiene su propio color: su línea empieza con un círculo en su
primer día y termina con otro en el último. Cada evento muestra su medalla y sus fechas; tócalo
para abrir su página, y **Detalles** para ver lo que hay que hacer para la medalla.

La app guarda la última lista cargada para usarla sin conexión; desliza hacia abajo para cargarla
de nuevo.

## Historia {#history}

☰ → **Historia** lista eventos pasados, también sin iniciar sesión, y los guarda para usarlos sin conexión:

- **Anomalías XM** y **Mission Days** por año, con medallas y banderas. Con sesión iniciada, marca un lugar como asistido para añadirlo a tu línea de tiempo.
- **Operaciones**: las Global Ops, Campaigns y Challenges con medalla propia, con sus fechas y acciones necesarias.
- **Años de Ingress**: las medallas anuales, con sus fechas y requisitos de nivel.

Los documentos están en inglés.

## Enlaces {#links}

☰ → **Enlaces** muestra sitios útiles para agentes de
Ingress por secciones, también sin iniciar sesión; toca uno para abrirlo en el navegador. Es la
misma lista que en el [sitio web](/es/guide/web#links),
[docs/links.md](https://github.com/elkuku/AgentTools/blob/master/docs/links.md) en el repositorio:
**Proponer un enlace** la abre en GitHub.

La app guarda la última lista que cargó: aparece al instante y sin conexión, y se carga de nuevo
cada vez que la abres o deslizas hacia abajo. Sin conexión antes de la primera carga todavía no hay
lista.

## Ajustes {#settings}

<img src="/screenshots/app/es/settings.webp" alt="Ajustes" class="shot-phone right">

Los ajustes (menú de la cuenta → **Ajustes**) tienen:

- tu **nombre de agente**, fijado por tu primera subida;
- **Visible para otros usuarios**: las partes de tu perfil que ven otros usuarios con sesión
  iniciada. Consulta [Privacidad](/es/guide/privacy);
- el **idioma**: el idioma del teléfono, inglés, alemán o español;
- la versión de la app.

En las compilaciones de desarrollo y depuración también se puede cambiar ahí el servidor.

<div style="clear: both"></div>
