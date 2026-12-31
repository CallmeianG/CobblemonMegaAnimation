# Changelog

*Español más abajo.*

## 2.2.0 (English)

**Now on NeoForge too.**

- **NeoForge 1.21.1 version**, with the same animations, effects, camera shots, menu and commands as the Fabric one.
- **Download the file for your loader:** `fabric` or `neoforge` is in its name. The server and all players must use the
  same loader.
- **To play on NeoForge** you need NeoForge 21.1.214 or later and the NeoForge versions of Cobblemon 1.8.4, Cobblemon: Mega
  Showdown 1.4, Accessories, owo-lib and playerAnimator 2.0.4, plus the mods they ask for (Architectury and Kotlin for
  Forge). For now, owo-lib for NeoForge 1.21.1 is a beta.
- **On Fabric nothing changes** in the game, and your settings are kept.

## 2.1.0 (English)

**Update the server and all clients together.** Players still on 2.0.0 will not see the new animations.

### Wins and losses

- **When a battle between players ends, the winner and the loser each perform an animation**, with its own effects and
  camera. It also works when someone forfeits, but not against wild Pokémon.
- **24 animations:** 12 victories (a drill that pierces the heavens, confetti and fireworks, a disco, walking away from an
  explosion, a very sarcastic clap...) and 12 defeats (crying a river, sulking in a corner, blasting off, blaming the
  lag...).
- **You choose:** in the menu (**K**), pick one for winning and one for losing while your character shows it to you, leave
  it random, or choose none.
- **Use your own:** drop a `.json` made in Blockbench or Emotecraft on that screen. Other players see it without
  installing anything. Servers can turn this off with `/gamerule megaanimCustomAnimations false`, and you can hide other
  players' custom animations.
- The animation stops if you move, get hurt or start another battle.
- The item in your hand is hidden while it plays, so it does not get in the way. Custom animations hide your accessories
  too. Everything comes back when the animation ends.

### Dynamax and Gigantamax

- **Your trainer calls the Pokémon back, the Poké Ball grows giant and you send it flying.** Then your Pokémon appears
  and grows in the middle of a storm.
- **Dynamax Band:** five ways to send it: a throw, a bicycle kick, a free kick, a hammer throw and a dunk. One is picked at
  random, never repeating your last one.
- **Omni Ring:** it has its own animation too.

### Z-Moves

- **A dance for each type, and special ones for the Z-Crystals of certain Pokémon**, such as Pikachu, Snorlax or Mimikyu:
  27 in all. They work with the Z-Rings and with the Omni Ring.
- **Effects in the color of the type:** an aura grows as you dance and flies to your Pokémon in ribbons of light.

### Settings and data packs

- New menu sections for Dynamax, Z-Moves, and wins and losses.
- `mechanic` now accepts `dynamax` and `z_move`, and the new `crystals` field gives each Z-Crystal its own animation.

### For servers

- **New `/megaadmin` command, for operators**, on servers and worlds open to LAN:
  - `status <player>` shows whether they have the mod and what they have on, off or restricted.
  - `enable` and `disable` change their settings for them: animations, camera or effects, all of them or one section.
  - `restrict` and `allow` take the mod away from them on that server, fully or in part, and give it back.
  - `list` shows who has something restricted.
- Players are told in the chat, and what is restricted shows as locked in their menu.
- Its subcommands are translated into every language of the mod, and the English ones always work.

### And...

- The very silly thing can now happen with Dynamax and Z-Moves too.
- Gengar has started playing CS2 better, but only in his imagination.
- Lopunny's sensuality level has been lowered by 30%. Her purple hat has also been removed.
- Sylveon remembered she was a streamer and went back to streaming, only to forget again the next day.

## 2.0.0: The Tera Update (English)

**Update the server and all clients together.** Players still on 1.3.0 will not see the Terastallization animations.

### Terastallization

- **Your trainer now performs an animation when a Pokémon Terastallizes in battle.** The crystal waits for the throw, so
  everything lands at the right moment.
