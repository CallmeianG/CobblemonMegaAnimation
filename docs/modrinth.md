# Ficha de CurseForge y Modrinth (para copiar al publicar)

Este archivo no es parte del mod: reúne lo que hay que poner al crear el proyecto y la versión 2.2.0. En CurseForge, la
clase tiene que ser **Mods** (no se puede cambiar después).

## Proyecto

| Campo | Valor |
|---|---|
| Nombre | Cobblemon Mega Animations |
| Slug sugerido | `cobblemon-mega-animations` |
| Tipo | Mod |
| Resumen (summary) | Your trainer performs animations for Mega Evolution, Terastallization, Dynamax, Z-Moves, wins and losses, with effects and cinematic cameras. Addon for Cobblemon: Mega Showdown. |
| Icono | `common/src/main/resources/assets/megaanim/icon.png` |
| Licencia | MIT |
| Código fuente | https://github.com/CallmeianG/CobblemonMegaAnimation |
| Incidencias | https://github.com/CallmeianG/CobblemonMegaAnimation/issues |
| Entorno | Cliente: obligatorio. Servidor: obligatorio. |
| Galería | Capturas o GIF de una mega, una tera, un Dinamax, un movimiento Z y una victoria en batalla con cada toma de cámara (las haces tú) |

## Versión 2.2.0

Son dos archivos en el mismo proyecto, uno por cargador.

| Campo | Fabric | NeoForge |
|---|---|---|
| Archivo (no el `-sources.jar`) | `fabric/build/libs/cobblemon-mega-animations-fabric-2.2.0.jar` | `neoforge/build/libs/cobblemon-mega-animations-neoforge-2.2.0.jar` |
| Cargador | Fabric | NeoForge |

| Campo | Valor |
|---|---|
| Número de versión | `2.2.0` |
| Título de la versión | `2.2.0 (Fabric)` y `2.2.0 (NeoForge)` |
| Canal | Release |
| Versiones de Minecraft | 1.21.1 |
| Registro de cambios | La parte en inglés de `CHANGELOG.md` (y la española si quieres) |

Dependencias:

| Proyecto en Modrinth | Tipo |
|---|---|
| Fabric API | Obligatoria, solo en Fabric |
| Cobblemon (1.8.4) | Obligatoria |
| Cobblemon: Mega Showdown (1.4) | Obligatoria |
| Accessories | Obligatoria |
| owo-lib | Obligatoria |
| playerAnimator (2.0.4) | Obligatoria |
| Mod Menu | Opcional, solo en Fabric |

bendy-lib va dentro del jar: no se añade como dependencia.

---

## Descripción (copiar tal cual)

