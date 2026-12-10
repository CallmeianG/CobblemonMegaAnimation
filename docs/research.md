# Investigación (Fase 0)

Notas de investigación previas a implementar nada. Cada dato indica de dónde sale.
Fecha de consulta: 2026-12-04.

Versiones de referencia:
- Cobblemon **1.8.4** (tag `1.8.4` en GitLab, commit `b79dbcca80`).
- Mega Showdown **1.4+1.8.4+1.21.1-release**: el código leído es el de la rama `main` de
  https://github.com/yajatkaul/Mega_Showdown (commit `aa5df548`), cuyo `gradle.properties`
  declara `mod_version=1.4+1.8.4+1.21.1-release`, o sea la misma versión.

> El código de Cobblemon y de Mega Showdown solo se ha **leído** para entenderlo. No se ha
> copiado nada al proyecto. Los nombres de clases y métodos se citan únicamente para saber
> qué API pública usar.

---

## 1. Dependencias y coordenadas Maven

Todas comprobadas en el `maven-metadata.xml` del repositorio oficial de cada proyecto.

| Dependencia | Repositorio | Coordenadas | Fuente |
|---|---|---|---|
| Fabric API | `https://maven.fabricmc.net/` | `net.fabricmc.fabric-api:fabric-api:0.116.19+1.21.1` | maven-metadata.xml de FabricMC |
| Fabric Loader | `https://maven.fabricmc.net/` | `net.fabricmc:fabric-loader:0.20.1` | https://meta.fabricmc.net/v2/versions/loader/1.21.1 (última estable) |
| Fabric Loom | `https://maven.fabricmc.net/` | plugin `net.fabricmc.fabric-loom-remap` `1.17.11` | Ver nota de Loom abajo |
| Cobblemon | `https://maven.impactdev.net/repository/development/` | `com.cobblemon:fabric:1.8.4+1.21.1` | maven-metadata.xml de ImpactDev (Maven oficial de Cobblemon) |
| Mega Showdown | `https://api.modrinth.com/maven` | `maven.modrinth:cobblemon-mega-showdown:1.4+1.8.4+1.21.1-release` | API de Modrinth, proyecto `SszvX85I`, versión `ZyP6pGGc` (Fabric, 1.21.1) |
| Accessories | `https://maven.wispforest.io/releases/` | `io.wispforest:accessories-fabric:1.1.0-beta.54+1.21.1` | maven-metadata.xml de Wisp Forest |
| owo-lib | `https://maven.wispforest.io/releases/` | `io.wispforest:owo-lib:0.12.15.4+1.21` | Versión exacta que pide el POM de Accessories 1.1.0-beta.54 |
| playerAnimator | `https://maven.kosmx.dev/` | `dev.kosmx.player-anim:player-animation-lib-fabric:2.0.4+1.21.1` | maven-metadata.xml de maven.kosmx.dev |

**Mega Showdown no tiene Maven propio.** Se usa el Maven de Modrinth, que es oficial de Modrinth
y sirve cualquier versión publicada allí.

