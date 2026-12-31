# Cobblemon Mega Animations

*English: [guide to add animations](docs/adding-animations.md) · [changelog](CHANGELOG.md)*

Addon de código abierto para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)**
que hace que **el jugador** reproduzca una animación cuando uno de sus Pokémon hace **Mega Evolución**, se
**teracristaliza**, se **dinamaxiza** o usa un **movimiento Z**, y cuando gana o pierde contra otro jugador.

La animación depende del **activador** que el jugador lleve equipado (pulsera mega, anillo,
guante, Orbe Teracristal, etc.), de forma que cada activador puede tener su propio gesto.

> Versión **2.1.0**. La animación se reproduce **en batalla** y depende del activador equipado.
>
> - **Mega:** pulseras (cuatro al azar, sin repetir la última), Omniaro, Mega Aro, guante de Korrina, pulsera de May, brazalete de Brendan, anillo de Lysandre,
> ancla de Archie, colgante de Diantha, gafas de Maxie, tiara de Lisia, tobillera de Zinnia y una por defecto.
> - **Tera:** Orbe Teracristal (cinco al azar, sin repetir la última) y Omniaro.
> - **Dinamax:** Maximuñequera (cinco al azar, sin repetir la última) y Omniaro.
> - **Movimientos Z:** un baile por tipo y otros para cristales de ciertos Pokémon, con pulsera Z u Omniaro.
> - **Victorias y derrotas:** 12 de cada, a elegir, y las que añada cada jugador.
>
> Fuera de batalla no hay animación. Quien la hace ve además una cámara cinemática, y quien entra en el alcance a mitad de la animación la ve desde donde va. Cada
> jugador puede desactivarlo en el menú de ajustes (tecla **K**). Cambios: [CHANGELOG.md](CHANGELOG.md).

## Alcance

- **Mega Evolución**
- **Teracristalización**
- **Dinamax y Gigamax**
- **Movimientos Z**
- **Victorias y derrotas entre jugadores**

## Cómo funciona

1. **Detector:** el servidor se entera de que un jugador ha activado una Mega Evolución o una teracristalización.
2. **Selector:** elige la animación según el activador equipado (vía Accessories).
3. **Red:** el servidor avisa a los clientes cercanos.
4. **Reproductor:** cada cliente reproduce la animación sobre el jugador.

Las animaciones se asignan a cada activador mediante archivos JSON en
`data/megaanim/activator_animations/`, para que packs de datos puedan añadir o cambiar asignaciones.
Guía paso a paso: [docs/anadir-animaciones.md](docs/anadir-animaciones.md) (en inglés:
[docs/adding-animations.md](docs/adding-animations.md)).

## Ajustes (todos los jugadores)