- **Tera Orb:** you take the real orb off your belt, charge it and send it flying at your Pokémon. There are five
  animations, including a punch and a volleyball spike. Each time a die picks one, never repeating your last one.
- **Omni Ring:** the dial spins to Terastallization, the ring opens into a bow of light and you shoot a crystal arrow.
- **Effects in the color of the Tera Type:** charge, flash, trail, impact, and shards when the crystal breaks.
- **Cinematic camera:** it follows the throw and pulls back to show the whole crystal.

### Settings

- **New settings menu for every player: press K** (you can change the key in Controls) or use Mod Menu.
- Turn animations, camera and light effects on or off, and pick the camera shot, for everything at once or separately
  for Mega Evolution, Terastallization and the Omni Ring. Your current settings are kept.
- The menu is fully translated into every supported language.
- **Changed:** `/megaanim` commands are now for operators only.

### And...

- Whatever activator you use, there is a 1 in 100 chance of something very silly.
- Snorlax has gone bald and blind after watching his favorite football team get relegated to the second division.
- Ceruledge has quit LoL. It seems it was the worst decision of his life.
- Dewott has realized that being obsessed with progressive music does not attract the females.

## 1.3.0 (English)

**Update the server and all clients together.**

- **Mega Bracelets now have four animations:** the classic one, crossed arms, a lunge and a pose looking over the
  shoulder. Each Mega Evolution rolls a die and never repeats your last one. Your last roll is saved with your player,
  even after leaving the game or dying.
- **Omni Ring:** you turn the dial on your wrist with your other hand, click by click, and the ring spins a quarter turn
  with each click until you pick Mega Evolution. Then you aim it at your opponent with your arm stretched out.
- **For data packs:** any activator can now have several animations with the new `variants` field, and one per
  battle mechanic with `mechanic` (only Mega Evolution plays for now).
- Removed the mysterious Lavender Town music. Nobody will hear those frequencies anymore.

## 1.2.0 (English)

**Update the server and all clients together.**

- **Four new animations:** Korrina's glove (punch, front kick and karate stance, with a combo while
  waiting), May's bracelet (twirl and show pose), Brendan's Mega Cuff (leap and ground punch) and the Mega Ring
  (sweeping arc and hero pose). Each one has its own waiting motion.
- **Zinnia's anklet:** the arms now point inwards, in a fighting guard.
- **Orb of light:** it now sits on every activator's stone and follows it as you move, a little smaller and no longer cut
  by your arm or head.
- Removed MissingNo.

## 1.1.0 (English)

**Update the server and all clients together.**

### New

- **New pixel-art effects:** rising bubble helixes, stars drawn into the orb, a ground ring, a flash and star trails.
- **Mega Evolution symbol:** the finale now shows Mega Showdown's own Mega symbol above you.
- **Reworked cameras:** all five shots are closer, keep moving, avoid walls and your Pokémon, and adapt to your field of
  view.
- **New animation for Diantha's charm:** one hand on the necklace, the other raised high.
- **A waiting motion per accessory:** Maxie's glasses, Lysandre's ring, Archie's anchor, Diantha's charm and Lisia's
  tiara each have their own.
- **Better bounce** for bracelets and the anklet.

### Fixed

- **PvP:** the animation now starts only when every player has confirmed their move.
- **PvP:** if several trainers Mega Evolve in the same turn, the animations play one after another, in battle order.
- The pose no longer stays frozen if the battle ends before the Pokémon transforms.

## 1.0.0 (English)

First release, for Minecraft 1.21.1 (Fabric), Cobblemon 1.8.4 and Cobblemon: Mega Showdown 1.4.

- **Player animation on Mega Evolution in battle**, chosen by the equipped activator. Eight built-in entries:
  bracelets and rings, Lysandre's ring, Archie's anchor, Diantha's charm, Maxie's glasses, Lisia's tiara, Zinnia's
  anklet, and a default one.
- **In sync with the transformation:** the animation starts as soon as you confirm Mega Evolution, holds its key pose
  and finishes when the Pokémon has actually changed form.