**Nota sobre Loom:** la plantilla oficial de Fabric para 1.21.1
(https://github.com/FabricMC/fabric-example-mod/tree/1.21.1) usa `loom_version=1.19-SNAPSHOT`
y el plugin `net.fabricmc.fabric-loom-remap`. Al inspeccionar los jars de Loom:
- 1.18.x y 1.19.x tienen bytecode de **Java 25** (major 69), así que Gradle tendría que ejecutarse con Java 25.
- 1.17.11 tiene bytecode de **Java 21** (major 65). Su metadata exige `org.gradle.jvm.version=21`
  y `org.gradle.plugin.api-version=9.5.0`, es decir, Gradle ≥ 9.5.

Por eso se usa **Loom 1.17.11 + Gradle 9.7.1** (Java 21 en todo el proceso). Gradle descarga
el JDK 21 automáticamente (plugin `foojay-resolver-convention` 1.0.0 y
`gradle/gradle-daemon-jvm.properties`).

**Dependencias de tiempo de ejecución que NO están en la lista del proyecto** (dato de la API de
Modrinth para la versión `ZyP6pGGc` y del POM de Cobblemon):
- Mega Showdown requiere **Architectury API** (`lhGA9TYQ`, LGPL-3.0).
- Cobblemon requiere **Fabric Language Kotlin** (dependencia `compile` en su POM; también llega a
  Mega Showdown como dependencia transitiva).

Para compilar no hacen falta. Para lanzar el juego desde el entorno de desarrollo (`runClient`)
sí. Confirmado al ejecutar `runClient`: Fabric se negó a arrancar porque MSD pedía
"architectury 13.0.8 o posterior".

Cómo se resolvió:
- **Architectury API** `dev.architectury:architectury-fabric:13.0.8`, del Maven oficial
  `https://maven.architectury.dev/`, añadida como `modLocalRuntime`. Solo está en el entorno de
  desarrollo: no va en el jar ni en `fabric.mod.json`, porque ya la exige MSD.
- **Fabric Language Kotlin** no hizo falta añadirla, porque ya llega como dependencia transitiva de
  Cobblemon (`net.fabricmc:fabric-language-kotlin:1.13.6+kotlin.2.2.20`).

**Crash de Cobblemon en `runClient` (Kotlin + mappings de Mojang):**
- Síntoma: `ClassNotFoundException: net.minecraft.class_2960` dentro de `kotlin.reflect`, al
  inicializar `com.cobblemon.mod.common.pokemon.SpeciesAdditions`.
- Causa: Loom remapea el bytecode de Cobblemon a los nombres de Mojang, pero no los metadatos de
  Kotlin (`@kotlin.Metadata`), que siguen con nombres *intermediary*.
- Comprobado dentro del jar de Loom 1.17.11: `KotlinPluginUtils` solo activa el remapeo de esos
  metadatos (`KotlinMetadataTinyRemapperExtension`) si el proyecto aplica el plugin
  `org.jetbrains.kotlin.jvm`.
- Solución: aplicar `org.jetbrains.kotlin.jvm` 2.2.20, la misma versión que el Kotlin de Cobblemon,
  aunque el proyecto siga siendo 100 % Java. Después hay que borrar `.gradle/loom-cache` para que
  remapee de nuevo.
- Verificado: en el jar original, las clases `SpeciesAdditions*` contienen 21 referencias a
  `class_2960`; en el jar remapeado hay 0, todas convertidas a `ResourceLocation`.

**Motor de batallas de Cobblemon caído en `runClient` (codificación en Windows):**
- Síntoma: el juego arranca, pero el hilo "Cobblemon Showdown" falla en `GraalShowdownUnbundler`
  con `JsonSyntaxException: Expected BEGIN_OBJECT but was STRING at line 1 column 1` y después
  `NullPointerException`.
- Causa: `data/cobblemon/showdown.json` (dentro del jar de Cobblemon) es UTF-8 con BOM, y
  Cobblemon lo lee sin indicar codificación (comprobado con `javap` sobre
  `GraalShowdownUnbundler`). El juego de desarrollo hereda Windows-1252 de Gradle.
- Solución: `-Dfile.encoding=UTF-8` en `org.gradle.jvmargs` (`gradle.properties`).
- Verificado: con el cambio, el log muestra `Showdown has been started!` sin errores del
  *unbundler*.

---

## 2. Licencias

| Proyecto | Licencia | Fuente |
|---|---|---|
| Cobblemon | **MPL-2.0** | `LICENSE` en https://gitlab.com/cable-mc/cobblemon (tag 1.8.4) y ficha de Modrinth |
| Mega Showdown | **Mega Showdown License v2.1** (propia) | `LICENSE.md` en https://github.com/yajatkaul/Mega_Showdown y ficha de Modrinth (`LicenseRef-MEGA-SHOWDOWN-LICENSE-v2.1`) |
| Accessories | **MIT** (c) 2024 Wisp Forest | `LICENSE` en https://github.com/wisp-forest/accessories y ficha de Modrinth |
| owo-lib | **MIT** | Ficha de Modrinth (`ccKDOlHs`) |
| Emotecraft | **GPL-3.0-or-later** | `LICENSE` en https://github.com/KosmX/emotes y ficha de Modrinth |
| playerAnimator | **MIT** (c) 2022 KosmX | `LICENSE` en https://github.com/KosmX/minecraftPlayerAnimator y ficha de Modrinth |

Implicaciones para este proyecto:

- **Mega Showdown License v2.1, §1.3:** permite crear y distribuir *sidemods* (addons que
  interactúan con Mega Showdown) **sin pedir permiso** y sin quedar sujetos a esa licencia,
  siempre que no incluyan, copien ni deriven en gran medida de sus archivos fuente. Esto encaja
  con nuestra regla de no copiar código.
  - §1.1: usar su código fuente en mods públicos requiere permiso de Yajat Kaul. No lo haremos.
  - §1.4: sus assets son CC BY-NC-SA 4.0. No incluimos ni copiamos ninguno.
    - Referirse a ellos por id en tiempo de ejecución (MSD es dependencia obligatoria) no los redistribuye.
    - Aun así, en la Fase 5 se decidió no usar su sonido ni su partícula de mega: el sonido `mega_showdown:mega` ya
      lo reproduce MSD en el cambio de forma, y el origen de `mega.ogg` no se puede verificar.
  - §1.2: prohíbe el uso comercial de MSD. No nos afecta como addon MIT, pero conviene recordarlo
    a quien use el conjunto.
- **Cobblemon (MPL-2.0):** licencia copyleft por archivo. Usar su API desde código propio no
  obliga a cambiar nuestra licencia. No copiaremos archivos suyos.
- **Emotecraft (GPL-3.0):** no podemos incluir ni derivar código suyo en un proyecto MIT. Solo se
  usa como herramienta (plugin de Blockbench) para crear animaciones, y como compatibilidad
  opcional en tiempo de ejecución. Las animaciones que creemos con la herramienta son obra propia.
  Si en el futuro se integra con su API, habrá que revisarlo con cuidado antes.
- **playerAnimator y Accessories (MIT):** sin problema; se registran en CREDITS.md.

---

## 3. Cómo activa Mega Showdown la Mega Evolución

Hay **dos caminos** distintos.

### 3.1 En batalla

1. Cobblemon procesa la instrucción `-mega` de Showdown en
   `com.cobblemon.mod.common.battles.interpreter.instructions.MegaInstruction`. Allí dispara
   `CobblemonEvents.MEGA_EVOLUTION.post(MegaEvolutionEvent(battle, battlePokemon))`.
   *Fuente: Cobblemon 1.8.4, `common/src/main/kotlin/.../battles/interpreter/instructions/MegaInstruction.kt`, línea 33.*
2. El evento está declarado en `CobblemonEvents.kt` como
   `val MEGA_EVOLUTION = EventObservable<MegaEvolutionEvent>()`.
   *Fuente: Cobblemon 1.8.4, `api/events/CobblemonEvents.kt`, línea 148.*
3. `MegaEvolutionEvent` (paquete `com.cobblemon.mod.common.api.events.battles.instruction`) es un
   `data class` con `battle: PokemonBattle` y `pokemon: BattlePokemon`.
   *Fuente: Cobblemon 1.8.4, `api/events/battles/instruction/MegaEvolutionEvent.kt`.*
4. Mega Showdown se suscribe a ese evento en `event/CobbleEvents.java`
   (`CobblemonEvents.MEGA_EVOLUTION.subscribe(Priority.NORMAL, ...)`) y aplica el cambio de forma
   con `MegaGimmick.megaEvolveInBattle(...)`.
   *Fuente: MSD, `common/src/main/java/.../event/CobbleEvents.java`, líneas 68 y 380-387.*

El botón de Mega en la interfaz de batalla solo aparece si el jugador "tiene" el gimmick. MSD
añade o quita el key item `cobblemon:key_stone` a los datos del jugador según lleve un activador
(`GimmickTurnCheck`).

### 3.2 Fuera de batalla

1. En el cliente, MSD añade una opción "Mega evolucionar" a la rueda de interacción de Cobblemon.
   Al pulsarla envía un paquete `MegaEvoPacket` al servidor.
   *Fuente: MSD, `client/CobbleClientEvents.java`, líneas ~40-46.*
2. En el servidor, `MegaEvoHandler` llama a `MegaGimmick.megaToggle(pokemon)`, que alterna entre
   `megaEvolve` y `unmegaEvolve`. Solo actúa si la opción de configuración `outSideMega` está
   activa (por defecto `true`).
   *Fuente: MSD, `networking/server/handler/MegaEvoHandler.java` y `gimmick/MegaGimmick.java`, líneas 91-120.*
3. `megaToggle` también se llama al quitarle la Mega Piedra al Pokémon (desmegaevolución) y al
   moverlo al PC.
   *Fuente: MSD, `event/CobbleEvents.java` línea 428 y `mixin/packet/MovePartyPokemonToPCHandlerMixin.java`.*

Fuera de batalla **Cobblemon no dispara `MEGA_EVOLUTION`**: es lógica propia de MSD.

---

## 4. Activadores

MSD comprueba los activadores con Accessories (`AccessoriesCapability` /
`SlotEntryReference`) buscando ítems con ciertos **tags** en los slots de accesorio del jugador.
*Fuente: MSD, `gimmick/GimmickTurnCheck.java` (`hasGimmick`, caso `MEGA_EVOLUTION`) y `utils/AccessoriesUtils.java`.*

Condición para poder megaevolucionar: config `mega` activa **y** un ítem del tag
`mega_showdown:mega_bracelet` **o** del tag `mega_showdown:omni_ring`, **y** no tener ya otro
Pokémon megaevolucionado (salvo que la config `multipleMegas` esté activa).

Tag `mega_showdown:mega_bracelet` (17 ítems).
*Fuente: MSD, `common/src/generated/data/mega_showdown/tags/item/mega_bracelet.json`.*

- `mega_showdown:mega_bracelet`
- `mega_showdown:mega_bracelet_red`, `_yellow`, `_pink`, `_green`, `_blue`, `_black`
- `mega_showdown:may_bracelet`
- `mega_showdown:mega_ring`
- `mega_showdown:lysandre_ring`
- `mega_showdown:brendan_mega_cuff`
- `mega_showdown:korrina_glove`
- `mega_showdown:maxie_glasses`
- `mega_showdown:archie_anchor`
- `mega_showdown:diantha_mega_charm`
- `mega_showdown:zinnia_mega_anklet`
- `mega_showdown:lisia_mega_tiara`

Tag `mega_showdown:omni_ring`: `mega_showdown:omni_ring`. Sirve para todos los gimmicks, mega incluido.

Slot de Accessories: `mega_showdown:mega_slot` (1 hueco). Acepta `#mega_showdown:mega_bracelet`
y `#mega_showdown:omni_ring`.
*Fuente: MSD, `resources/data/mega_showdown/accessories/slot/mega_slot.json` y `resources/data/accessories/tags/item/mega_slot.json`.*

> Para nuestro selector basta con leer qué ítem hay en los slots de Accessories del jugador y
> buscarlo en nuestro JSON `activator_animations`. Como los packs de datos pueden añadir ítems a
> esos tags, conviene admitir también tags además de ítems concretos. Decidido en la Fase 4: se admiten (ver sección 7).

---

## 5. ¿Evento público o mixin?

| Caso | ¿Hay evento? | Detalle |
|---|---|---|
| Mega **en batalla** | **Sí** | `CobblemonEvents.MEGA_EVOLUTION` (API pública de Cobblemon). Da `battle` y `pokemon` (`BattlePokemon`), del que se puede sacar el jugador dueño. No hace falta mixin. |
| Mega **fuera de batalla** | **No específico** | MSD tiene `MSDFormChanging.EVENT` (Architectury), con `FormChangeEvent(context: Pokemon, battle: PokemonBattle?, state: Apply/Revert)`, cancelable. Se dispara en **todos** los cambios de forma de MSD, no solo en la mega, y no indica cuál es. En `megaEvolve` la marca `is_mega` se escribe **después** de aplicar el efecto, así que dentro del evento tampoco sirve para distinguirlo. |

*Fuentes: Cobblemon 1.8.4 `CobblemonEvents.kt`; MSD `api/event/MSDFormChanging.java` y `api/codec/Effect.java` (líneas 63, 100, 137, 177); MSD `gimmick/MegaGimmick.java`.*

Otros eventos públicos de MSD (no relevantes, fuera de alcance): `DynamaxStartCallback`,
`DynamaxEndCallback`, `UltraBurstCallback`.

**Decisión (Fase 2):**
- **En batalla:** evento público `CobblemonEvents.MEGA_EVOLUTION`, suscrito con `Priority.LOWEST` para
  ejecutarse después de que MSD aplique la forma. MSD usa `megaEvolveInBattle`, que no pasa por
  `megaEvolve`, así que no hay aviso doble.
- **La animación solo se lanza en batalla.** Fuera de batalla la mega **solo se registra en el log, sin
  animación, por decisión del usuario**.
- **Fuera de batalla:** un mixin pequeño al final de `MegaGimmick.megaEvolve(Pokemon)`
  (`io.github.callmeiang.megaanim.mixin.MegaGimmickMixin`). Es el primero de los dos mixins del proyecto y es frágil:
  - Dependencia: el método estático `megaEvolve(Pokemon)` de `com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick`
    (MSD 1.4+1.8.4+1.21.1). A él llegan, vía `megaToggle`, la rueda de interacción, el cambio de objeto y el paso al PC.
  - `megaEvolve` puede salir sin hacer nada (p. ej. sin Mega Piedra): por eso se comprueba `MegaGimmick.isMega(pokemon)` al final.
  - `require = 0`: si MSD renombra o cambia el método, el juego no se cae; solo deja de detectarse la mega fuera de batalla.
    `MixinCheck` escribe un `warn` al arrancar el servidor si `MegaGimmick.megaEvolve(Pokemon)` ya no existe
    (comprueba la firma que usa el mixin, no el método inyectado; no detecta que MSD cambie lo que hace por dentro).
  - Si se rompe tras actualizar MSD: revisar con `javap` la firma de `megaEvolve` y ajustar el `method` del `@Inject`.

**Segundo mixin (Fase 3, solo cliente): `client.mixin.CameraMixin`**
- Qué engancha: el final (`TAIL`) de `net.minecraft.client.Camera.setup(BlockGetter, Entity, boolean, boolean, float)`,
  con `@Shadow` de `setRotation`, `setPosition(Vec3)`, `move` y `getMaxZoom`.
- Por qué: Minecraft no tiene API para hacer girar la cámara alrededor del jugador (cámara cinemática de la Fase 3).
- Solo actúa mientras `CinematicCamera` está activa y la entidad de la cámara es el jugador local.
- Va en `megaanim.client.mixins.json` con `"environment": "client"`: el servidor dedicado no lo carga.
- Sin `require = 0` (objetivo vanilla). Si se rompe al actualizar Minecraft, el cliente fallará:
  revisar con `javap` las firmas de `Camera` y cómo coloca `setup` la tercera persona.
- Riesgo: puede chocar con las cámaras de montura de Cobblemon o con otros mods de cámara mientras dura el giro.

**Tercer mixin (Fase 5): `mixin.BattleActorMixin`**
- Qué engancha: el final (`RETURN`) de `com.cobblemon.mod.common.api.battles.model.actor.BattleActor.setActionResponses(List)`.
  Cobblemon 1.8.4 lo llama desde `BattleSelectActionsHandler` al aceptar la elección del jugador; si la elección no
  es válida, lanza `IllegalActionChoiceException` y no se llega al final.
- Por qué: para que la animación empiece al confirmar el ataque con el botón de mega, sin esperar a que la batalla
  resuelva el turno. El evento `MEGA_EVOLUTION` llega mucho después (cuando el rival ha elegido y se procesa la
  instrucción `-mega`). Cobblemon no tiene evento público para "el jugador eligió su acción".
- Cómo reconoce la mega:
  - una `MoveActionResponse` con `getGimmickID()` = `"mega"` (`ShowdownMoveset.Gimmick.MEGA_EVOLUTION`);
  - la respuesta `i` corresponde a `getActivePokemon().get(i).getBattlePokemon()`;
  - solo `PlayerBattleActor` (`getEntity()` → `ServerPlayer`).
- Después, `MegaEvolutionDetector` anota el Pokémon (`STARTED_AT_CHOICE`). Cuando llega `MEGA_EVOLUTION` no relanza
  la animación: solo reinicia el límite de espera del cambio de forma (`MegaTransformWatcher.megaApplied`).
- Límites: 60 s desde la elección (incluye esperar al rival) y, tras la mega, la pausa de MSD. El cliente se suelta
  solo a los 65 s.
- `require = 0`: si Cobblemon cambia el método, no se cae nada; la animación vuelve a empezar con `MEGA_EVOLUTION`.
  Si se rompe tras actualizar Cobblemon, revisar con `javap` `BattleActor.setActionResponses` y `MoveActionResponse`.

**Entrar a mitad de una animación (Fase 3):** `EntityTrackingEvents.START_TRACKING` se dispara al principio de
`ServerEntity.addPairing`, **antes** de que el cliente reciba al jugador que empieza a ver. Por eso el aviso
se anota y el paquete se envía al final del tick (`ActiveAnimations`).

---

## 6. Verificado después de la Fase 0

- La API de playerAnimator 2.0.4: verificada en la Fase 1 (ver `AnimationPlayer`).
- La API de Accessories para leer slots y el jugador dueño desde un `BattlePokemon`: verificadas en la Fase 2 (abajo).

### Verificado en la Fase 2 (javap sobre los jars remapeados)

- Jugador desde un `BattlePokemon`: `getActor()` → si es `PlayerBattleActor`, `getEntity()` devuelve `ServerPlayer`
  (puede ser `null` si se desconectó). Cualquier otro actor (NPC, salvaje) se ignora. `getEffectedPokemon()` da el `Pokemon`.
- Suscripción desde Java: `EventObservable.subscribe(Priority, Consumer<T>)` (`Priority.LOWEST` existe).
- Fuera de batalla: `Pokemon.getOwnerPlayer()` → `ServerPlayer` o `null`.
- Accessories: `AccessoriesCapability.get(LivingEntity)` (puede ser `null`) → `getFirstEquipped(Predicate<ItemStack>)`
  → `SlotEntryReference` (o `null`) → `stack()`.
- Activador: ítem en el tag `mega_showdown:mega_bracelet` o `mega_showdown:omni_ring` (los `TagKey` se crean en nuestro código).

### Un solo comando `/megaanim`, solo en el cliente (verificado en fabric-command-api-v2 2.2.28)

- Primer intento: la raíz `megaanim` registrada en el cliente y también en el servidor (para `test`). Fallaba por dos
  motivos:
  - `ClientCommandInternals.executeCommand` solo manda al servidor los errores `dispatcherUnknownCommand` o
    `dispatcherParseException`, así que `/megaanim test` se quedaba en el cliente.
  - Al recibir el árbol del servidor, `ClientCommandInternals.copyChildren` añade cada nodo del cliente con
    `addChild` y después copia sus hijos **al nodo nuevo**. Si ya existe uno con el mismo nombre (el del servidor),
    Brigadier lo fusiona con el existente y descarta el nuevo; los hijos van al descartado. Por eso el
    autocompletado solo mostraba `test`.
- Solución: el servidor **no registra ningún comando**. `/megaanim` vive solo en el cliente
  (`MegaAnimClientCommand`). `test [animación]` manda el paquete `TestAnimationRequestPayload` (cliente → servidor),
  y `command.TestAnimationHandler` comprueba `hasPermissions(2)` y lanza la animación.
- El permiso de `test` en el cliente solo oculta la opción; quien decide es el servidor.
- Textos: claves de traducción en `assets/megaanim/lang/`, también las que manda el servidor
  (`Component.translatable`), así que cada jugador las ve en el idioma de su juego.
  - Idiomas: `en_us`, `es_es`, `es_mx` (copiado a `es_ar`, `es_cl`, `es_ec`, `es_uy` y `es_ve`), `pt_br`, `ru_ru` y
    `zh_cn`.
  - Los nombres de los subcomandos también se traducen (`megaanim.command.name.*`, leídos por `CommandNames`).
    - Los comandos del cliente se registran una sola vez, al entrar al mundo, pero el idioma se puede cambiar sin
      salir. Registrar solo el idioma de ese momento dejaba el autocompletado en el idioma viejo, mientras `info`
      ya mostraba el nuevo.
    - Por eso se registran los nombres de **todos** los archivos de idioma del mod (`CommandNames.loadAll`, con
      `ResourceManager.listResourceStacks("lang", ...)`, así que también los de paquetes de recursos). Cada literal
      lleva un `requires` que lo deja pasar solo si es el nombre del idioma actual o el inglés
      (`CommandNames.isActive`).
    - El `requires` se evalúa en cada pulsación del autocompletado y al ejecutar, y Fabric lo conserva al copiar los
      nodos al árbol del chat (`createBuilder` copia el requisito). Así el autocompletado sigue al idioma en vivo.
    - Los nombres repetidos ("info", "estado", "camera") se registran una vez.
    - Un nombre vacío o con espacios se cambia por el inglés.
    - Brigadier acepta literales con caracteres no latinos (ruso, chino): `LiteralCommandNode` compara el texto tal
      cual y solo exige un espacio o el final detrás.
---

## 7. Animación según el activador (Fase 4)

### Formato
Archivos `data/<namespace>/activator_animations/*.json` (cargados por `selector.ActivatorAnimationLoader`,
también con `/reload`):

```json
{
  "activators": ["mega_showdown:mega_bracelet", "#algun_mod:algun_tag"],
  "animation": "megaanim:mega_bracelet",
  "duration_ticks": 50,
  "transform_at_tick": 27
}
```
- `activators`: lista de ids de ítem; si empieza por `#` es un tag de ítems. Puede ir vacía.
- `animation`: id de la animación de playerAnimator (`<modid>:<campo "name" del JSON>`).
- `duration_ticks`: entero de 1 a 1200. Los campos desconocidos se ignoran.
- `transform_at_tick` (opcional, Fase 5): tick del momento clave de la animación, de 0 a `duration_ticks - 1`. En
  batalla, la animación se queda en la pose de ese tick hasta que el Pokémon cambia de forma (ver "Sincronía con el
  cambio de forma").
  - Si falta, la animación se reproduce seguida, sin pausa.
  - Si está mal, se avisa y se ignora solo ese campo.
  - Durante la pausa, el cliente suma un **tambaleo** rítmico encima de la pose, como la guardia de los juegos de
    pelea clásicos: rebote de 16 ticks; el cuerpo baja 0,8 px, el torso se inclina 3°, la cabeza 2° y los brazos
    4°. Aparece y desaparece en 6 ticks (`AnimationPlayer.HoldAtTick`).
- `hold_loop_from_tick` (opcional, Fase 5): durante la pausa, repetir el tramo `hold_loop_from_tick..transform_at_tick`
  en vez de quedarse quieta (Lisia aletea en bucle).
  - Necesita `transform_at_tick` y debe ser menor que él.
  - Conviene que la pose de los dos extremos sea la misma, para que el bucle no salte.
- `data/megaanim/activator_animations/default.json` (id `megaanim:default`) es la entrada por defecto; un pack de
  datos puede sustituirla con la misma ruta.
- Un archivo malo (JSON roto, sin `animation`, id inválido, duración fuera de rango) se salta con un aviso
  en el log; un ítem inexistente solo se ignora a sí mismo. Nunca provoca un crash.

### Prioridad (`AnimationSelector.select`)
1. Ítem exacto. 2. Tag (el primer archivo por orden de id). 3. Entrada por defecto (también con el activador vacío).
4. Si no hay por defecto: respaldo fijo en código (`megaanim:mega_bracelet`, 60 ticks, momento clave 27) con un aviso, una sola vez.
Si dos archivos ponen el mismo ítem exacto, se avisa al cargar y gana el primero por orden de id.

### Duración
playerAnimator: `KeyframeAnimation.getLength()` devuelve **`stopTick`** (no `endTick`; si `stopTick <= endTick`
la librería lo sube a `endTick + 3`). `duration_ticks` debe valer el `stopTick` de la animación.
Si no coincide no se rompe nada, porque el cliente manda: solo cambia cuánto tiempo recuerda el servidor la animación
para quien llega tarde. Sustituye a los 10 s fijos de la Fase 3, que ahora son solo el respaldo (200 ticks,
`MegaAnimNetworking.FALLBACK_DURATION_TICKS`) cuando no se conoce la duración, como en `/megaanim test <animacion>`
de una animación que ningún archivo declara.

### Sincronía con el cambio de forma (Fase 5)
Verificado con `javap` sobre MSD 1.4+1.8.4+1.21.1:
- `MegaGimmick.megaEvolveInBattle` aplica el efecto `mega_showdown:mega_evolution`
  (`data/mega_showdown/mega_showdown/effect/mega_evolution.json`):
  - partícula `cobblemon:mega_evolution` y sonido `mega_showdown:mega` sobre el Pokémon;
  - según sus datos, la forma cambia a los `snowstorm.apply_after` = 6.3 s (`PokemonEntity.after`);
  - la batalla se pausa `battle_pause_apply` = 10.3 s (`PokemonBattle.dispatchWaitingToFront`).
- **En el juego la forma cambió antes de esos 6.3 s:** con un primer intento que retrasaba el inicio de la
  animación según `apply_after`, la animación llegaba después de la transformación. Por eso el momento del cambio
  **se observa en vez de calcularse**.

Cómo funciona ahora:
1. `MegaEvolutionDetector` se suscribe con `Priority.HIGHEST`, antes que MSD (que usa `NORMAL`), y copia los
   aspectos del Pokémon (`Pokemon.getAspects()`) previos a la mega.
2. La animación se lanza **en el acto**. Si su archivo tiene `transform_at_tick`, el paquete pide quedarse en la pose
   de ese tick (`PlayAnimationPayload.holdAtKey`).
3. `detect.MegaTransformWatcher` compara cada tick los aspectos con los previos.
   - Cuando cambian, escribe en el log `Cambio de forma de X detectado N ticks después de la mega` y manda
     `ReleaseHoldPayload`; la animación sigue hasta el final.
   - Límite: la pausa de batalla de MSD (o 15 s si no se conoce). Pasado el límite, se suelta igual con un aviso.
4. En el cliente, `AnimationPlayer` envuelve la animación en un `AbstractModifier` propio (`HoldAtTick`).
   - Deja de pasarle ticks y le da el instante exacto del tick clave.
   - Por seguridad se suelta solo a los 20 s.
5. `ActiveAnimations` descuenta la pausa para quien llega tarde. Quien llega durante la pausa recibe la pose clave y
   también espera el aviso.
6. La cámara cinemática cuenta con la pausa prevista (`apply_after` − tick clave, leída por `detect.MsdMegaTiming`).
   Si la pausa dura más, espera al final de su giro hasta que termina la animación.

- `detect.MsdMegaTiming` (**frágil**, única clase que usa esta API de MSD) lee `apply_after` y `battle_pause_apply`.
  - Usa `Effect.getEffect(String)`, `Effect.snowStorm()` → `SnowStormParticle.apply_after()` y
    `Effect.battle_pause_apply()`.
  - Si la API cambia (`LinkageError`) o falta el efecto, avisa una vez y devuelve 0. Solo afecta al giro de la
    cámara y al límite de espera, no a la detección.
- `/megaanim test` no hace pausa, porque no hay Pokémon que se transforme.
### Animaciones exportadas de Blockbench
Verificado con `javap` sobre playerAnimator 2.0.4+1.21.1:
- Lee directamente el `.animation.json` que exporta Blockbench (`GeckoLibSerializer`: `animations` → `bones` →
  `rotation`/`position`/`scale`; `animation_length` en segundos × 20 = ticks).
- El id es `<namespace>:<nombre de la animación dentro del archivo>`, **no** el nombre del archivo. Dos archivos con
  la misma animación interna se pisan.
- Huesos: `head`, `torso` (tronco), `body` (todo el jugador, ver abajo), `right_arm`/`rightArm`, `left_arm`, `right_leg`, `left_leg`, `right_item`, `left_item`
  (`snake2Camel` convierte `left_arm` en `leftArm`). Otros nombres se ignoran.
- Huesos `*_bend` (codos y rodillas): se leen (X = cuánto dobla, Y = hacia dónde, Z se ignora), pero **solo se
  dibujan si el mod bendy-lib está instalado** (`BendHelper` usa `io.github.kosmx.bendylib`; `HelperImpl` comprueba
  `bendy-lib`). **Decisión del usuario (Fase 4, 2026-12-09): se incluye bendy-lib dentro de nuestro jar**
  (jar-in-jar), para que todos vean codos y rodillas sin instalar nada. Versión 5.1 del Maven de KosmX
  (`io.github.kosmx.bendy-lib:bendy-lib-fabric`; solo cliente; depende solo de `fabricloader >=0.15.11`).
  Modrinth no publica versión para 1.21.1, así que su compatibilidad con 1.21.1 se comprueba con `test_axes`.
  Si no funciona, se vuelve a "sin codos". Licencia CC-BY-4.0: atribución en `CREDITS.md`.
- Huesos del formato Blockbench y a qué parte de playerAnimator van (verificado en `GeckoLibSerializer`):
  `torso` → el tronco (parte `body` de playerAnimator); `body` → **todo el jugador** (parte `torso` de playerAnimator,
  la raíz). Es decir, en Blockbench, `torso` = tronco y `body` = todo el cuerpo.
- `animation_length` × 20 se redondea hacia arriba (`Math.ceil`): 3.0 s = 60 ticks, 2.5 s = 50 ticks.
- Curvas de suavizado: un fotograma puede ser `{"vector": [x,y,z], "easing": "easeInOutSine"}`. `Easing.easeFromString`
  quita el prefijo `ease` y busca el resto en el enum `Ease` (`INOUTSINE`, `OUTCUBIC`, `OUTBACK`...); si no lo
  encuentra, usa lineal. **La curva se aplica al tramo que SALE de ese fotograma** (`isEasingBefore = false`, que
  `GeckoLibSerializer` no cambia), al revés que el plugin de GeckoLib de Blockbench, que la aplica al tramo que llega.
- Signos verificados en el juego con `test_axes`: los codos (`*_arm_bend`) se doblan de forma natural con X
  **negativa**; brazo, apertura, cabeza y `body` (posición) salen como en la vista previa de Blockbench.
- **Brazo levantado al frente + Z** (observado en el juego con `test_reach`, 2026-12-09): con X ≈ -90, la Z
  mueve el brazo hacia los lados con el signo **contrario** al del brazo colgando: `right_arm` Z+ abre hacia
  fuera y `left_arm` Z- abre hacia fuera (las dos dieron una V). Para juntar las manos delante del pecho, con
  el brazo al frente: `right_arm` Z **negativa** y `left_arm` Z **positiva**. La vista previa de Blockbench
  no lo muestra así: comprobar en el juego las poses en que se tocan las manos.
  **Corrección (mismo día):** al forzar la Z (-70/+35) los brazos quedaron paralelos: con el brazo al frente,
  la Z casi solo lo **gira sobre sí mismo** (giro de muñeca). Para acercar al centro un brazo levantado se usa la
  **Y**: `right_arm` Y negativa, `left_arm` Y positiva (como Minecraft al sostener una ballesta). Verificado con
  `mega_bracelet` (izq. `[-90,28,0]`, der. `[-92,-36,0]`: las manos se juntan).
- **Z del brazo colgando: espejo AL REVÉS de la vista previa** (verificado en el juego, 2026-12-09):
  `right_arm` Z+ abre hacia fuera y Z- va hacia el centro; `left_arm` Z- abre y Z+ va hacia el centro.
  Pruebas: `maxie_glasses` (izq. Z+25 pega la mano a la espalda), `archie_anchor` (con Z-140 en los dos, el
  izquierdo abrió y el derecho cruzó la cara) y `test_reach` (der. Z+45 / izq. Z-45 dieron una V). El tramo de Z
  de `test_axes` se había dado por correcto por error. Se corrigió la Z de los dos brazos en Archie, Diantha,
  Lisia y Zinnia; brazalete, anillo y Maxie ya estaban aprobados por el usuario.
- **Accesorios y codos/rodillas:** Accessories dibuja el accesorio (anillo, pulsera, tobillera) siguiendo la parte
  entera (brazo o pierna), sin saber que bendy-lib dobló la mitad inferior. Si se dobla el codo o la rodilla
  del miembro que lleva el accesorio, este se queda flotando donde estaría con el miembro recto (visto con el
  anillo en `lysandre_ring`). Regla: **no usar `_bend` en el miembro que lleva el activador.**
- Carpeta: `player_animations` (plural). playerAnimator también acepta `player_animation` (singular), pero avisa en el
  log de que es la carpeta equivocada.
- El juego lee los recursos de `build/resources/main`: tras exportar, `./gradlew processResources` (o lanzar con
  `runClient`) antes de reiniciar o pulsar F3+T.

### Cómo añadir una animación (resumen; la guía completa es de la Fase 6)
1. Crea la animación (formato Emotecraft v3, o exportada de Blockbench, ver arriba) en un resource pack o mod:
   `assets/<namespace>/player_animations/<nombre>.json`, con `"name": "<nombre>"` (en Blockbench: el nombre de
   la animación). Apunta su `stopTick`.
2. Crea en un pack de datos (carpeta del mundo `datapacks/` o mod) `data/<namespace>/activator_animations/<archivo>.json`
   con los `activators`, `animation: "<namespace>:<nombre>"` y `duration_ticks` = `stopTick`.
3. Recarga con `/reload` y prueba con `/megaanim test` llevando el activador equipado.
   El log muestra `Animaciones por activador cargadas: N` y los avisos de lo que se haya ignorado.
