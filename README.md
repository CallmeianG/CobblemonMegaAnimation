# Cobblemon Mega Animations

Addon de código abierto para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)**
que hace que **el jugador** reproduzca una animación cuando uno de sus Pokémon hace **Mega Evolución**.

La animación depende del **activador** que el jugador lleve equipado (pulsera mega, anillo,
guante, etc.), de forma que cada activador puede tener su propio gesto.

> Estado: **en desarrollo**. La animación ya se reproduce al megaevolucionar **en batalla** y depende del
> activador equipado (pulseras, anillos, gafas de Maxie y una por defecto). Fuera de batalla la mega solo se
> registra en el log. Quien megaevoluciona ve además una cámara cinemática, y quien entra en el alcance a mitad
> de la animación la ve desde donde va. Cada jugador puede desactivarlo con `/megaanim desactivar`.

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
`data/megaanim/activator_animations/`, para que packs de datos puedan añadir o cambiar asignaciones
(formato y pasos en la sección 7 de [docs/research.md](docs/research.md)).

## Comandos

Todo va bajo `/megaanim`:

- `/megaanim activar|desactivar` (cada jugador): activa o desactiva las animaciones de mega solo para ti.
- `/megaanim camara activar|desactivar` (cada jugador): activa o desactiva la cámara cinemática durante tu
  animación; la animación se sigue viendo.
- `/megaanim camara giratoria|arriba|lateral|detras|general` (cada jugador): elige la toma de esa cámara y la activa.
  - **Giratoria:** gira despacio delante de ti (la de siempre).
  - **Arriba:** desde lo alto, casi en picado.
  - **Lateral:** inclinada, delante a tu derecha.
  - **Detrás:** sobre tu hombro derecho, mirando hacia tu Pokémon.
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
| Chispas | sí | Esfera, rayos y chispas mientras el Pokémon se transforma; estallido, espirales y emblema al cambiar de forma. |

Los cambios se aplican al momento, sin reiniciar.

## Requisitos (jugador)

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
- Animaciones: CC-BY 4.0 o CC0 (se indicará en cada una).
- Librerías y assets de terceros: ver [CREDITS.md](CREDITS.md).

Este proyecto no contiene código copiado de otros mods ni assets de Nintendo / The Pokémon Company.
No está afiliado a Cobblemon, a Mega Showdown, a Nintendo ni a The Pokémon Company.