- **Light effects:** an orb of light with rays forms on the activator, sparks are drawn into it, then it bursts with a
  shockwave; two spirals (pink for the trainer, cyan for the Pokémon) rise around the player and form an original
  Mega stone emblem above them.
- **Cinematic camera** for your own animation, with five shots: orbit, top, side, behind and overview (you and your
  Pokémon together).
- **Multiplayer:** nearby players see your animation, also if they arrive halfway through.
- **Per-player settings:** `/megaanim config` screen (or Mod Menu, optional) and commands to turn animations, camera
  and particles on or off and to pick the camera shot.
- **Data-driven:** add or replace animations with a resource pack and a data pack; see
  [docs/adding-animations.md](docs/adding-animations.md).
- Translations: English, Spanish (Latin America and Spain), Brazilian Portuguese, Russian and Simplified Chinese.
  Command names follow the game language.

Out of battle, Mega Evolution is only logged; there is no animation.

---

## 2.2.0 (Español)

**Ahora también en NeoForge.**

- **Versión para NeoForge 1.21.1**, con las mismas animaciones, efectos, tomas de cámara, menú y comandos que la de Fabric.
- **Descarga el archivo de tu cargador:** lleva `fabric` o `neoforge` en el nombre. El servidor y todos los jugadores tienen
  que usar el mismo cargador.
- **Para jugar en NeoForge** necesitas NeoForge 21.1.214 o posterior y las versiones de NeoForge de Cobblemon 1.8.4,
  Cobblemon: Mega Showdown 1.4, Accessories, owo-lib y playerAnimator 2.0.4, más los mods que ellos piden (Architectury y
  Kotlin for Forge). Por ahora, owo-lib para NeoForge 1.21.1 es una beta.
- **En Fabric no cambia nada** en el juego, y se conservan tus ajustes.

## 2.1.0 (Español)

**Actualiza a la vez el servidor y todos los clientes.** Quien siga en la 2.0.0 no verá las animaciones nuevas.

### Victorias y derrotas

- **Al acabar una batalla entre jugadores, quien gana y quien pierde hacen cada uno una animación**, con sus propios
  efectos y su cámara. También si alguien se rinde, pero no contra Pokémon salvajes.
- **24 animaciones:** 12 victorias (un taladro que atraviesa el cielo, confeti y fuegos artificiales, una disco, irse sin
  mirar una explosión, un aplauso muy irónico...) y 12 derrotas (llorar a mares, enfurruñarse en un rincón, salir por
  los aires, echarle la culpa al lag...).
- **Tú eliges:** en el menú (**K**), escoge una para ganar y otra para perder mientras tu personaje te la enseña, déjalo
  al azar o elige ninguna.
- **Usa las tuyas:** suelta en esa pantalla un `.json` hecho en Blockbench o Emotecraft. Los demás la ven sin instalar
  nada. Un servidor puede desactivarlo con `/gamerule megaanimCustomAnimations false`, y tú puedes ocultar las
  personalizadas de otros.
- La animación se corta si te mueves, te hacen daño o empiezas otra batalla.
- Mientras dura no se ve lo que llevas en la mano, para que no estorbe. En las personalizadas tampoco se ven los
  accesorios. Todo vuelve al acabar.

### Dinamax y Gigamax

- **Tu entrenador retira al Pokémon, la Poké Ball se vuelve gigante y la mandas volando.** Entonces tu Pokémon aparece y
  crece en medio de una tormenta.
- **Maximuñequera:** cinco formas de mandarla: un lanzamiento, una chilena, un tiro libre, un lanzamiento de martillo y
  un mate. Sale una al azar, sin repetir la última.
- **Omniaro:** también tiene su propia animación.

### Movimientos Z

- **Un baile para cada tipo, y otros especiales para los cristales Z de ciertos Pokémon**, como Pikachu, Snorlax o
  Mimikyu: 27 en total. Valen para las pulseras Z y para el Omniaro.
- **Efectos con el color del tipo:** un aura crece mientras bailas y vuela hacia tu Pokémon en cintas de luz.

