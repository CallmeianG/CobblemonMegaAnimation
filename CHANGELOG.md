# Changelog

*Español más abajo.*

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