```markdown
# Cobblemon Mega Animations

**Your Pokémon has always had the spotlight. Now it's your trainer's turn.**

This addon for **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)** makes **the player** perform
an animation, with its own effects and camera, when their Pokémon Mega Evolves, Terastallizes, Dynamaxes or uses a Z-Move,
and when they win or lose against another player.

*Versión en español más abajo.*

## What you will see

### Mega Evolution
Every activator has its own animation: Mega Bracelets, Mega Ring, Omni Ring, Korrina's glove, May's bracelet, Brendan's Mega
Cuff, Lysandre's ring, Archie's anchor, Diantha's charm, Maxie's glasses, Lisia's tiara and Zinnia's anklet. Your trainer
holds the pose until the Pokémon has transformed, while the light gathers on the stone and bursts.

### Terastallization
Take the Tera Orb off your belt, charge it and send it flying, or shoot a crystal arrow with the Omni Ring. The effects use
the color of the Tera Type.

### Dynamax and Gigantamax
Call your Pokémon back, watch the Poké Ball grow giant and send it off with a throw, a bicycle kick, a free kick, a hammer
throw or a dunk.

### Z-Moves
A dance for each type, and special ones for the Z-Crystals of certain Pokémon. The energy flies to your Pokémon in ribbons of
light.

### Wins and losses
When a battle between players ends, both perform an animation. There are **12 victories and 12 defeats**: pierce the heavens
with a drill of light, walk away from an explosion, cry a river, or blame the lag. Pick your favorites or leave it random.

## Use your own animations
- **For wins and losses:** drop a `.json` made in Blockbench or Emotecraft on the menu. Other players see it without installing
  anything.
- **For activators:** use a resource pack and a data pack, no code needed.

Step by step: [guide](https://github.com/CallmeianG/CobblemonMegaAnimation/blob/main/docs/adding-animations.md).

## Your game, your choice
Press **K** (or use the mod list) to open the settings:
- Turn animations, camera and effects on or off, all at once or for each section.
- Pick the camera shot: orbit, top, side, behind or overview.
- Choose your victory and defeat animations while your character shows them to you.

Turning things off only affects what you see. Available in English, Spanish, Brazilian Portuguese, Russian and Simplified Chinese.

## Installation
For **Minecraft 1.21.1**, on **Fabric** or **NeoForge** (21.1.214 or later). Install it **on the server and on every client**,
all with the same loader, together with:

- Cobblemon 1.8.4
- Cobblemon: Mega Showdown 1.4
- Accessories
- owo-lib (on NeoForge, for now it is a beta)
- playerAnimator 2.0.4
- **Only on Fabric:** Fabric API and, if you want, Mod Menu
- **Only on NeoForge:** Architectury and Kotlin for Forge, which the mods above ask for

Download the file for your loader: `fabric` or `neoforge` is in its name. When you update, update the server and all clients
together.

## Questions
- **Does it change battles?** No. It only adds animations, effects and camera shots.
- **Do other players see my animations?** Yes, nearby players who have the mod do, even if they arrive halfway through.
- **Does it work outside battle?** No. Animations play in battle and when a battle between players ends.
- **Can a server disable custom animations?** Yes, with `/gamerule megaanimCustomAnimations false`.
- **Can operators help or restrict players?** Yes: `/megaadmin` shows what each player has on, changes it or restricts it.
- **I found a bug.** Please report it [on GitHub](https://github.com/CallmeianG/CobblemonMegaAnimation/issues).

*And whatever you use, there is a 1 in 100 chance of something very silly.*

**About development:** this mod was made with the help of AI, as a way to learn Minecraft modding. The code is open source under
the MIT license: feel free to use it, modify it or build your own version.

— The mod authors 🤖 & 🐤

---

# Español

**Tu Pokémon siempre ha sido el protagonista. Ahora le toca a tu entrenador.**

Este addon para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)** hace que **el jugador** haga
una animación, con sus efectos y su cámara, cuando su Pokémon megaevoluciona, se teracristaliza, se dinamaxiza o usa un
movimiento Z, y cuando gana o pierde contra otro jugador.

## Qué vas a ver

### Megaevolución
Cada activador tiene su animación: Mega Pulseras, Mega Aro, Omniaro, guante de Korrina, pulsera de May, brazalete de Brendan,
anillo de Lysandre, ancla de Archie, colgante de Diantha, gafas de Maxie, tiara de Lisia y tobillera de Zinnia. Tu entrenador
mantiene la pose hasta que el Pokémon se transforma, mientras la luz se junta en la piedra y estalla.

### Teracristalización
Coge el Orbe Teracristal de tu cinturón, cárgalo y lánzalo, o dispara una flecha de cristal con el Omniaro. Los efectos llevan
el color del teratipo.

### Dinamax y Gigamax
Retira a tu Pokémon, mira cómo la Poké Ball se vuelve gigante y mándala con un lanzamiento, una chilena, un tiro libre, un
lanzamiento de martillo o un mate.

### Movimientos Z
Un baile para cada tipo, y otros especiales para los cristales Z de ciertos Pokémon. La energía vuela hacia tu Pokémon en
cintas de luz.

### Victorias y derrotas
Al acabar una batalla entre jugadores, los dos hacen una animación. Hay **12 victorias y 12 derrotas**: atraviesa el cielo con
un taladro de luz, vete sin mirar una explosión, llora a mares o échale la culpa al lag. Elige tus favoritas o déjalo al azar.

## Usa tus propias animaciones
- **Para victorias y derrotas:** suelta en el menú un `.json` hecho en Blockbench o Emotecraft. Los demás la ven sin instalar
  nada.
- **Para los activadores:** con un paquete de recursos y uno de datos, sin tocar código.

Paso a paso: [guía](https://github.com/CallmeianG/CobblemonMegaAnimation/blob/main/docs/anadir-animaciones.md).

## Tú decides
Pulsa **K** (o usa la lista de mods) para abrir los ajustes:
- Activa o desactiva animaciones, cámara y efectos, todo a la vez o por apartados.
- Elige la toma de cámara: giratoria, arriba, lateral, detrás o general.
- Escoge tu victoria y tu derrota mientras tu personaje te las enseña.

Lo que desactives solo cambia lo que ves tú. Disponible en español, inglés, portugués de Brasil, ruso y chino simplificado.

## Instalación
Para **Minecraft 1.21.1**, en **Fabric** o **NeoForge** (21.1.214 o posterior). Instálalo **en el servidor y en cada cliente**,
todos con el mismo cargador, junto con:

- Cobblemon 1.8.4
- Cobblemon: Mega Showdown 1.4
- Accessories
- owo-lib (en NeoForge, por ahora es una beta)
- playerAnimator 2.0.4
- **Solo en Fabric:** Fabric API y, si quieres, Mod Menu
- **Solo en NeoForge:** Architectury y Kotlin for Forge, que los piden los mods de arriba

Descarga el archivo de tu cargador: lleva `fabric` o `neoforge` en el nombre. Al actualizar, hazlo a la vez en el servidor y en todos los clientes.

## Preguntas
- **¿Cambia las batallas?** No. Solo añade animaciones, efectos y tomas de cámara.
- **¿Los demás ven mis animaciones?** Sí, los jugadores cercanos que tengan el mod, aunque lleguen a mitad.
- **¿Funciona fuera de batalla?** No. Las animaciones salen en batalla y al acabar una batalla entre jugadores.
- **¿Un servidor puede prohibir las animaciones personalizadas?** Sí, con `/gamerule megaanimCustomAnimations false`.
- **¿Los operadores pueden ayudar o restringir a los jugadores?** Sí: `/megaadmin` muestra qué tiene encendido cada uno, lo
  cambia o lo restringe.
- **He encontrado un fallo.** Cuéntalo [en GitHub](https://github.com/CallmeianG/CobblemonMegaAnimation/issues).

*Y uses lo que uses, hay 1 posibilidad entre 100 de que pase algo muy tonto.*

**Sobre el desarrollo:** este mod se hizo con ayuda de IA, como una forma de aprender a hacer mods de Minecraft. El código es
abierto, con licencia MIT: puedes usarlo, modificarlo o crear tu propia versión.

— Los autores del mod 🤖 y 🐤

---

Unofficial addon, not affiliated with Cobblemon, Mega Showdown, Nintendo, Game Freak or The Pokémon Company.
Addon no oficial, sin relación con Cobblemon, Mega Showdown, Nintendo, Game Freak ni The Pokémon Company.
```