### Ajustes y paquetes de datos

- Apartados nuevos en el menú para el Dinamax, los movimientos Z, y las victorias y derrotas.
- `mechanic` admite ahora `dynamax` y `z_move`, y el campo nuevo `crystals` da a cada cristal Z su propia animación.

### Para servidores

- **Nuevo comando `/megaadmin`, para operadores**, en servidores y mundos abiertos en LAN:
  - `estado <jugador>` muestra si tiene el mod y qué tiene encendido, apagado o restringido.
  - `activar` y `desactivar` le cambian los ajustes: animaciones, cámara o efectos, todo o un solo apartado.
  - `restringir` y `permitir` le quitan el mod en ese servidor, entero o en parte, y se lo devuelven.
  - `lista` muestra quién tiene algo restringido.
- Al jugador se le avisa en el chat, y lo restringido le sale bloqueado en su menú.
- Los subcomandos están traducidos a todos los idiomas del mod, y en inglés valen siempre.

### Y además...

- Eso tan tonto puede pasar ahora también con el Dinamax y los movimientos Z.
- Gengar ha comenzado a jugar mejor al CS2, pero en su imaginación.
- A Lopunny se le ha bajado su nivel de sensualidad un 30 %. También se le ha quitado el sombrero morado.
- Sylveon se acordó de que era streamer y volvió a streamear, para volver a olvidarse al día siguiente.

## 2.0.0: The Tera Update (Español)

**Actualiza a la vez el servidor y todos los clientes.** Quien siga en la 1.3.0 no verá las animaciones de
teracristalización.

### Teracristalización

- **Tu entrenador hace ahora una animación cuando un Pokémon se teracristaliza en batalla.** El cristal espera al
  lanzamiento, así que todo llega en su momento.
- **Orbe Teracristal:** coges el orbe de verdad de tu cinturón, lo cargas y lo lanzas hacia tu Pokémon. Hay cinco
  animaciones, entre ellas un puñetazo y un remate de voleibol. Cada vez un dado elige una, sin repetir la última.
- **Omniaro:** la ruleta gira hasta la teracristalización, el aro se abre en un arco de luz y disparas una flecha de
  cristal.
- **Efectos con el color del teratipo:** carga, destello, estela, impacto y fragmentos al romperse el cristal.
- **Cámara cinemática:** sigue el lanzamiento y se aleja para enseñar el cristal entero.

### Ajustes

- **Nuevo menú de ajustes para todos los jugadores: pulsa K** (la tecla se cambia en Controles) o usa Mod Menu.
- Activa o desactiva animaciones, cámara y efectos de luz, y elige la toma de cámara, para todo a la vez o por separado
  para la megaevolución, la teracristalización y el Omniaro. Se conservan los ajustes que ya tenías.
- El menú está traducido por completo a todos los idiomas del mod.
- **Cambio:** los comandos `/megaanim` son ahora solo para operadores.

### Y además...

- Uses el activador que uses, hay 1 posibilidad entre 100 de que pase algo muy tonto.
- Snorlax se ha quedado calvo y ciego por ver a su equipo favorito de fútbol irse a segunda división.
- Ceruledge ha dejado el LoL. Parece que fue la peor decisión de su vida.
- Dewott se dio cuenta de que obsesionarse con la música progresiva no atrae a las hembras.

## 1.3.0 (Español)

**Actualiza el servidor y todos los clientes a la vez.**

- **Las pulseras normales tienen cuatro animaciones:** la clásica, los brazos en cruz, una estocada y una pose mirando por
  encima del hombro. En cada megaevolución se tira un dado que nunca repite la última. El número se guarda en tu jugador,
  aunque salgas del juego o mueras.
- **Omniaro:** giras la ruleta de la muñeca con la otra mano y el aro da un cuarto de vuelta en cada clic hasta elegir la
  megaevolución. Luego apuntas con él al rival, con el brazo estirado.
- **Para paquetes de datos:** cualquier activador puede tener varias animaciones con el campo nuevo `variants`, y una por
  mecánica de combate con `mechanic` (por ahora solo se reproduce la megaevolución).
