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
| Fabric Language Kotlin (la exige Cobblemon) | FabricMC | https://github.com/FabricMC/fabric-language-kotlin | Apache-2.0 |

## Assets

Cada asset (animación, sonido, partícula) se registra aquí con autor, fuente y licencia
(solo propios, CC0 o CC-BY).

| Asset | Autor | Fuente | Licencia |
|---|---|---|---|
| `assets/megaanim/player_animations/test_raise.json` | CallmeianG | Obra propia, escrita a mano para este proyecto | CC0 1.0 |
