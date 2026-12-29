# Créditos

Registro de toda librería o asset externo que usa el proyecto, con su autor, fuente y licencia.
Ninguno de ellos se empaqueta dentro de nuestro jar salvo que se indique lo contrario.

## Librerías

### playerAnimator
- **Autor:** KosmX
- **Fuente:** https://github.com/KosmX/minecraftPlayerAnimator
  (Modrinth: https://modrinth.com/mod/playeranimator)
- **Licencia:** MIT (Copyright (c) 2022 KosmX)
- **Versión usada:** `dev.kosmx.player-anim:player-animation-lib-fabric:2.0.4+1.21.1`
  desde https://maven.kosmx.dev/
- **Uso:** reproducir animaciones del jugador en el cliente. Solo se accede a ella a través
  de la clase `AnimationPlayer` del proyecto.
- **Distribución:** NO se incluye en nuestro jar. Es una dependencia obligatoria declarada en
  `fabric.mod.json`; el jugador debe instalarla aparte.

### bendy-lib (Bendy api)
- **Autor:** KosmX
- **Fuente:** https://github.com/KosmX/bendy-lib
- **Licencia:** CC-BY-4.0 (Creative Commons Attribution 4.0 International,
  https://creativecommons.org/licenses/by/4.0/). Sin modificaciones.
- **Versión usada:** `io.github.kosmx.bendy-lib:bendy-lib-fabric:5.1` desde https://maven.kosmx.dev/
- **Uso:** playerAnimator la usa para doblar codos y rodillas (huesos `*_bend` de las animaciones).
- **Distribución:** **SÍ se incluye** dentro de nuestro jar (jar-in-jar de Fabric), sin cambios, para que todos
  los jugadores vean los codos sin instalar nada. Es solo de cliente.

### AAA Particles
- **Autor:** ChloePrime
- **Fuente:** https://github.com/ChloePrime/AAAParticles (Modrinth: https://modrinth.com/mod/aaa-particles)
- **Licencia:** MIT (Copyright (c) 2024-present ChloePrime)
- **Versión usada:** `maven.modrinth:aaa-particles:fabric-1.21.1-2.2.3` desde el Maven de Modrinth
- **Uso:** reproducir los efectos Effekseer (`.efkefc`) del mod en el cliente. Solo se accede a ella a través de
  `AaaEffectsImpl`.
- **Distribución:** NO se incluye en nuestro jar. Es **opcional** ("recommends" en `fabric.mod.json`): sin ella el
  mod funciona igual, con sus efectos propios.

## Dependencias de las que dependemos (no incluidas en el jar)

Se listan para que quede claro qué se necesita y bajo qué licencia está cada una. No copiamos
código de ninguna; solo usamos sus APIs públicas.

| Proyecto | Autor | Fuente | Licencia |
|---|---|---|---|
| Fabric API | FabricMC | https://github.com/FabricMC/fabric-api | Apache-2.0 |
| Cobblemon | Cobblemon Team (cable-mc) | https://gitlab.com/cable-mc/cobblemon | MPL-2.0 |
| Cobblemon: Mega Showdown | Yajat Kaul | https://github.com/yajatkaul/Mega_Showdown | Mega Showdown License v2.1 (propia) |
| Accessories | Wisp Forest | https://github.com/wisp-forest/accessories | MIT |
| owo-lib | glisco / Wisp Forest | https://github.com/glisco03/owo-lib | MIT |
| Architectury API (solo entorno de desarrollo; la exige Mega Showdown) | Architectury | https://github.com/architectury/architectury | LGPL-3.0 |
| Mod Menu (opcional para el jugador; en desarrollo, solo en el juego de pruebas) | TerraformersMC | https://github.com/TerraformersMC/ModMenu | MIT |
| ICU4J 73.2 (solo en el servidor de pruebas, `runServer`; no se publica) | Unicode, Inc. | https://github.com/unicode-org/icu | Unicode, Inc. License Agreement (Data Files and Software), libre; texto en el `LICENSE` del jar |
| Fabric Language Kotlin (la exige Cobblemon) | FabricMC | https://github.com/FabricMC/fabric-language-kotlin | Apache-2.0 |

## Assets

Cada asset (animación, sonido, partícula) se registra aquí con autor, fuente y licencia
(solo propios, CC0 o CC-BY).

| Asset | Autor | Fuente | Licencia |
|---|---|---|---|
| `assets/megaanim/player_animations/test_axes.animation.json` | CallmeianG | Obra propia, para este proyecto (prueba de ejes; solo en desarrollo, no va en el jar) | CC0 1.0 |
| `assets/megaanim/player_animations/mega_bracelet.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/lysandre_ring.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/archie_anchor.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/diantha_mega_charm.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/zinnia_mega_anklet.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/maxie_glasses.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/lisia_mega_tiara.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/korrina_glove.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/may_bracelet.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/brendan_mega_cuff.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/mega_ring.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/omni_ring_mega.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/bracelet_cross.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/bracelet_lunge.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/bracelet_turn.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/textures/particle/mega_spark_0..3.png` (y `particles/mega_spark.json`) | CallmeianG | Obra propia: pixel art de 8×8 generado por script para este proyecto | CC0 1.0 |
| `assets/megaanim/textures/particle/mega_dot.png` (y `particles/mega_dot.json`) | CallmeianG | Obra propia: estrellita de 8×8 generada por script para este proyecto | CC0 1.0 |
| `assets/megaanim/textures/particle/mega_star_0..2.png`, `mega_bubble.png` y `mega_flash.png` (y sus `particles/*.json`) | CallmeianG | Obra propia: pixel art de 16×16 generado por script para este proyecto, sin copiar texturas de Mega Showdown | CC0 1.0 |
| `assets/megaanim/player_animations/six_seven.animation.json` y `six_seven_tera.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto (el gesto del meme del 67) | CC0 1.0 |
| `assets/megaanim/textures/particle/digit_six.png` y `digit_seven.png` (y sus `particles/*.json`) | CallmeianG | Obra propia: números en pixel art de 16×16 generados por script para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/omni_ring_tera.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/tera_orb.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/tera_orb_hands.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/tera_orb_palm.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/tera_orb_punch.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/tera_orb_spike.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/textures/particle/tera_shard.png` (y `particles/tera_shard.json`) | CallmeianG | Obra propia: pixel art de 16×16 generado por script para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/victory_*.animation.json` (12) | CallmeianG | Obra propia, diseñada para este proyecto; algunas son guiños a poses conocidas del anime, sin copiar ninguna animación, dibujo ni nombre | CC0 1.0 |
| `assets/megaanim/player_animations/defeat_*.animation.json` (12) | CallmeianG | Obra propia, diseñada para este proyecto; con los mismos guiños | CC0 1.0 |
| `assets/megaanim/textures/particle/confetti.png` y `tear.png` (y sus `particles/*.json`) | CallmeianG | Obra propia: pixel art de 8×8 generado por script para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/dynamax_band*.animation.json` (5) y `omni_ring_dynamax.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/z_*.animation.json` y `omni_ring_z_*.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto | CC0 1.0 |
| `assets/megaanim/player_animations/six_seven_dynamax.animation.json` y `six_seven_z_move.animation.json` | CallmeianG | Obra propia, diseñada para este proyecto (el gesto del meme del 67) | CC0 1.0 |
| Dibujo del emblema (`EmblemEffect.buildShape`, se forma con partículas) | CallmeianG | Obra propia: piedra con dos colores en S, inspirada en la idea de las megapiedras sin copiar ninguna textura; no es el símbolo oficial de la Mega Evolución | CC0 1.0 |
| Símbolo de Mega Evolución del final (efecto `cobblemon:mega_evolution_icon`) | Mega Showdown (Yajat Kaul) | **No se incluye ni se copia:** viene en el jar de Mega Showdown y este mod solo lo lanza por su id (`MsdMegaSymbol`). Decisión del autor (2026-12-18) | La de Mega Showdown |
| `assets/megaanim/icon.png` (icono de Mod Menu) | CallmeianG | Obra propia. **Excepción a la regla de assets:** incluye una Poké Ball, marca de Nintendo / The Pokémon Company; se deja y se publica así por decisión del autor (2026-12-10) | Por decidir (la Poké Ball no es del autor) |