- Se eliminó la misteriosa música de Pueblo Lavanda. Nadie volverá a oír esas frecuencias.

## 1.2.0 (Español)

**Actualiza el servidor y todos los clientes a la vez.**

- **Cuatro animaciones nuevas:** guante de Korrina (puñetazo, patada y postura de karate, con una combinación mientras espera), pulsera de May (giro y pose de concurso),
  brazalete de Brendan (salto y puñetazo al suelo) y Mega Aro (arco con los brazos y pose de héroe). Cada una tiene su
  movimiento de espera.
- **Tobillera de Zinnia:** los brazos apuntan hacia dentro, en guardia de combate.
- **Esfera de luz:** ahora está sobre la piedra de cada activador y la sigue cuando te mueves; es un poco más pequeña y ya
  no la cortan el brazo ni la cabeza.
- Se eliminó a MissingNo.

## 1.1.0 (Español)

**Actualiza el servidor y todos los clientes a la vez.**

### Novedades

- **Efectos nuevos en pixel art:** hélices de burbujas, estrellas atraídas por la esfera, anillo en el suelo, destello y
  estelas de estrellas.
- **Símbolo de Megaevolución:** al final aparece sobre ti el símbolo de Mega Showdown.
- **Cámaras rehechas:** las cinco tomas están más cerca, no se paran, esquivan las paredes y a tu Pokémon, y se adaptan a
  tu campo de visión.
- **Animación nueva para el amuleto de Diantha:** una mano en el collar y la otra en alto.
- **Un movimiento de espera por accesorio:** las gafas de Maxie, el anillo de Lysandre, el ancla de Archie, el amuleto de
  Diantha y la tiara de Lisia tienen cada uno el suyo.
- **Mejor rebote** en las pulseras y la tobillera.

### Arreglos

- **PvP:** la animación empieza solo cuando todos los jugadores han confirmado su movimiento.
- **PvP:** si varios entrenadores megaevolucionan en el mismo turno, las animaciones salen una detrás de otra, en el
  orden de la batalla.
- La pose ya no se queda congelada si la batalla termina antes de que el Pokémon se transforme.

## 1.0.0 (Español)

Primera versión, para Minecraft 1.21.1 (Fabric), Cobblemon 1.8.4 y Cobblemon: Mega Showdown 1.4.

- **Animación del jugador al megaevolucionar en batalla**, según el activador equipado. Ocho entradas incluidas:
  pulseras y anillos, anillo de Lysandre, ancla de Archie, colgante de Diantha, gafas de Maxie, tiara de Lisia,
  tobillera de Zinnia y una por defecto.
- **Sincronizada con la transformación:** la animación empieza en cuanto confirmas la mega, se queda en su pose clave
  y termina cuando el Pokémon ha cambiado de forma.
- **Efectos de luz:** se forma una esfera de luz con rayos en el activador, atrae chispas y estalla con una onda
  expansiva; dos espirales (rosa por el entrenador, celeste por el Pokémon) suben alrededor del jugador y forman
  encima un emblema propio con forma de megapiedra.
- **Cámara cinemática** en tu propia animación, con cinco tomas: giratoria, arriba, lateral, detrás y general (tú y tu
  Pokémon a la vez).
- **Multijugador:** los jugadores cercanos ven tu animación, también si llegan a mitad.
- **Ajustes de cada jugador:** pantalla `/megaanim ajustes` (o Mod Menu, opcional) y comandos para activar o
  desactivar animaciones, cámara y partículas, y elegir la toma de cámara.
- **Por datos:** añade o cambia animaciones con un paquete de recursos y uno de datos; ver
  [docs/anadir-animaciones.md](docs/anadir-animaciones.md).
- Idiomas: inglés, español (Latinoamérica y España), portugués de Brasil, ruso y chino simplificado. Los nombres de
  los comandos siguen el idioma del juego.

Fuera de batalla, la mega solo se registra en el log; no hay animación.
