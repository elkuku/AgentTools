# Die Android-App

Die App empfängt die Statistiken, die du aus Ingress teilst, speichert sie in deinem Konto und
zeigt sie mit deinen Medaillen. Alles, was sie zeigt, gibt es auch auf der
[Website](/de/guide/web).

## Startbildschirm {#home}

<img src="/screenshots/app/de/home.webp" alt="Startbildschirm" class="shot-phone right">

Nach der Anmeldung fasst der Startbildschirm dein Konto zusammen:

- **Meine Statistiken**: dein Agent, Level, AP, das Datum deines letzten Uploads und die Anzahl der
  Uploads und Sondermedaillen. **Öffnen** zeigt sie vollständig.
- **Meine Zeitleiste**: Uploads, Ereignisse, Reisen, Banner und Medaillen der Reihe nach. **Öffnen** zeigt sie.
- **Meine Banner**: wie viele Banner du veröffentlicht, erledigt und auf deiner Zu-erledigen-Liste
  hast.
- **Dein Profil**: was andere Benutzer von dir sehen. **Ändern** öffnet die Einstellungen.
- **Agenten**: die Agenten, die ihr Profil zeigen.
- **Aus Ingress teilen**: eine Erinnerung, wie du hochlädst.

Oben öffnet dein Profilbild das Kontomenü (deine E-Mail und Rolle, **Meine Statistiken**, **Meine Zeitleiste**,
**Meine Banner**, **Statistiken importieren**, **Einstellungen**, **Abmelden**), und ☰ öffnet das Funktionsmenü mit
**Agenten** und **Links** (abgemeldet hat ☰ **Links** neben **Anmelden**). Zieh einen Bildschirm nach unten, um ihn neu zu laden.

<div style="clear: both"></div>

## Deine Statistiken teilen {#share-your-stats}

1. Öffne in Ingress dein Agentenprofil und wähle **ALL TIME**.
2. Tippe auf die Teilen-Schaltfläche und wähle **AgentTools**.

Die Statistiken werden sofort gespeichert, auch wenn die App nicht geöffnet war. Bist du noch
nicht angemeldet, warten sie, bis du es bist. Dieselben Statistiken können nicht zweimal
gespeichert werden, und Statistiken eines anderen Agenten werden abgelehnt.

### Sieh, was sich geändert hat {#see-what-changed}

<img src="/screenshots/app/de/import-result.webp" alt="Was sich nach einem Upload geändert hat" class="shot-phone right">

Nach jedem Upload zeigt die App, was sich seit dem vorherigen geändert hat:

- **Medaillen-Upgrades**: die Medaillen, die eine neue Stufe erreicht haben. Onyx-Medaillen zählen
  jedes Mal erneut, wenn die Statistik den Onyx-Wert noch einmal erreicht (×2, ×3, …).
- Die gewonnenen **AP**.
- Jede gestiegene Statistik mit der Medaille, für die sie zählt, und wie viel bis zur nächsten
  Stufe fehlt (die negative Zahl).
- Dein neues Level, wenn du eines erreicht hast.

**Schließen** blendet das aus; die Statistiken bleiben gespeichert.

<div style="clear: both"></div>

## Meine Statistiken {#my-stats}

<div class="shots">
  <img src="/screenshots/app/de/my-stats.webp" alt="Meine Statistiken mit Medaillen" class="shot-phone">
  <img src="/screenshots/app/de/medal-details.webp" alt="Die Details einer Medaille" class="shot-phone">
  <img src="/screenshots/app/de/my-stats-medals.webp" alt="Sondermedaillen und Zusammenfassungen" class="shot-phone">
</div>

**Meine Statistiken** zeigt deinen neuesten Upload so, wie Ingress es tut:

- deinen Agentennamen mit Fraktionslogo und Level und deine C.O.R.E-Abomonate;
- deine **AP** und jede Medaille mit der Stufe, die deine Statistiken erreichen, von Bronze bis
  Onyx. Tippe auf eine Medaille, um die Statistik dahinter und die Werte jeder Stufe zu sehen;
- die Statistiken zu **Dronenet** und **Kinetics** und das Datum deines ersten und letzten Uploads;
- deine **Sondermedaillen** (Anomalie, Jährlich und Event);
- eine Zusammenfassung deiner **Banner** und deiner **Zeitleiste** (Uploads, Ereignisse, Reisen und
  Banner). Tippe darauf, um diese Bildschirme zu öffnen.

## Sondermedaillen {#custom-medals}

Anomalie-, Jahres- und Event-Medaillen sind nicht in den Statistiken, die Ingress teilt. Deshalb
liest die App sie aus Screenshots deines Medaillenrasters:

1. Öffne in Ingress dein Agentenprofil und mach Screenshots deiner Medaillen: oben, in der Mitte und
   unten, sodass jede Reihe auf mindestens einem davon ist.
2. Wähle sie alle in deiner Galerie-App aus und teile sie mit **AgentTools**.
3. Prüfe die Medaillen, die die App gefunden hat. Entferne die Häkchen bei falschen und setze sie
   bei den blassen (bei denen die App unsicher war), die stimmen.