Cada jugador decide qué ve. El menú se abre con la tecla **K** (se cambia en Controles) o con el botón del mod en
[Mod Menu](https://modrinth.com/mod/modmenu), que es opcional. Se guarda en `config/megaanim-client.json5`.

Arriba están los ajustes generales, que valen para todo:

| Opción | Por defecto | Qué hace |
|---|---|---|
| Todas las animaciones | sí | Ver las animaciones, las tuyas y las de los demás. |
| Cámara cinemática | sí | La cámara se mueve durante tu animación. |
| Toma de cámara | Giratoria | Qué toma sigue esa cámara. |
| Efectos de luz | sí | Esfera, rayos, chispas, destellos y demás partículas. |

Debajo hay un apartado para **Megaevolución**, otro para **Teracristalización**, otro para **Dinamax**, otro para **Movimientos Z** y otro
para el **Omniaro** (sea para la mecánica que sea), con las mismas cuatro opciones. Algo se ve si está activado arriba y en su apartado. La toma de
cada apartado es «Por defecto» (la de arriba) o una propia.

### Victorias y derrotas

Al resolverse una batalla **entre jugadores** (también si alguien se rinde), quien gana y quien pierde hacen una
animación, con sus efectos y su cámara. Hay 12 de cada: la del taladro que atraviesa el cielo, confeti, reverencia,
sarcasmo, llorar a mares, desmayarse, echarle la culpa al lag… En su apartado del menú:

- **Animación de victoria** y **de derrota:** al azar (sin repetir la última), ninguna, una concreta o una tuya. La
  pantalla para elegir enseña a tu personaje haciéndola.
- **Personalizadas de otros:** si ves las animaciones que se han hecho los demás.
- Animaciones, cámara, toma y efectos, como en los otros apartados. La toma «Propia» sigue cada animación.

Mientras dura no se ve lo que llevas en la mano y, en las personalizadas, tampoco los accesorios. Se corta si te mueves,
te hacen daño o empieza otra batalla. Contra Pokémon salvajes y entrenadores no sale.

**Las tuyas:** suelta el `.json` (Blockbench o Emotecraft) en esa pantalla, o déjalo en `config/megaanim/animations`.
Los demás la ven sin instalar nada. Cómo hacerla: [guía](docs/anadir-animaciones.md#victorias-y-derrotas). En un
servidor se pueden prohibir con `/gamerule megaanimCustomAnimations false`.

Tomas de cámara:

- **Giratoria:** gira despacio delante de ti (la de siempre).
- **Arriba:** desde lo alto, en diagonal.
- **Lateral:** de cerca, delante y a un lado.
- **Detrás:** sobre tu hombro, mirando hacia tu Pokémon.
- **General:** de lado, con tu personaje y tu Pokémon a la vez.

Los cambios se aplican al momento, sin reiniciar. Idiomas: español (latino y de España), inglés, portugués de Brasil,
ruso y chino simplificado.

## Comandos (solo operadores)

Todo va bajo `/megaanim`, que solo aparece a los operadores (nivel de permisos 2). En un mundo de un jugador hacen
falta los trucos activados. Salvo `test`, cambian los ajustes generales de quien los usa, no los de los demás.

- `/megaanim test [animación]`: lanza la animación del activador equipado, o la indicada.
- `/megaanim activar|desactivar`: las animaciones.
- `/megaanim camara activar|desactivar`: la cámara cinemática.
- `/megaanim camara giratoria|arriba|lateral|detras|general`: elige la toma y activa la cámara.
- `/megaanim estado`: muestra los ajustes generales.
- `/megaanim ajustes`: abre el menú.
- `/megaanim info`: lista los comandos y para qué sirven.

Los subcomandos están en el idioma del juego y, además, siempre en inglés (`enable`, `disable`, `status`, `camera`,
`config`, `info`, `test`; tomas: `orbit`, `top`, `side`, `behind`, `overview`). Si cambias el idioma del juego, los
nombres cambian al momento, sin salir del mundo.

### Administrar un servidor

`/megaadmin` es para ayudar a otros jugadores. También es solo de operadores y existe en servidores y en mundos abiertos en
LAN; vale desde la consola. Los nombres están en el idioma del juego y, además, siempre en inglés; en la consola valen todos.
Si cambias el idioma del juego, los nuevos salen al volver a entrar.

- `/megaadmin estado <jugador>`: si tiene el mod, si tiene acceso y qué tiene encendido, apagado o restringido. Al pulsar en
  una opción se escribe el comando que la cambia.
- `/megaadmin activar|desactivar <jugador> [opción] [apartado]`: cambia sus ajustes, como si lo hiciera en su menú. Tiene que
  estar conectado, y puede volver a cambiarlos.
- `/megaadmin restringir|permitir <jugador> [opción] [apartado]`: le quita o le devuelve el uso en ese servidor. Le sale
  bloqueado en su menú. Dura aunque salga o se reinicie el servidor, y vale para quien no está conectado.
- `/megaadmin lista`: quién tiene algo restringido.

| | Español | Inglés |
|---|---|---|
| Opción | `todo`, `animaciones`, `camara`, `efectos` | `all`, `animations`, `camera`, `effects` |
| Apartado | `mega`, `tera`, `dinamax`, `movimientos_z`, `omniaro`, `fin_de_batalla` | `mega`, `tera`, `dynamax`, `z_move`, `omni_ring`, `battle_end` |
| Comando | `estado`, `activar`, `desactivar`, `restringir`, `permitir`, `lista` | `status`, `enable`, `disable`, `restrict`, `allow`, `list` |

Sin opción es todo, y sin apartado, todos. Por ejemplo, `/megaadmin desactivar Ana camara mega` o `/megaadmin restringir Ana`.
Quien tiene restringidas las animaciones ni las hace ni ve las de los demás; sus Pokémon se transforman igual.

## Requisitos (jugador)

El mod va **en el servidor y en cada cliente**: el servidor detecta la mega y los clientes reproducen la animación.

- Minecraft 1.21.1 con Fabric Loader y Fabric API, o con NeoForge 21.1.214 o posterior
- Cobblemon 1.8.4
- Cobblemon: Mega Showdown 1.4 (y sus propias dependencias)
- Accessories y owo-lib
- [playerAnimator](https://modrinth.com/mod/playeranimator) 2.0.4 (no viene incluido; hay que instalarlo)

## Compilar

Requiere Java 21. Si no lo tienes, Gradle descarga uno automáticamente.

```sh
./gradlew build
```

Salen dos jars: el de Fabric en `fabric/build/libs/` y el de NeoForge en `neoforge/build/libs/`.

| Carpeta | Qué hay |
|---|---|
| `common/` | El mod: código y recursos que valen para los dos |
| `fabric/` | Lo propio de Fabric |
| `neoforge/` | Lo propio de NeoForge |

Para abrir el juego de pruebas: `./gradlew :fabric:runClient` o `./gradlew :neoforge:runClient`. El código de `common/` no
usa nada de Fabric ni de NeoForge: lo pide a `Platform` y `ClientPlatform`.

## Licencias

- Código: [MIT](LICENSE).
- Animaciones y texturas de partículas: CC0 (detalle en [CREDITS.md](CREDITS.md)).
- Librerías y assets de terceros: ver [CREDITS.md](CREDITS.md).

Este proyecto no contiene código copiado de otros mods. No incluye assets de Nintendo / The Pokémon Company, salvo
la Poké Ball del icono, que es marca suya. No está afiliado a Cobblemon, a Mega Showdown, a Nintendo ni a The Pokémon Company.
