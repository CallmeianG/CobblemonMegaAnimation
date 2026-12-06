# Cobblemon Mega Animations

Addon de código abierto para **[Cobblemon: Mega Showdown](https://modrinth.com/mod/cobblemon-mega-showdown)**
que hace que **el jugador** reproduzca una animación cuando uno de sus Pokémon hace **Mega Evolución**.

La animación depende del **activador** que el jugador lleve equipado (pulsera mega, anillo,
guante, etc.), de forma que cada activador puede tener su propio gesto.

> Estado: **en desarrollo temprano**. De momento solo hay una animación de prueba que un operador
> puede lanzar con `/megaanim test`; todavía no se activa al megaevolucionar.

## Alcance

- ✅ **Mega Evolución:** es el único objetivo por ahora.
- 🔜 **Más adelante:** Teracristalización, movimientos Z y Dynamax, una vez que la Mega Evolución
  esté terminada y estable.

## Cómo funcionará

1. **Detector:** el servidor se entera de que un jugador ha activado una Mega Evolución.
2. **Selector:** elige la animación según el activador equipado (vía Accessories).
3. **Red:** el servidor avisa a los clientes cercanos.
4. **Reproductor:** cada cliente reproduce la animación sobre el jugador.

Las animaciones se asignarán a cada activador mediante archivos JSON en
`data/megaanim/activator_animations/`, para que packs de datos puedan añadir o cambiar asignaciones.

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