4. Speichere. Die Medaillen werden zu denen hinzugefügt, die du schon hast; die höhere Stufe
   bleibt.

Die Screenshots werden auf deinem Handy gelesen; nur die Medaillen, die du speicherst, werden
hochgeladen. Das funktioniert mit und ohne die Abschnittsüberschriften von Ingress, auf Handys und Tablets. Teile die Original-Screenshots: Messenger komprimieren sie, dabei können Medaillen verloren gehen.

## Ältere Statistiken importieren {#import-stats}

Kontomenü → **Statistiken importieren** importiert, was du vor AgentTools gespeichert hast, z. B. auf
der 4e-website (dort: Kontomenü → **Migrate**). Wähle eine Datei auf deinem Handy:

- **Statistiken als CSV** (**Export CSV**): eine Kopfzeile mit den Spaltennamen (`datetime`,
  `nickname`, `faction`, `ap`, …) und eine Zeile pro Upload. Statistiken, die du schon hast, werden
  übersprungen, und nur Statistiken deines Agenten werden importiert.
- **Sondermedaillen als JSON** (**Export custom medals**): mit deinen zusammengeführt; eine
  Medaille, die du schon hast, behält die höhere Stufe.

Eine Statistikdatei wird Stück für Stück importiert, damit auch eine Datei mit Uploads aus Jahren
nicht in eine Zeitüberschreitung läuft. Danach zeigt die App, was sie importiert und übersprungen hat
und was sie nicht importieren konnte. Eine Datei darf bis zu 5 MB groß sein.

## Zeitleiste {#timeline}

<img src="/screenshots/app/de/timeline.webp" alt="Die Zeitleiste" class="shot-phone right">

Die Zeitleiste (Meine Statistiken → **Zeitleiste**) erzählt deine Ingress-Geschichte, das Neueste
zuerst, mit einer Marke für jedes Jahr:

- deine **Uploads** mit dem, was sich geändert hat: der erste Upload, neue Level, Rekursionen und
  Medaillen-Upgrades (Uploads, bei denen sich nur die AP geändert haben, werden ausgelassen);
- deine eigenen **Ereignisse**, z. B. eine Anomalie oder ein Missionstag, und **Reisen**: Ereignisse
  über mehrere Tage, mit einer Linie neben den Einträgen während der Reise;
- die **Banner**, die du erledigt hast, an dem Tag, an dem du sie erledigt hast;
- deine **Sondermedaillen** an dem Tag, an dem ihr Event endete, in der erreichten Stufe, sobald es vorbei ist: XM-Anomalien, Seasons, Operationen und Ingress-Jahre. Sie haben einen eigenen Filter **Event-Medaillen**..

Das Diagramm darüber zeigt deine AP im Zeitverlauf, mit einer Fahne für jedes Ereignis und einem
Band für jede Reise. Tippe auf eine Markierung für ihre Details.

Unter dem Diagramm wählt **Gesamter Zeitraum** einen Datumsbereich in einem Kalender, in dem nur
Tage mit einem Upload wählbar sind; das Diagramm zoomt darauf. Die Filter blenden
Medaillen-Upgrades, neue Level, Ereignisse, Reisen und Banner ein oder aus.

Umfasst die Zeitleiste mehr als ein Jahr, ist zuerst nur das oberste Jahr geöffnet. Tippe auf ein
Jahr, um seine Einträge zu öffnen oder einzuklappen.

### Statistiken vergleichen {#compare-stats}

**Vergleichen** neben dem Datumsbereich zeigt statt der Liste, was du zwischen zwei Uploads
erreicht hast: neues Level, Medaillen-Upgrades, wieder Onyx, C.O.R.E, Rekursionen und jede
gestiegene Statistik. Verglichen wird der erste Upload am ersten Tag des Bereichs mit dem letzten
an seinem letzten Tag; ohne Bereich dein erster Upload mit deinem neuesten. An einem Tag mit
mehreren Uploads wählst du die Uhrzeit (eine Liste bei mehr als vier); der frühere Upload ist immer
der Anfang.

**Ereignis hinzufügen** legt ein Ereignis mit Tag und Text an. Gib ihm ein Enddatum, um daraus eine
Reise zu machen. Reisen dürfen sich nicht überschneiden. Tippe auf ein Ereignis, um es zu ändern
oder zu löschen.

<div style="clear: both"></div>

## Banner {#banners}

<img src="/screenshots/app/de/banners.webp" alt="Meine Banner mit der Karte" class="shot-phone right">

