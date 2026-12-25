# Ficha de CurseForge y Modrinth (para copiar al publicar)

Este archivo no es parte del mod: reúne lo que hay que poner al crear el proyecto y la versión 2.0.0. En CurseForge, la
clase tiene que ser **Mods** (no se puede cambiar después).

## Proyecto

| Campo | Valor |
|---|---|
| Nombre | Cobblemon Mega Animations |
| Slug sugerido | `cobblemon-mega-animations` |
| Tipo | Mod |
| Resumen (summary) | Player animations for Mega Evolution and Terastallization in Cobblemon: Mega Showdown, with a different animation for each activator. |
| Icono | `src/main/resources/assets/megaanim/icon.png` |
| Licencia | MIT |
| Código fuente | https://github.com/CallmeianG/CobblemonMegaAnimation |
| Incidencias | https://github.com/CallmeianG/CobblemonMegaAnimation/issues |
| Entorno | Cliente: obligatorio. Servidor: obligatorio. |
| Galería | Capturas o GIF de una mega y una tera en batalla con cada toma de cámara (las haces tú) |

## Versión 2.0.0

| Campo | Valor |
|---|---|
| Archivo | `build/libs/cobblemon-mega-animations-2.0.0.jar` (no el `-sources.jar`) |
| Número de versión | `2.0.0` |
| Título de la versión | `2.0.0: The Tera Update` |
| Canal | Release |
| Cargadores | Fabric |
| Versiones de Minecraft | 1.21.1 |
| Registro de cambios | La parte en inglés de `CHANGELOG.md` (y la española si quieres) |

Dependencias:

| Proyecto en Modrinth | Tipo |
|---|---|
| Fabric API | Obligatoria |
| Cobblemon (1.8.4) | Obligatoria |
| Cobblemon: Mega Showdown (1.4) | Obligatoria |
| Accessories | Obligatoria |
| owo-lib | Obligatoria |
| playerAnimator (2.0.4) | Obligatoria |
| Mod Menu | Opcional |

bendy-lib va dentro del jar: no se añade como dependencia.

---

## Descripción (copiar tal cual)

```markdown
**Cobblemon Mega Animations** makes **the player** perform an animation when one of their Pokémon Mega Evolves or
Terastallizes in battle, with **Cobblemon: Mega Showdown**. Each activator has its own animation.

*Versión en español más abajo.*

### Features
- **Mega Evolution, an animation per activator:** Mega Bracelets (four animations, picked at random without
  repeating the last one), the Omni Ring, the Mega Ring, Korrina's glove, May's bracelet,
  Brendan's Mega Cuff, Lysandre's ring, Archie's anchor, Diantha's charm, Maxie's
  glasses, Lisia's tiara, Zinnia's anklet, and a default one.
- **Terastallization:** take the Tera Orb off your belt, charge it and send it flying at your Pokémon (five animations,
  picked at random without repeating the last one), or shoot a crystal arrow with the Omni Ring.
- **In sync with the transformation:** your trainer holds the pose until your Pokémon has Mega Evolved, and the Tera
  crystal appears when the throw lands.
- **Light effects:** when you Mega Evolve, pixel-art bubbles and stars gather into an orb of light on your activator, then it bursts
  into star trails and the Mega symbol appears above your head. Tera effects use the color of the Tera Type.
- **Cinematic camera** with five shots: orbit, top, side, behind and overview (you and your Pokémon together).
- **Multiplayer:** nearby players see your animation, even if they arrive halfway through.
- **Your choice:** press **K** (or use Mod Menu) to turn animations, camera and light effects on or off, all at once or
  separately for Mega Evolution, Terastallization and the Omni Ring.
- **Add your own animations** with a resource pack and a data pack, no code needed:
  [guide](https://github.com/CallmeianG/CobblemonMegaAnimation/blob/main/docs/adding-animations.md).
- English, Spanish, Brazilian Portuguese, Russian and Simplified Chinese.

### Installation
Install it **on the server and on every client**, together with Fabric API, Cobblemon, Cobblemon: Mega Showdown,
Accessories, owo-lib and playerAnimator.

Animations only play in battle.

This is an unofficial addon. It is not affiliated with Cobblemon, Mega Showdown, Nintendo, Game Freak or The Pokémon
Company.

---

### Español
**Cobblemon Mega Animations** hace que **el jugador** haga una animación cuando uno de sus Pokémon megaevoluciona o
se teracristaliza en batalla, con **Cobblemon: Mega Showdown**. Cada activador tiene la suya.

- **Megaevolución, una animación por activador:** pulseras (cuatro animaciones al azar, sin repetir la última), Omniaro, Mega Aro, guante de Korrina, pulsera de May, brazalete de Brendan,
  anillo de Lysandre, ancla de Archie, colgante de Diantha,
  gafas de Maxie, tiara de Lisia, tobillera de Zinnia y una por defecto.
- **Teracristalización:** coge el Orbe Teracristal de tu cinturón, cárgalo y lánzalo hacia tu Pokémon (cinco animaciones
  al azar, sin repetir la última), o dispara una flecha de cristal con el Omniaro.
- **Sincronizada con la transformación:** tu entrenador mantiene la pose hasta que el Pokémon ha megaevolucionado, y el
  cristal de la tera aparece cuando llega el lanzamiento.
- **Efectos de luz:** en la mega, burbujas y estrellas en pixel art se juntan en una esfera sobre el activador, que estalla en estelas de
  estrellas, y el símbolo de la mega aparece encima de tu cabeza. Los de la tera llevan el color del teratipo.
- **Cámara cinemática** con cinco tomas: giratoria, arriba, lateral, detrás y general.
- **Multijugador:** los jugadores cercanos ven tu animación.
- **Tú decides:** pulsa **K** (o usa Mod Menu) para activar o desactivar animaciones, cámara y efectos de luz, todo a la
  vez o por separado para la megaevolución, la teracristalización y el Omniaro.
- **Añade tus animaciones** con un paquete de recursos y uno de datos:
  [guía](https://github.com/CallmeianG/CobblemonMegaAnimation/blob/main/docs/anadir-animaciones.md).

Las animaciones solo salen en batalla.

Instálalo **en el servidor y en cada cliente**, con Fabric API, Cobblemon, Cobblemon: Mega Showdown, Accessories,
owo-lib y playerAnimator.

Addon no oficial, sin relación con Cobblemon, Mega Showdown, Nintendo, Game Freak ni The Pokémon Company.
```
