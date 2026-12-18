# Efectos Effekseer (AAA Particles)

> **El mod aún no trae ningún efecto de estos.** El enganche está listo, pero faltan los archivos `.efkefc`: instalar AAA
> Particles no cambia nada por ahora.

Con [AAA Particles](https://modrinth.com/mod/aaa-particles) instalado, la mega puede lanzar además unos efectos hechos con
[Effekseer](https://effekseer.github.io/). Es **opcional**: sin AAA Particles, o sin los archivos, se ven solo los
efectos propios del mod (esfera, rayos, chispas, espirales).

## Qué efectos busca el mod

| Momento | Id | Archivo |
|---|---|---|
| La esfera se forma en el activador y espera al Pokémon | `megaanim:mega/charge` | `assets/megaanim/effeks/mega/charge.efkefc` |
| La esfera estalla (el Pokémon ya cambió de forma) | `megaanim:mega/burst` | `assets/megaanim/effeks/mega/burst.efkefc` |

- Se lanzan **en la posición del activador**, una sola vez, a escala 1.
- Si el archivo no existe, no pasa nada.
- Un paquete de recursos puede añadirlos o reemplazarlos con la misma ruta.
- Las texturas que use el efecto van junto al `.efkefc` con la ruta relativa que guarde Effekseer (por ejemplo
  `assets/megaanim/effeks/mega/Texture/chispa.png`).

## Cómo crearlos

1. Descarga el editor de Effekseer (gratis, licencia MIT) desde https://effekseer.github.io/.
2. Crea el efecto y guárdalo como `.efkefc`.
3. Copia el `.efkefc` y sus texturas a la ruta de la tabla, ejecuta `processResources` (o `runClient`) y prueba con
   `/megaanim test`.

**Escala:** 1 unidad de Effekseer = 1 bloque. El jugador mide 1,8; la esfera del activador está a unos 1,2 de los
pies. Para el estallido, algo entre 1,5 y 3 bloques de radio queda bien.

**Duración:** `charge` debería durar lo que dura la espera hasta la transformación (Mega Showdown tarda unos 6 s en
cambiar la forma). Lo más seguro es que dure unos 6 s o que se repita en bucle y se apague solo.

## Mantener el estilo pixelado de Cobblemon

Effekseer suele dar un aspecto suave y realista. Para que encaje con Minecraft:

- **Texturas pequeñas de pixel art:** 16×16 o 32×32, con bordes duros y sin degradados suaves.
- **Filtro "Nearest"** (vecino más cercano) en la configuración de render de cada nodo. Con "Linear" los píxeles se
  emborronan.
- **Animación por fotogramas** (UV animado / flipbook) a pocos fotogramas por segundo, entre 8 y 15, como las
  partículas de Minecraft. No interpoles entre fotogramas.
- **Paleta corta:** los colores del mod son rosa `#FF73E6`, celeste `#73E6FF` y dorado `#FFD966` (los de `MegaColors`). Usa mezcla
  aditiva para los brillos.
- **Evita la distorsión y las partículas suaves** ("soft particles"): rompen el aspecto de bloques.
- **Formas grandes y simples:** anillos, destellos en cruz, rayos rectos y discos. Funcionan mejor que el humo o el
  fuego realista.

## Licencias

Los `.efkefc` y sus texturas son assets: tienen que ser obra propia, o CC0 / CC-BY, y registrarse en `CREDITS.md`.
No copies efectos de otros mods ni de muestras sin licencia clara.
