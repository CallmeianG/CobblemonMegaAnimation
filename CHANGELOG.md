# Changelog

*Español más abajo.*

## Unreleased (English)

- **PvP fix:** the animation now starts only when every player in the battle has confirmed their move, not as soon as
  you press Mega Evolution. Against wild Pokémon and NPCs nothing changes (they choose instantly).
- **Turn queue:** if several trainers Mega Evolve in the same turn, each animation waits for its own Pokémon, in battle
  order, instead of all playing at once.
- **A waiting motion per accessory:** Maxie's glasses, Lysandre's ring, Archie's anchor, Diantha's charm and Lisia's
  tiara no longer share the same little bounce while they wait; each one has its own.
- **Better bounce for bracelets and the anklet:** the knees now bend with it, the weight shifts from foot to foot and the
  arms follow through.
- **New animation for Diantha's charm:** one hand on the necklace, the other raised high.
- **Reworked camera shots:** all five now sit closer, keep moving while waiting and pull back at the end so the Mega
  symbol is never cut off. They avoid the Pokémon and walls, and adapt to your field of view.
- **New pixel-art effects:** rising bubble helixes, stars drawn into the orb, a ground ring, a flash and star trails on
  release.
- **No more frozen pose:** if the battle ends before the Pokémon transforms (forfeit, disconnect...), the animation is
  released right away.
- **Mega Evolution symbol:** the finale now shows Mega Showdown's own Mega Evolution symbol (called by its id, not
  bundled). The original emblem stays as a fallback.
- **AAA Particles (optional):** if installed, Effekseer effects play when the orb forms and when it bursts. See
  `docs/efectos-effekseer.md`.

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

## Sin publicar (Español)

- **Arreglo en PvP:** la animación empieza solo cuando todos los jugadores de la batalla han confirmado su
  movimiento, no en cuanto pulsas Megaevolución. Contra Pokémon salvajes y NPC no cambia nada (eligen en el acto).
- **Cola por turnos:** si varios entrenadores megaevolucionan en el mismo turno, cada animación espera a su Pokémon, en
  el orden de la batalla, en vez de salir todas a la vez.
- **Un movimiento de espera por accesorio:** las gafas de Maxie, el anillo de Lysandre, el ancla de Archie, el amuleto
  de Diantha y la tiara de Lisia ya no comparten los mismos saltitos al esperar; cada uno tiene el suyo.
- **Mejor rebote en pulseras y tobillera:** ahora las rodillas se flexionan, el peso pasa de un pie a otro y los brazos
  acompañan.
- **Animación nueva para el amuleto de Diantha:** una mano en el collar y la otra en alto.
- **Cámaras rehechas:** las cinco tomas están más cerca, no se paran durante la espera y al final se alejan para que el
  símbolo de la mega no salga cortado. Esquivan al Pokémon y las paredes, y se adaptan a tu campo de visión.
- **Efectos nuevos en pixel art:** hélices de burbujas, estrellas atraídas por la esfera, anillo en el suelo, y destello
  y estelas de estrellas al estallar.
- **Sin pose congelada:** si la batalla termina antes de que el Pokémon se transforme (rendición, desconexión...), la
  animación se suelta enseguida.
- **Símbolo de Megaevolución:** el final muestra el símbolo de Mega Showdown (se llama por su id, no se incluye).
  El emblema propio queda de respaldo.
- **AAA Particles (opcional):** si está instalado, se lanzan efectos Effekseer cuando se forma la esfera y cuando
  estalla. Ver `docs/efectos-effekseer.md`.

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
