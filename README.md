# Cobblemon Mega Animations

*English: [guide to add animations](docs/adding-animations.md) · [changelog](CHANGELOG.md)*

Addon de código abierto para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)**
que hace que **el jugador** reproduzca una animación cuando uno de sus Pokémon hace **Mega Evolución**.

La animación depende del **activador** que el jugador lleve equipado (pulsera mega, anillo,
guante, etc.), de forma que cada activador puede tener su propio gesto.

> Versión **1.3.0**. La animación se reproduce al megaevolucionar **en batalla** y depende del activador equipado:
> pulseras (cuatro al azar, sin repetir la última), Omniaro, Mega Aro, guante de Korrina, pulsera de May, brazalete de Brendan, anillo de Lysandre,
> ancla de Archie, colgante de Diantha, gafas de Maxie, tiara de Lisia, tobillera de Zinnia y una por defecto. Fuera de batalla la mega solo se registra en el log. Quien megaevoluciona
> ve además una cámara cinemática, y quien entra en el alcance a mitad de la animación la ve desde donde va. Cada
> jugador puede desactivarlo con `/megaanim desactivar`. Cambios: [CHANGELOG.md](CHANGELOG.md).

## Alcance

- ✅ **Mega Evolución:** es el único objetivo por ahora.
- 🔜 **Más adelante:** Teracristalización, movimientos Z y Dynamax, una vez que la Mega Evolución
  esté terminada y estable.

## Cómo funciona

1. **Detector:** el servidor se entera de que un jugador ha activado una Mega Evolución.
2. **Selector:** elige la animación según el activador equipado (vía Accessories).
3. **Red:** el servidor avisa a los clientes cercanos.
4. **Reproductor:** cada cliente reproduce la animación sobre el jugador.

Las animaciones se asignan a cada activador mediante archivos JSON en
`data/megaanim/activator_animations/`, para que packs de datos puedan añadir o cambiar asignaciones.
Guía paso a paso: [docs/anadir-animaciones.md](docs/anadir-animaciones.md) (en inglés:
[docs/adding-animations.md](docs/adding-animations.md)).

## Comandos

Todo va bajo `/megaanim`:

- `/megaanim activar|desactivar` (cada jugador): activa o desactiva las animaciones de mega solo para ti.
- `/megaanim camara activar|desactivar` (cada jugador): activa o desactiva la cámara cinemática durante tu
  animación; la animación se sigue viendo.
- `/megaanim camara giratoria|arriba|lateral|detras|general` (cada jugador): elige la toma de esa cámara y la activa.
  - **Giratoria:** gira despacio delante de ti (la de siempre).
  - **Arriba:** desde lo alto, en diagonal.
  - **Lateral:** de cerca, delante y a un lado.
  - **Detrás:** sobre tu hombro, mirando hacia tu Pokémon.
  - **General:** de lado, con tu personaje y tu Pokémon a la vez: se ven tu animación y la transformación de Mega
    Showdown juntas.
- `/megaanim estado` (cada jugador): muestra si las animaciones, la cámara y las chispas están activadas.
- `/megaanim ajustes` (cada jugador): abre la pantalla de ajustes.
- `/megaanim info` (cada jugador): lista los comandos y para qué sirven.
- `/megaanim test [animación]` (operadores): lanza la animación del activador equipado, o la indicada.

Los subcomandos están en el idioma del juego y, además, siempre en inglés (`enable`, `disable`, `status`, `camera`,
`config`, `info`, `test`; tomas: `orbit`, `top`, `side`, `behind`, `overview`). Idiomas: español (latino y de España), inglés, portugués de Brasil, ruso y chino
simplificado. Si cambias el idioma del juego, los nombres cambian al momento, sin salir del mundo.

## Ajustes

Cada jugador decide qué ve, en `config/megaanim-client.json5` o en la pantalla de ajustes (`/megaanim ajustes`, o el
botón del mod en [Mod Menu](https://modrinth.com/mod/modmenu), que es opcional):

| Opción | Por defecto | Qué hace |
|---|---|---|
| Animaciones de mega | sí | Ver las animaciones, las tuyas y las de los demás. |
| Cámara cinemática | sí | La cámara se mueve durante tu animación. |
| Toma de cámara | Giratoria | Qué toma sigue esa cámara (ver los comandos). |
| Chispas | sí | Esfera, rayos y chispas mientras el Pokémon se transforma; estallido, espirales y símbolo de la mega al cambiar de forma. |

Los cambios se aplican al momento, sin reiniciar.

## Requisitos (jugador)

El mod va **en el servidor y en cada cliente**: el servidor detecta la mega y los clientes reproducen la animación.

- Minecraft 1.21.1 con Fabric Loader
- Fabric API
- Cobblemon 1.8.4
- Cobblemon: Mega Showdown 1.4 (y sus propias dependencias)
- Accessories y owo-lib
- [playerAnimator](https://modrinth.com/mod/playeranimator) 2.0.4 (no viene incluido; hay que instalarlo)

## Compilar

Requiere Java 21. Si no lo tienes, Gradle descarga uno automáticamente.

```sh
./gradlew build
```

El jar queda en `build/libs/`.

## Licencias

- Código: [MIT](LICENSE).
- Animaciones y texturas de partículas: CC0 (detalle en [CREDITS.md](CREDITS.md)).
- Librerías y assets de terceros: ver [CREDITS.md](CREDITS.md).

Este proyecto no contiene código copiado de otros mods. No incluye assets de Nintendo / The Pokémon Company, salvo
la Poké Ball del icono, que es marca suya. No está afiliado a Cobblemon, a Mega Showdown, a Nintendo ni a The Pokémon Company.
