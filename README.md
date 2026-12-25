# Cobblemon Mega Animations

*English: [guide to add animations](docs/adding-animations.md) · [changelog](CHANGELOG.md)*

Addon de código abierto para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)**
que hace que **el jugador** reproduzca una animación cuando uno de sus Pokémon hace **Mega Evolución** o se
**teracristaliza**.

La animación depende del **activador** que el jugador lleve equipado (pulsera mega, anillo,
guante, Orbe Teracristal, etc.), de forma que cada activador puede tener su propio gesto.

> Versión **2.0.0**. La animación se reproduce **en batalla** y depende del activador equipado.
>
> - **Mega:** pulseras (cuatro al azar, sin repetir la última), Omniaro, Mega Aro, guante de Korrina, pulsera de May, brazalete de Brendan, anillo de Lysandre,
> ancla de Archie, colgante de Diantha, gafas de Maxie, tiara de Lisia, tobillera de Zinnia y una por defecto.
> - **Tera:** Orbe Teracristal (cinco al azar, sin repetir la última) y Omniaro.
>
> Fuera de batalla no hay animación. Quien la hace ve además una cámara cinemática, y quien entra en el alcance a mitad de la animación la ve desde donde va. Cada
> jugador puede desactivarlo en el menú de ajustes (tecla **K**). Cambios: [CHANGELOG.md](CHANGELOG.md).

## Alcance

- ✅ **Mega Evolución**
- ✅ **Teracristalización**
- 🔜 **Más adelante:** movimientos Z y Dynamax.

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

Debajo hay un apartado para **Megaevolución**, otro para **Teracristalización** y otro para el **Omniaro** (sea para la
mega o para la tera), con las mismas cuatro opciones. Algo se ve si está activado arriba y en su apartado. La toma de
cada apartado es «Por defecto» (la de arriba) o una propia.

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