**Meine Banner** zeigt deine Banner von [Bannergress](https://bannergress.com):

1. Tippe auf **Bei Bannergress anmelden** und melde dich auf der Seite an, die sich öffnet.
2. Die App synchronisiert die Banner, die du **veröffentlicht** hast (mit einer Mission deines
   Agenten), deine ganze **Erledigt**-Liste und deine **Zu-erledigen**-Liste und speichert sie in
   deinem Konto.

Die Karte hat einen Punkt, wo jedes Banner beginnt: erledigte, zu erledigende und veröffentlichte
in eigenen Farben. Die Schaltflächen unter der Karte blenden jede Liste ein oder aus. Darunter
stehen die Listen in derselben Reihenfolge, die Erledigt-Liste geöffnet; tippe auf eine
Überschrift, um eine ein- oder auszuklappen.

Tippe auf ein erledigtes Banner, um den Tag einzutragen, an dem du es gemacht hast: Dann ist es auf
deiner Zeitleiste. Event-Banner bekommen beim Synchronisieren den ersten Tag des Events.

Synchronisiere erneut, wann immer sich deine Listen ändern. Die Abmeldung von Google meldet dich
auch von Bannergress ab.

<div style="clear: both"></div>

## Agenten {#agents}

<div class="shots">
  <img src="/screenshots/app/de/agents.webp" alt="Die Liste der Agenten" class="shot-phone">
  <img src="/screenshots/app/de/agent-profile.webp" alt="Das Profil eines Agenten" class="shot-phone">
</div>

☰ → **Agenten** listet die Agenten, die ihr Profil zeigen, mit Fraktion und Level. Tippe auf einen,
um die Teile seines Profils zu sehen, die er zeigen will: seine neuesten Statistiken mit Medaillen,
seine Sondermedaillen, seinen Statistikverlauf und seine Banner. Wie bei **Meine Statistiken**
sind seine Zeitleiste und seine Banner dort zusammengefasst: Tippe auf **Zeitleiste** oder
**Banner**, um sie auf einem eigenen Bildschirm zu öffnen.

Admins haben außerdem ☰ → **Agenten verwalten**: alle Benutzer und was sie zeigen.

## Events {#events}

<div class="shots">
  <img src="/screenshots/app/de/events.webp" alt="Der Eventkalender" class="shot-phone">
  <img src="/screenshots/app/de/events-timeline.webp" alt="Die Event-Zeitleiste mit Details" class="shot-phone">
</div>

☰ → **Events** zeigt die Ingress-Events weltweit, auch ohne Anmeldung, wie auf der
[Website](/de/guide/web#events): den Kalender des Monats mit einem Punkt für jede Art eintägiger
Events, den Medaillen der Events, die an einem Tag beginnen, und einer farbigen Linie für jedes
Event über mehrere Tage. Tippe auf einen Tag, um nur seine Events zu sehen, und noch einmal für den
ganzen Monat; **Heute** springt zum aktuellen Tag. Entferne den Haken bei **Bezahlte Events** oder
**Mission Days**, um sie auszublenden.

Unter dem Kalender stehen die Events als Zeitleiste, die ältesten zuerst, mit **Heute** markiert.
Ein Event über mehrere Tage hat seine eigene Farbe: Seine Linie beginnt mit einem Kreis an seinem
ersten Tag und endet mit einem an seinem letzten. Jedes Event zeigt seine Medaille und seine
Daten; tippe darauf, um seine Seite zu öffnen, und auf **Details**, um zu sehen, was für die
Medaille zu tun ist.

Die App behält die zuletzt geladene Liste für offline; zieh nach unten, um sie neu zu laden.

## Geschichte {#history}

☰ → **Geschichte** listet vergangene Events auf, auch ohne Anmeldung, und speichert sie für die Offline-Nutzung:

- **XM-Anomalien** und **Mission Days** nach Jahren, mit Medaillen und Länderflaggen. Wenn du angemeldet bist, markiere einen Ort als besucht, um ihn deiner Zeitleiste hinzuzufügen.
- **Operationen**: die Global Ops, Campaigns und Challenges mit eigener Medaille, mit Daten und nötigen Aktionen.
- **Ingress-Jahre**: die Jahresmedaillen mit Daten und Level-Anforderungen.

Die Dokumente sind auf Englisch.

## Links {#links}

☰ → **Links** listet nützliche Seiten für Ingress-Agenten nach
Abschnitten, auch ohne Anmeldung; tippe auf einen Link, um ihn im Browser zu öffnen. Es ist dieselbe
Liste wie auf der [Website](/de/guide/web#links),
[docs/links.md](https://github.com/elkuku/AgentTools/blob/master/docs/links.md) im Repository:
**Link vorschlagen** öffnet sie auf GitHub.

Die App behält die zuletzt geladene Liste: Sie erscheint sofort und offline und wird bei jedem
Öffnen oder Herunterziehen neu geladen. Offline vor dem ersten Laden gibt es noch keine Liste.

## Einstellungen {#settings}

<img src="/screenshots/app/de/settings.webp" alt="Einstellungen" class="shot-phone right">

Die Einstellungen (Kontomenü → **Einstellungen**) enthalten:

- deinen **Agentennamen**, festgelegt durch deinen ersten Upload;
- **Für andere Benutzer sichtbar**: die Teile deines Profils, die andere angemeldete Benutzer sehen.
  Siehe [Datenschutz](/de/guide/privacy);
- die **Sprache**: die Sprache des Handys, Englisch, Deutsch oder Spanisch;
- die Version der App.

In den Dev- und Debug-Builds lässt sich dort auch der Server wechseln.

<div style="clear: both"></div>
