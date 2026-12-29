# Añadir tus propias animaciones de Mega Evolución

*English version: [adding-animations.md](adding-animations.md)*

Cobblemon Mega Animations elige la animación del jugador según el **activador** que lleva equipado (Mega Pulsera,
anillo de Lysandre, gafas de Maxie...). Todo va por datos: puedes añadir o cambiar animaciones con un paquete de
recursos y un paquete de datos, sin tocar código.

Una animación son dos archivos:

| Archivo | Dónde | Quién lo necesita | Qué es |
|---|---|---|---|
| La animación | `assets/<namespace>/player_animations/<nombre>.animation.json` | **Cada cliente** (paquete de recursos) | El movimiento, exportado de Blockbench |
| La entrada del activador | `data/<namespace>/activator_animations/<archivo>.json` | **El servidor** (paquete de datos) | Qué ítems usan la animación y sus tiempos |

`<namespace>` es un id tuyo en minúsculas, por ejemplo `mipack`. No uses `megaanim` salvo que quieras sustituir un
archivo del mod (ver [Sustituir una animación del mod](#sustituir-una-animación-del-mod)).

> En un servidor, el paquete de datos va en el servidor y el de recursos lo tiene que instalar cada jugador (o
> mandarlo como paquete de recursos del servidor). Quien no tenga el archivo de la animación, simplemente no ve nada.

---

## 1. Crea la animación en Blockbench

1. Abre [Blockbench](https://www.blockbench.net/) con un modelo de jugador (rig) cuyos huesos se llamen como en la
   tabla de abajo. También puedes abrir una animación del mod para partir de ella (*Animation → Import Animations*);
   para que se importe, los nombres de los huesos tienen que coincidir.
2. Anima. La animación **no** debe repetirse en bucle.
3. Expórtala como `<nombre>.animation.json` (*Animation → Export Animations*). El mod lee directamente ese formato
   de Blockbench/GeckoLib.

### Huesos

| Hueso | Mueve |
|---|---|
| `head` | la cabeza |
| `torso` | el tronco (pecho) |
| `body` | **todo el jugador** (para agacharse, saltar o inclinarse) |
| `right_arm`, `left_arm` | los brazos |
| `right_leg`, `left_leg` | las piernas |
| `right_arm_bend`, `left_arm_bend`, `right_leg_bend`, `left_leg_bend` | codos y rodillas (X = cuánto se dobla, Y = hacia dónde) |

Los demás nombres se ignoran. Los codos y rodillas funcionan sin instalar nada: el mod incluye bendy-lib.

### Consejos aprendidos probando

- **Comprueba las poses en el juego, no solo en la vista previa de Blockbench.** Algunos giros no salen igual:
  - Con el brazo colgando, la Z va al revés: `right_arm` Z+ abre hacia fuera y `left_arm` Z- abre hacia fuera.
  - Con el brazo levantado al frente (X ≈ -90), la Z solo gira el brazo sobre sí mismo. Para acercar al centro una
    mano levantada usa la **Y**: `right_arm` Y negativa y `left_arm` Y positiva.
  - Los codos se doblan de forma natural con **X negativa**.
- **No dobles el miembro que lleva el activador.** Accessories dibuja el ítem sobre el brazo o la pierna entera; si
  doblas el codo o la rodilla, el anillo o la tobillera se queda flotando donde estaría el miembro recto.
- **Las curvas** (`"easing": "easeInOutSine"` y similares) se aplican al tramo que *sale* de ese fotograma.
- El id de la animación es `<namespace>:<nombre de la animación dentro del archivo>`, **no** el nombre del archivo.
  Dos archivos con una animación del mismo nombre se pisan.
- La carpeta es `player_animations` (en plural).

### Apunta tres datos

- **Duración en ticks:** `animation_length` × 20, redondeando hacia arriba (3 s = 60 ticks).
- **Tick clave:** el momento en que brilla el activador (el brazo arriba, la piedra a la vista...). Es cuando el
  Pokémon se transforma.
- **Posición del activador** en esa pose (ver abajo).

---

## 2. Escribe la entrada del activador

Crea `data/<namespace>/activator_animations/<archivo>.json`:

```json
{
  "activators": ["mega_showdown:mega_bracelet", "#mipack:mis_pulseras"],
  "animation": "mipack:mi_brazo_arriba",
  "duration_ticks": 60,
  "transform_at_tick": 27,
  "hold_loop_from_tick": 20,
  "activator_position": [-0.5, 1.82, 0.0]
}
```

| Campo | Obligatorio | Qué es |
|---|---|---|
| `activators` | sí | Ids de los ítems que usan esta animación. Si empieza por `#`, es un tag de ítems. Puede ir vacía. |
| `mechanic` | no | Mecánica de combate: `mega` (por defecto), `z_move`, `dynamax` o `tera`. Un activador puede tener una entrada por mecánica. Las cuatro se reproducen en batalla. |
| `animation` | sí | `<namespace>:<nombre de la animación>` del paso 1. |
| `duration_ticks` | sí | Duración en ticks, de 1 a 1200. |
| `transform_at_tick` | no | Tick clave, de 0 a `duration_ticks - 1`. En batalla, la animación **se queda en esa pose hasta que el Pokémon termina de transformarse** y luego acaba. Sin él, la animación se reproduce seguida. |
| `hold_loop_from_tick` | no | Durante la espera, repetir el tramo desde este tick hasta `transform_at_tick` en vez de quedarse quieta. Tiene que ser menor que `transform_at_tick`. Haz que los dos extremos tengan la misma pose para que el bucle no salte. |
| `activator_position` | no | `[derecha, arriba, delante]` en bloques desde los pies del jugador: dónde está el activador en la pose clave. Ahí se forma la esfera de luz. Cada valor entre -3 y 3. Por defecto, delante del pecho: `[0, 1.2, 0.25]`. |

Los campos desconocidos se ignoran. Un archivo roto se salta con un aviso en el log; nunca hace caer el juego. Un
campo opcional mal escrito se ignora solo a sí mismo.

### Varias animaciones para un activador

Con `variants` (opcional), en cada uso se tira un dado y sale una al azar, sin repetir la última:

```json
{
  "activators": ["mega_showdown:mega_bracelet"],
  "animation": "mipack:pose_1",
  "duration_ticks": 60,
  "transform_at_tick": 27,
  "variants": [
    { "animation": "mipack:pose_2", "duration_ticks": 50, "transform_at_tick": 20 },
    { "animation": "mipack:pose_3", "duration_ticks": 60, "transform_at_tick": 30 }
  ]
}
```

La animación de la entrada es el número 1 y las variantes, del 2 en adelante. Cada variante admite los mismos campos que
la entrada, menos `activators`, y no hereda nada de ella. El último número se guarda en el jugador.

### La animación de broma

Antes que nada, con cualquier activador se tira un dado aparte de 100 caras: si sale 67, se reproduce la animación de broma
(el meme del 67). Sale de `joke.json` en la mega, de `joke_tera.json` en la tera, de `joke_dynamax.json` en el
Dinamax y de `joke_z_move.json` en los movimientos Z: entradas normales con la lista `activators` vacía. Tu paquete puede sustituirlas con la misma ruta. Los efectos del 6 y el 7 solo van con las animaciones
del mod. Para verlas como operador: `/megaanim prueba` con `megaanim:six_seven`, `megaanim:six_seven_tera`,
`megaanim:six_seven_dynamax` o `megaanim:six_seven_z_move`.

### Una animación por cristal Z

En las entradas con `"mechanic": "z_move"`, el campo opcional `crystals` da una animación a cada cristal. La clave es el id
del cristal o el tipo en inglés, y dentro van los mismos campos que en una variante:

```json
"crystals": {
  "fire": {"animation": "mipack:baile_fuego", "duration_ticks": 118, "transform_at_tick": 96},
  "mega_showdown:pikanium_z": {"animation": "mipack:baile_pikachu", "duration_ticks": 141, "transform_at_tick": 119}
}
```

Se mira primero el id del cristal, después su tipo y, si no hay ninguno, vale la animación de la propia entrada. El mod trae
`z_<tipo>` y `z_<cristal>` (`z_fire`, `z_pikanium`...) y los mismos con `omni_ring_` delante para el Omniaro. Para verlos como
operador: `/megaanim prueba megaanim:z_fire`.

### El Omniaro y las mecánicas

El Omniaro sirve para todas las mecánicas, así que tiene un archivo por mecánica: `omni_ring_mega.json` (con
`"mechanic": "mega"`), `omni_ring_tera.json`, `omni_ring_dynamax.json` y `omni_ring_z_move.json`. Al buscar la animación, cada mecánica mira solo
sus entradas, y la entrada por defecto de cada una es `megaanim:default` para la mega y `megaanim:default_<mecánica>`
para las demás.

Mega Showdown dibuja el Omniaro en la muñeca del **brazo principal** (el derecho), no en la izquierda como las
pulseras. Tenlo en cuenta en la pose y en `activator_position`.

### Qué entrada gana

1. La que nombra el **ítem exacto**.
2. La que nombra un **tag** que contiene el ítem (el primer archivo por orden de id).
3. La entrada **por defecto**, `megaanim:default` (también cuando no hay nada equipado).

Si dos archivos nombran el mismo ítem exacto, el log avisa y gana el primero por orden de id.

### Cómo encontrar `activator_position`

En las animaciones del mod, la esfera parte de ese punto y sigue a la parte del cuerpo que lleva el accesorio. En las
tuyas se queda quieta ahí.

Parte de un activador parecido del mod y ajústalo en el juego:

| Activador | Valor |
|---|---|
| Pulsera en la muñeca izquierda levantada | `[-0.5, 1.82, 0.0]` |
| Anillo, mano izquierda al frente | `[-0.37, 1.37, 0.6]` |
| Colgante en el pecho | `[0.0, 1.2, 0.22]` |
| Gafas, lado derecho de la cabeza | `[0.28, 1.68, 0.3]` |
| Tiara, lazo arriba a la izquierda | `[-0.15, 1.9, 0.12]` |
| Tobillera (pose con la pierna levantada) | `[0.12, 0.75, 0.32]` |

Como referencia: 1 bloque = 16 píxeles; la cabeza va de 1,5 a 2 bloques de altura.

---

## 3. Pruébala

1. Pon el paquete de recursos en `resourcepacks/` y actívalo, y el de datos en la carpeta `datapacks/` del mundo.
2. Usa `/reload`. El log muestra `Animaciones por activador cargadas: N` y un aviso por cada cosa que se haya
   ignorado.
3. Como operador, equipa el activador y usa `/megaanim prueba` (`/megaanim test` en inglés), que reproduce la
   animación del activador equipado, o `/megaanim prueba mipack:mi_brazo_arriba` para cualquier animación por su id.
4. En una batalla de verdad, comprueba que la pose se mantiene mientras el Pokémon se transforma y que la esfera
   queda sobre el activador.

`/megaanim prueba` no se queda en la pose clave (no hay Pokémon transformándose), así que el final llega justo en el
tick clave.

---

## Sustituir una animación del mod

Usa la misma ruta que el archivo del mod y tu paquete lo sustituye. Por ejemplo, un paquete de datos con
`data/megaanim/activator_animations/default.json` cambia la entrada por defecto.

Entradas del mod (`data/megaanim/activator_animations/`): `default`, `bracelets`, `lysandre_ring`, `archie_anchor`,
`diantha_mega_charm`, `maxie_glasses`, `lisia_mega_tiara`, `zinnia_mega_anklet`,
`korrina_glove`, `may_bracelet`, `brendan_mega_cuff`, `mega_ring`, `omni_ring_mega`, `omni_ring_tera`, `omni_ring_dynamax`, `omni_ring_z_move`, `tera_orb`, `dynamax_band`, `z_ring`, `joke`, `joke_tera`, `joke_dynamax`, `joke_z_move`.

## Victorias y derrotas

Las animaciones de ganar o perder contra otro jugador no usan paquetes: cada jugador añade las suyas.

1. Haz la animación como en el [paso 1](#1-crea-la-animación-en-blockbench). También valen las de Emotecraft (`.json`).
2. Abre el menú (tecla **K**) → *Victorias y derrotas* → *Animación de victoria* (o *de derrota*).
3. Suelta el archivo en la ventana. O usa *Abrir carpeta* (`config/megaanim/animations`), cópialo y pulsa *Recargar*.
4. Elígela en la lista: sale en azul, con el nombre del archivo.

- Se usa la **primera** animación del archivo.
- Dura como mucho **15 segundos**; si es un bucle, se repite al menos 5 segundos o lo que dure una vuelta.
- Tamaño máximo: 512 KB, y 30 KB ya comprimido. Las del mod ocupan unos 10 KB, así que sobra.
- Los demás la ven sin instalar nada: la manda el servidor. Salen los efectos y la cámara generales.
- Mientras dura no se ven ni lo que llevas en la mano ni los accesorios, así que da igual cómo muevas el cuerpo. Vuelven al
  acabar.
- De Emotecraft valen los `.json`, no los `.emotecraft`.
- Un servidor puede apagarlas con `/gamerule megaanimCustomAnimations false` (entonces sale una al azar), y cada jugador
  puede ocultar las de los demás en ese mismo apartado.

## Licencia de tus animaciones

Las animaciones del mod son CC0. Si compartes las tuyas, elige una licencia (CC0 o CC-BY 4.0 van bien) y no incluyas
material de Nintendo, Game Freak ni The Pokémon Company.
