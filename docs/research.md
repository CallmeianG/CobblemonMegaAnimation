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
- **Tomas:** el mixin no calcula nada; pide a `CinematicCamera.framing` un `CameraShot.Framing` y hace
  `setPosition(foco)`, `setRotation` y `move(-smoothZoom(distancia, getMaxZoom(distancia)))`.
  - Verificado con `javap` en 1.21.1: `Camera.move(zoom, dy, dx)` construye `Vector3f(dx, dy, -zoom)` y lo gira con
    la rotación de la cámara, así que `dx` positivo va a la **derecha** de la cámara.
  - `CinematicCamera` aplica antes el hombro y saca el foco de los bloques. Al chocar se acerca en el acto y vuelve a
    alejarse poco a poco.
  - La distancia se corrige con el campo de visión del jugador (las tomas están pensadas para 70).
  - Al empezar se elige el lado, derecha o izquierda, con menos bloques y sin el Pokémon en medio.
  - Dos encuadres: **carga** (se mece, nunca se para) y **final**, que empieza al soltar la pausa (o en el tick clave si
    no la hay), tarda 22 ticks y dura 46 aunque la animación acabe antes, para que se vea el símbolo.
- Tomas (`client.camera.CameraShot`, elegida en los ajustes o con `/megaanim camara <toma>`):
  | Toma | Desde dónde | Foco (carga → final) | Pitch | Distancia |
  |---|---|---|---|---|
  | `orbit` | de frente ±55°; con el Pokémon delante, de 40° a 96° | 1,35 → 2,15 | 10 → 4 | 3,5 → 4,7 |
  | `top` | diagonal delantera, 17° a 53° | 1 → 2 | 50 → 34 | 4,4 → 5,3 |
  | `side` | diagonal delantera, 45° a 59° | 1,4 → 2,2 | 14 → −5 | 3,3 → 2,6 → 4,5 |
  | `behind` | detrás, hacia el Pokémon | 1,5 → 2,2 | 9 → 4 | 3,1 → 4,6; hombro 0,95 → 0,6 |
  | `overview` | perpendicular a la línea jugador-Pokémon | punto medio | 10 → 5 | la justa para que quepan los dos |
- **Dinamax** (`CameraShot.giant`, `CinematicCamera.followGiant`): la distancia sale del alto y el ancho reales de la caja en cada
  momento, no de los de antes de crecer. La forma Gigamax de MSD puede ser mucho mayor que la normal (Gengar pasa de 1,2 × 1,5 a
  8,1 × 11,3) y su modelo sobresale de la caja. Visto en el juego con Gengar, Venusaur, Kingler, Charizard, Pikachu y Lucario.
- **Buscar al Pokémon** (`client.camera.BattlePokemonLocator`, **frágil**): para todas las tomas.
  - Verificado con `javap` en Cobblemon 1.8.4: `PokemonEntity.isBattling()` lee `BATTLE_ID`, un dato sincronizado
    (`SynchedEntityData`), así que vale en el cliente. `getOwner()` **no** sirve en el cliente (usa
    `Pokemon.getOwnerEntity()`), y Cobblemon no llama a `setOwnerUUID` de vanilla.
  - Por eso toma el `PokemonEntity` en combate más cercano al jugador, en 16 bloques. En un combate normal es el suyo,
    porque sale delante de él. Si al empezar no hay ninguno, lo vuelve a buscar durante 40 ticks.
  - Sin Pokémon (o si la API cambia: `LinkageError`, aviso una vez), la toma supone que está 4 bloques delante.
  - Mejora posible si falla en combates dobles: que el servidor mande el id de la entidad en `PlayAnimationPayload`.

**Tercer mixin (Fase 5): `mixin.BattleActorMixin`**
- Qué engancha: el principio (`HEAD`) de `com.cobblemon.mod.common.api.battles.model.actor.BattleActor.writeShowdownResponse()`.
  En Cobblemon 1.8.4 solo lo llama `PokemonBattle.checkForInputDispatch()`, y solo cuando ningún actor tiene
  `getMustChoose()` a `true` (y no hay capturas pendientes): es decir, cuando **todos** han confirmado. Verificado con
  `javap` en `checkForInputDispatch`.
- Por qué: la animación empieza al cerrarse el turno, sin esperar a que Showdown lo resuelva (`MEGA_EVOLUTION` llega
  después). Cobblemon no tiene evento público para "todos eligieron".
  - Antes enganchaba `setActionResponses(List)`, que se llama al confirmar **cada** jugador: en PvP la animación
    empezaba aunque el rival aún no hubiera elegido. Corregido.
  - Contra Pokémon salvajes y NPC la IA elige en el acto, así que se ve igual que antes.
- Cómo reconoce la mega (al principio del método las respuestas aún están en `getResponses()`; luego se vacían):
  - una `MoveActionResponse` con `getGimmickID()` = `"mega"` (`ShowdownMoveset.Gimmick.MEGA_EVOLUTION`);
  - la respuesta `i` corresponde a `getActivePokemon().get(i).getBattlePokemon()`;
  - solo `PlayerBattleActor` (`getEntity()` → `ServerPlayer`).
- **Cola con varias megas en el mismo turno:** `MegaEvolutionDetector` junta las del tick (`CONFIRMED`). Si una batalla
  tiene más de una (también cuenta la de un NPC), ninguna empieza al cerrarse el turno: cada una espera a su evento
  `MEGA_EVOLUTION`. `MegaInstruction` los emite desde `dispatchWaiting`, de uno en uno y en el orden de la batalla, y
  MSD la pausa en cada mega. Medido en una partida: 1 s hasta el primero y 13 s más hasta el segundo.
- Con una sola mega, `MegaEvolutionDetector` anota el Pokémon (`STARTED_AT_CONFIRM`). Cuando llega `MEGA_EVOLUTION` no relanza
  la animación: solo reinicia el límite de espera del cambio de forma (`MegaTransformWatcher.megaApplied`).
- Límites: 30 s desde que se cierra el turno y, tras la mega, la pausa de MSD. Si la batalla termina antes
  (`PokemonBattle.getEnded()`), la pose se suelta en el acto. El cliente se suelta solo a los 45 s.
- `require = 0`: si Cobblemon cambia el método, no se cae nada; la animación vuelve a empezar con `MEGA_EVOLUTION`.
  Si se rompe tras actualizar Cobblemon, revisar con `javap` `BattleActor.writeShowdownResponse`,
  `PokemonBattle.checkForInputDispatch` y `MoveActionResponse`.

**Cuarto mixin (tera): `mixin.TerastallizeInstructionMixin`**
- Qué engancha: el principio (`HEAD`) de `com.cobblemon.mod.common.battles.interpreter.instructions.TerastallizeInstruction.invoke(PokemonBattle)`.
- Por qué: con `TERASTALLIZATION`, MSD pone el cristal (`play_tera`) en el acto, el aspecto de la tera a 1,5 s y quita el
  cristal a 3 s. La animación de la Teraesfera, que empezaba con el mismo evento, quedaba tapada.
- Cómo retrasa: `invoke` pone la tera en la cola de la batalla. Justo antes, `TeraDetector.beforeTera` pone en esa cola
  (`PokemonBattle.dispatch`, público) la animación, que devuelve un `WaitDispatch` de `transform_at_tick` ticks. MSD no se toca.
- Medido en un combate contra un Pokémon salvaje con 58 ticks: 2,9 s entre el inicio de la animación y el evento.
- `WaitDispatch` cuenta tiempo real, no ticks: si el servidor va lento, la espera no se alarga.
- `require = 0`: si Cobblemon cambia el método, la animación vuelve a empezar con `TERASTALLIZATION`, sin espera.

**Sexto mixin (movimientos Z): `mixin.ZPowerInstructionMixin`**
- Qué engancha: el principio (`HEAD`) de `com.cobblemon.mod.common.battles.interpreter.instructions.ZPowerInstruction.invoke(PokemonBattle)`.
- Por qué: igual que la tera. La instrucción pone en la cola de la batalla una acción que emite `ZPOWER_USED`; Mega Showdown
  (`CobbleEvents.zMovesUsed`) pone en ese momento el brillo y su efecto `mega_showdown:z_move`, que para la batalla 4 s. El
  ataque llega después, con el mensaje `move`. Aquí se encola delante la animación con su espera (`ZMoveDetector`).
- Si falla (`require = 0`): la animación empieza con el evento, a la vez que el aura.
- Tipo de los efectos: por el id del cristal que lleva el Pokémon (`ZCrystalTypes`), sin clases de MSD. Un cristal
  desconocido usa el tipo principal del Pokémon.
- En las respuestas de Showdown el movimiento Z es `gimmickID = "zmove"` (`ShowdownMoveset.Gimmick.Z_POWER`).
- Muñeca: MSD dibuja los aros Z con `HighOffHandRenderer` (brazo izquierdo); el Omniaro, con `HandRenderer` (derecho).
- Bailes: uno por tipo (`z_<tipo>`), dos propios de Pikachu (`z_pikanium`, `z_pikashunium`) y siete cristales que hacen el baile de su
  tipo y añaden un gesto después del impacto (Raichu de Alola, Snorlax, Incineroar, Primarina, Lycanroc, Mimikyu y los Tapu).
  Poses hechas a mano mirando los juegos. El campo `crystals` de los datos elige; un cristal exclusivo sin entrada usa su tipo.
- Efectos (`ZMoveEffects`, guion en `ZMoveRoutine`): destello con las muñecas cruzadas, aura dorada que crece y cintas hacia el
  Pokémon (`ZRibbons`, con `RenderType.debugQuads()`). Si hay gesto, la cámara vuelve al jugador (`CinematicCamera.comeBack`).

**Pulseras y codo (`WristAccessories`):** los tres dibujadores de MSD para la muñeca (`HandRenderer`, `HighOffHandRenderer` y
`LowOffHandRenderer`) colocan el objeto con `translateToHand`, que no conoce la flexión del codo de bendy-lib: con el codo doblado
se quedaba flotando. Se envuelve el dibujador registrado en Accessories y se aplica antes la flexión, alrededor del codo (4 px
bajo el hombro). La lista de ids está en esa clase: un activador de muñeca nuevo de MSD hay que añadirlo.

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
- Todo `/megaanim` es solo para operadores: la raíz lleva `requires(hasPermission(2))` en el cliente. Eso solo lo oculta;
  en `test`, que afecta a los demás, quien decide es el servidor. Los demás jugadores usan el menú (tecla K).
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
  - Durante la pausa, el cliente suma encima de la pose un **movimiento de espera** propio de cada accesorio
    (`HoldMotion`, elegido por el id de la animación). Aparece y desaparece en 6 ticks.
    - Pulseras, tobillera y animaciones de otros packs: rebote de 16 ticks, como la guardia de los juegos de pelea.
      Las rodillas se flexionan lo que baja el cuerpo, para que los pies no se hundan.
    - Gafas de Maxie: se las recoloca cada 56 ticks. Anillo de Lysandre: el puño tiembla en oleadas de 44.
    - Ancla de Archie: se mece cada 52. Amuleto de Diantha: respira cada 60. Tiara de Lisia: se contonea cada 32.
- `hold_loop_from_tick` (opcional, Fase 5): durante la pausa, repetir el tramo `hold_loop_from_tick..transform_at_tick`
  en vez de quedarse quieta (Lisia aletea en bucle).
  - Necesita `transform_at_tick` y debe ser menor que él.
  - Conviene que la pose de los dos extremos sea la misma, para que el bucle no salte.
- `activator_position` (opcional, Fase 5): `[derecha, arriba, delante]`, en bloques desde los pies del jugador. Indica
  dónde está el activador en la pose clave, y ahí se forma la esfera de luz. Cada valor va entre -3 y 3; si está mal,
  se avisa y se ignora el campo. Sin él, la esfera sale delante del pecho (`[0, 1.2, 0.25]`).
  - Valores del mod: calculados con los ángulos de cada pose clave del generador (hombro a 22 px, brazo de 12 px,
    cabeza de 24 a 32 px; 16 px = 1 bloque) y corregidos en el juego por el usuario:
    - brazalete y `default`, muñeca izq. en alto: `[-0.5, 1.82, 0]` (bajada desde 2.0, que quedaba sobre el puño);
    - anillo de Lysandre, mano izq. al frente: `[-0.37, 1.37, 0.6]`;
    - ancla de Archie y colgante de Diantha, pecho: `[0, 1.2, 0.22]` y `[0, 1.2, 0.4]` (delante de la mano);
    - gafas de Maxie, lado derecho: `[0.28, 1.68, 0.3]` (en el centro quedaba dentro de la cabeza);
    - tiara de Lisia, lazo arriba a la izq.: `[-0.15, 1.9, 0.12]` (bajada desde 2.05 y adelantada);
    - tobillera de Zinnia: `[0.12, 0.75, 0.32]`. En el juego la piedra queda a la altura de la cintura en la pose
      clave; 0.2 y 0.4 quedaban en el pie.
- `data/megaanim/activator_animations/default.json` (id `megaanim:default`) es la entrada por defecto; un pack de
  datos puede sustituirla con la misma ruta.
- Un archivo malo (JSON roto, sin `animation`, id inválido, duración fuera de rango) se salta con un aviso
  en el log; un ítem inexistente solo se ignora a sí mismo. Nunca provoca un crash.

### Varias animaciones por activador (`variants`, 1.3.0)
- `variants` (opcional): lista de animaciones con los mismos campos que la entrada, sin `activators`. La entrada es el
  número 1 y las variantes, del 2 en adelante.
- `AnimationDice.roll` saca un número al azar distinto del anterior. Se llama al lanzar la animación, no al elegir la
  entrada: en batalla la entrada se elige dos veces por mega (al confirmar y al ocurrir).
- El último número va por entrada y se guarda en el jugador con la Data Attachment API de Fabric
  (`megaanim:last_rolls`, persistente y `copyOnDeath`).

### Broma del 67 (`JokeDice`)
- Dado aparte de 100 caras para cualquier activador; con un 67 sale la entrada `megaanim:joke` (mega) o
  `megaanim:joke_tera`, `megaanim:joke_dynamax` o `megaanim:joke_z_move`. Se tira antes que `AnimationDice`, no recuerda la tirada y, si sale, el otro no gasta la suya.
  Comprobado con 20.000 tiradas de cada una: 182 y 210 bromas.
- El apartado del menú es el del activador equipado, no el de la broma: por eso `MegaAnimNetworking.broadcast` recibe el
  `AnimationGroup`.
- Mega (`SixSevenEffects`): el gesto se repite con `hold_loop_from_tick` hasta el cambio de forma. Los efectos siguen el
  tick de la animación, y el lanzamiento está después de la pausa, así que no necesitan saber cuándo se suelta.
- Tera (`TeraEffects` con el guion `SIX_SEVEN`): se lanza el «67» en vez de la esfera, que se queda en el cinturón. Vale
  igual para la Teraesfera y el Omniaro.
- Dinamax (`DynamaxEffects` con el guion `six_seven_dynamax`): la bola retira al Pokémon y se convierte en los números, que
  crecen con cada bote; se lanza el «67» gigante y se queda sobre el Pokémon mientras crece. Igual para la banda y el Omniaro.
- Movimientos Z (`ZMoveEffects` con el guion `six_seven_z_move`): lo mismo sin la bola, con el 6 del color del cristal. Los dos
  comparten `GiantSixSeven`.
- Sin sonido, por decisión del autor.

### Mecánicas y Omniaro (`mechanic`, 1.3.0)
- `mechanic` (opcional, por defecto `mega`): `mega`, `z_move`, `dynamax` o `tera` (enum `Mechanic`). Un valor
  desconocido salta el archivo con un aviso, para que no se reproduzca como mega por error.
- `AnimationSelector.select(activador, mecánica)` solo mira las entradas de esa mecánica; la entrada por defecto es
  `megaanim:default` para la mega y `megaanim:default_<id>` para las demás. Las cuatro tienen detector.
- Omniaro: MSD lo registra con `HandRenderer` (el de la Dynamax Band), que lo dibuja en la mano del brazo principal
  (`getMainArm`). Por eso `omni_ring_mega` lleva el aro en el brazo derecho (ancla `RIGHT_WRIST`) y gira con la
  izquierda. Con un jugador zurdo el aro sale en el izquierdo y la animación no se refleja (pendiente).
- La ruleta (`OmniDial`): ticks de cada clic por animación; el último elige la mecánica. En cada clic saltan chispas
  (`OmniDialEffect`) y el aro da un cuarto de vuelta alrededor del antebrazo (`OmniRingSpin`, a través de `WristAccessories`).
- `OmniRingSpin`: toma el dibujador que MSD registró en Accessories para `mega_showdown:omni_ring` (sin nombrar ninguna
  clase de MSD), lo envuelve y gira la PoseStack sobre el eje del brazo principal antes de llamarlo. Para que valga sin
  recargar recursos llama a `AccessoriesRendererRegistry.onReload()` (marcado como interno); si falla, el aro no gira.
- Tera con el Omniaro (`omni_ring_tera`): el aro no lleva esfera, así que tras la ruleta despliega un arco de luz y lanza
  una flecha de cristal (geometría propia, `RenderType.debugQuads()`). Usa el mismo guion que la Teraesfera
  (`TeraOrbPath`, con `arrow`) y la misma espera en la cola de la batalla.
- MSD no dibuja el Omniaro mientras el jugador sostiene en la mano un activador (pulsera, Aro Z, Dynamax Band u
  Omniaro): es su comportamiento normal.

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

### Chispas del momento clave (Fase 5.2)
- Partícula propia `megaanim:mega_spark` (`client.effects.MegaParticles`, `MegaSparkParticle`):
  - estrella de 4 fotogramas de 8×8 en blanco (`textures/particle/mega_spark_0..3.png`) que se encoge con la edad;
  - cada chispa se tiñe de rosa, violeta, celeste o dorado, brilla a oscuras (`LightTexture.FULL_BRIGHT`) y se
    desvanece en el último 40 % de su vida.
- **Se registra solo en el cliente** (`Registry.register` en `MegaAnimClient`, no en `MegaAnimMod`). Verificado en
  `fabric-registry-sync-v0` 5.0.21, `SimpleRegistryMixin.remap`:
  - Fabric marca `PARTICLE_TYPE` como `SYNCED` (`FabricRegistryInit`).
  - Si el servidor manda una entrada que el cliente no tiene, el cliente no puede entrar. Registrarla en el servidor
    echaría a los jugadores sin el mod, que hoy sí pueden entrar.
  - Una entrada que solo tiene el cliente (modo `REMOTE`) recibe un id nuevo detrás de los del servidor: "assuming
    client only registry entry". Como el servidor nunca manda esta partícula, no hace falta que la conozca.
- La esfera y el emblema están **hechos de puntos**, no de una textura pegada (lo pidió el usuario el 2026-12-10,
  tras probar una primera versión con textura).
  - `megaanim:mega_dot` (`MegaDotParticle`): punto de luz controlado. Su textura (`mega_dot.png`, CC0, generada por
    script) es una estrellita en rombo de 8×8 en blanco, que se tiñe; se parece a las chispas sin ser igual. Antes
    era un brillo redondo de 16×16, que al usuario no le gustó.
    - No se mueve solo: se crea con `ParticleEngine.createParticle` (que devuelve la partícula) y quien lo controla lo
      coloca cada tick (`place`) y le da color y tamaño (`look`).
    - Al despedirlo (`dismiss`) sale con una velocidad y se apaga. Si deja de recibir `place` 3 ticks, se apaga solo.
  - `OrbEffect` (más densa desde el 2026-12-10, el usuario la veía simple al lado de la de MSD):
    - Capa exterior de 64 puntos (espiral de Fibonacci, radio 0,2) que gira despacio y cambia de color.
    - Capa interior de 24 puntos más claros (radio 0,11) que gira al revés.
    - Núcleo blanco que late, y dos anillos inclinados de 18 puntos (rosa y celeste, radio 0,34) que giran rápido en
      sentidos opuestos; aparecen cuando la esfera está a medio formar.
    - Crece en 16 ticks y late. Al estallar, el núcleo da un destello (0,45) y todos los puntos salen hacia fuera.
  - `OrbRaysEffect`: rayos desde que se forma la esfera hasta que estalla (también se ven en `/megaanim test`).
    Uno nuevo cada 3 ticks, como mucho 6 a la vez. Cada rayo es una fila de 8 puntos, blanca junto a la esfera y del
    color del rayo en la punta, de 0,55 a 1 bloque. Se estira en 3 ticks, brilla 3 y se recoge apagándose en 5.
  - `ShockwaveEffect`: al estallar, dos anillos de 40 puntos (uno horizontal rosa y otro vertical celeste, de cara al
    frente del jugador) se abren de 0,2 a 2,2 bloques en 12 ticks, apagándose.
  - `SpiralEffect`: dos espirales de 44 puntos cada una, una rosa y otra celeste (el vínculo entre entrenador y
    Pokémon), desfasadas media vuelta.
    - Suben 2,25 vueltas desde los pies (radio 0,85) hasta el centro del emblema (radio 0,1) en 22 ticks, dibujándose
      como un trazo cuya punta se ve más grande.
    - La punta de cada espiral suelta 2 chispas por tick mientras sube: deja estela.
    - Se quedan 6 ticks y se apagan subiendo.
  - `EmblemEffect`: piedra de puntos encima del jugador (13 × 13, separados 0,06 bloques).
    - **Diseño propio** inspirado en la idea de las megapiedras de MSD (esfera con dos colores enroscados), sin
      copiar ninguna textura. Por la regla de assets, **no** es el símbolo oficial de la Mega Evolución, que es de TPC.
      Decisiones del usuario del 2026-12-10.
    - Forma calculada (`buildShape`): borde dorado y, dentro, rosa y celeste separados por una S de yin-yang girada
      -45°, con un brillo blanco arriba a la izquierda.
    - Antes era una gota con una hélice; el usuario pidió rediseñarla.
    - Los puntos salen del punto donde se juntan las espirales y se abren hasta su sitio en 10 ticks, cada uno con
      un retraso de 0 a 5 ticks.
    - El dibujo mira siempre a la cámara de quien lo ve (`Camera.getYRot`), sube despacio y se apaga en los últimos
      12 de sus 52 ticks.
  - `FinaleEffect`: la onda expansiva y las espirales a la vez y, cuando las espirales llegan arriba, el emblema.
  - `MegaColors`: la paleta común (rosa, violeta, celeste, dorado).
- Cuándo salen (`client.effects.MegaKeyMomentEffects`):
  - **Esfera:** se forma 8 ticks antes del tick clave en la posición del activador (`activator_position`, que el
    servidor manda en `PlayAnimationPayload`). Se coloca según hacia dónde mira el cuerpo (`yBodyRot`).
  - **Carga:** mientras la animación se mantiene en el momento clave, 2 chispas por tick salen de una esfera de
    0,9 bloques alrededor de la esfera de luz y van hacia ella.
  - **Final:** al llegar `ReleaseHoldPayload` (el Pokémon cambió de forma), la esfera estalla: sus puntos salen hacia
    fuera, más 40 chispas en círculo, 14 hacia arriba y la onda expansiva. Suben las dos espirales y, arriba, a 2,65 bloques de los pies,
    se forma el emblema. Sin pausa (`/megaanim test`), el final llega en el tick clave.
  - Quien llega durante la pausa ve la esfera y el final; quien llega después del tick clave, nada.
  - Se cancela si la animación se corta o el jugador deja de estar cargado: la esfera se apaga, sin final.
  - Con las chispas desactivadas en los ajustes no sale nada.
- Las chispas se crean con `ClientLevel.addParticle`, que respeta el ajuste de partículas del jugador. Los puntos de
  la esfera y del emblema son de tipo "siempre visible" (`FabricParticleTypes.simple(true)`), porque si faltaran
  algunos la forma no se entendería.
- Sin sonido propio: suena el `mega_showdown:mega` de MSD en el cambio de forma.

### Ajustes con owo-lib (Fase 5.3)
Verificado en las fuentes de owo-lib 0.12.15.4+1.21 (`ConfigAP`, `ConfigWrapper`, `Option`, `ConfigScreen`):
- `client.config.MegaAnimConfigModel` lleva `@Config(name = "megaanim-client", wrapperName = "MegaAnimConfig")` y
  `@Modmenu(modId = "megaanim")`.
  - `MegaAnimConfig` está **escrita a mano**: extiende `ConfigWrapper<MegaAnimConfigModel>` y toma cada opción con
    `optionForKey(new Option.Key("campo"))`, igual que la clase que genera el procesador `ConfigAP` de owo.
  - Se probó primero con el procesador (`clientAnnotationProcessor`). Gradle compilaba bien, pero la extensión de
    Java de VS Code no lo ejecuta y marcaba `MegaAnimConfig` como inexistente. Escrita a mano no hay procesador
    que configurar.
  - Si se añade un campo al modelo, hay que añadir su `Option` en `MegaAnimConfig`.
  - `Option.observe` funciona siempre. `@Hook` solo hace que el procesador genere `subscribeToX`.
  - Archivo: `config/megaanim-client.json5`. `saveOnModification` (por defecto `true`) guarda en cada cambio.
  - (Desde las victorias y derrotas la registra `MegaAnimConfig`, no `@Modmenu`.) `@Modmenu` registra la pantalla en `ConfigScreenProviders`. owo se la da a Mod Menu si está, y
    `/megaanim config` la abre con `ConfigScreenProviders.get("megaanim")`.
    - El chat se cierra justo después de ejecutar el comando (`ChatScreen.keyPressed`: `handleChatInput` y luego
      `setScreen(null)`), así que la pantalla no puede abrirse dentro del comando.
    - Primero se abría con `Minecraft.tell`, como hace el `/owo-config` de owo, pero en el juego no se abría.
    - Ahora `SettingsScreenOpener` comprueba en cada tick si el chat ya no está (espera como mucho 20 ticks) y
      entonces abre la pantalla.
  - Claves de idioma: `text.config.megaanim-client.title`, `.option.<campo>` y `.option.<campo>.tooltip`.
  - Opción de lista `cameraShot` (enum `CameraShot`): owo la muestra como un botón que cambia de valor
    (`ConfigEnumButton`). Su texto sale de `.option.cameraShot.value.<valor en minúsculas>` (verificado en
    `ConfigEnumButton.updateMessage`); el comando `/megaanim estado` usa las mismas claves.
  - Los nombres de las tomas en los comandos son `megaanim.command.name.shot.<toma>` (`CommandNames.shots`).
- Apartados del menú: `@Nest` + `@Expanded` por cada `AnimationGroup` (mega, tera, Dinamax, movimientos Z, Omniaro).
  - Claves: `.category.<apartado>` (y `.tooltip`), `.option.<apartado>.<campo>`; los valores de `GroupShot` usan
    `.enum.groupShot.<valor>`, que `ConfigEnumButton` busca si no hay clave propia de la opción.
  - Los archivos de antes, sin apartados, siguen valiendo: lo que falta toma su valor por defecto (probado).
  - El apartado lo decide el servidor con los datos (`AnimationGroup.of`) y lo manda en `AnimationGroupPayload`, justo
    antes de `PlayAnimationPayload`. Con un servidor anterior, el cliente lo deduce del nombre de la animación.
  - Mecánica nueva: un valor en `AnimationGroup`, su campo en el modelo, su `Group` en `MegaAnimConfig` (y en
    `onSwitched`), su caso en `ClientSettings.options` y sus textos.
- owo-lib solo trae inglés para sus propios textos (activado, buscar, listo...). Se traducen en nuestros archivos de
  idioma (`text.owo.config.*`); también se ven en los menús de owo de otros mods. Los botones de abajo son estrechos:
  textos de unas seis letras como mucho.
- `ClientSettings` es la única clase que usa la config: el resto del mod no ve owo.
- Al apagar animaciones o cámara, desde el comando o desde la pantalla, `onSwitched` avisa y `MegaAnimClient`
  corta lo que esté en marcha. Las chispas se comprueban al crearlas.
- El archivo viejo `config/megaanim-client.json` (antes de owo) ya no se lee; el mod aún no está publicado.
- Mod Menu 11.0.5 (`com.terraformersmc:modmenu`, maven.terraformersmc.com, MIT): `minecraft >= 1.21-beta.2`.
  Solo como `modLocalRuntime` y en `suggests`.

### Victorias y derrotas entre jugadores (`battleend`)
Verificado con `javap` en Cobblemon 1.8.4 y en el juego, con una batalla real entre dos jugadores (el rival, un
`FakePlayer` de Fabric registrado en la lista de jugadores):
- `CobblemonEvents.BATTLE_VICTORY` (`BattleVictoryEvent`: `getWinners`, `getLosers`) llega también con rendiciones. En un
  empate no hay aviso. Con salvajes también llega: se filtra exigiendo un `PlayerBattleActor` en cada bando.
- `BattleEndDetector` espera 20 ticks, reproduce y vigila: corta (`StopAnimationPayload`) si el jugador se mueve más de
  0,6 bloques, recibe daño, muere o entra en otra batalla, y al acabar el tiempo (una personalizada puede ser un bucle).
- La elección es de cada cliente, pero elige el servidor para que todos vean la misma: `BattleEndChoicePayload`, al
  entrar y al cambiarla. Quien no la manda usa «al azar».
- Personalizadas: el JSON va comprimido con gzip (`CustomAnimationFile`). Un paquete del cliente admite 32 767 bytes, de
  ahí el tope de 30 000. Nadie se fía del archivo: tamaño limitado también al descomprimir, tiene que ser un objeto JSON y
  playerAnimator tiene que sacar de él una animación. Con un archivo malo, playerAnimator deja un error en el log; es
  normal. Se reenvía a los demás con `CustomAnimationPayload`, justo antes de `PlayAnimationPayload`.
- `AnimationCodecs.deserialize("json", ...)` lee Blockbench/GeckoLib y Emotecraft.
- Lo que se oculta (`BattleEndVisibility`): el objeto de la mano siempre, y los accesorios solo en las personalizadas. Las
  capas se saltan en el bucle de `LivingEntityRenderer.render` con `@WrapWithCondition` (`LivingEntityRendererMixin`), sin
  tocar Accessories. Probado con un JSON en formato de Emotecraft: se oculta todo y vuelve al acabar.
- Catálogo en código (`BattleEndAnimations`) y no en datos: el menú lo necesita sin estar en un mundo.
- Menú: `MegaAnimConfigScreen` extiende `ConfigScreen` y cambia dos filas con `extraFactories`. Por eso el modelo ya no
  lleva `@Modmenu`: registraría la pantalla normal, y registrar dos da error. `BattleEndScreen` no pausa el juego, porque
  en pausa las animaciones no avanzan, y guarda al cerrarse.

### Administración desde el servidor (`admin`, `/megaadmin`)

- **Raíz propia:** el servidor no puede registrar `/megaanim` (ver «Un solo comando»). Los nombres se leen
  de los archivos de idioma (`megaanim.admin.name.*`, `AdminCommandNames`), que el servidor abre del propio jar. Cada uno se
  ofrece según el idioma del cliente (`ServerPlayer.clientInformation().language()`); en la consola, todos. El árbol de comandos
  se manda al entrar, así que al cambiar de idioma hay que volver a entrar.
- **Ajustes:** el cliente manda lo que tiene apagado al entrar y al cambiarlo (`SettingsReportPayload`); el servidor se lo cambia
  con `ChangeSettingsPayload`. Se guarda en la config del cliente, como si lo hiciera el jugador.
- **Restricciones:** por UUID, en `data/megaanim_restrictions.dat` del mundo (`SavedData`). Las animaciones las corta el servidor
  en `MegaAnimNetworking`; la cámara y los efectos, el cliente (`ServerControl`), sin tocar lo guardado. Un cliente modificado
  podría saltarse estas dos, que solo afectan a lo que él ve.
- El dueño de un mundo en LAN no se puede restringir: jugando solo no tendría el comando para quitárselo.
- La pantalla de owo guarda al cerrarse lo que marcan sus botones, así que hay que ponerla al día si el servidor cambia algo
  con ella abierta (`MegaAnimConfigScreen.refreshOpen`).
- **Probado** con un servidor dedicado y dos clientes (uno operador), con reinicio del servidor, y en un mundo en LAN.

### Servidor dedicado de pruebas (Fase 5.4)
- `runServer` usa la carpeta `run` (la misma que `runClient`), con `eula=true` (aceptada por el usuario el
  2026-12-10) y `online-mode=false` para que entren los clientes de desarrollo sin cuenta.
- **El Showdown de Cobblemon se caía** en `runServer`: `NoClassDefFoundError: com/ibm/icu/text/DateFormat` desde
  GraalJS (`js-22.3.0`, `JSContextOptions`). Sin Showdown el servidor no llegaba a cargar el mundo.
  - ICU4J es una librería de Minecraft **solo de cliente** (`mojang_minecraft_info.json`: `com.ibm.icu:icu4j:73.2`).
  - Loom la quita del classpath de `runServer` aunque se declare (`localRuntime`) o llegue como dependencia de
    GraalJS: no aparece en `build/loom-cache/argFiles/runServer`.
  - `-Dfabric.debug.disableClassPathIsolation=true` **no** lo arregla (el jar no está en el classpath).
  - Arreglo: configuración propia `serverDevRuntime` con `icu4j:73.2`, añadida a mano solo a la tarea `runServer`
    (`tasks.named("runServer") { classpath(...) }`). No se publica ni va en el jar del mod.
  - En un servidor real esto no es cosa nuestra: depende de cómo empaquete Cobblemon sus librerías.
- Resultado (2026-12-10): el servidor carga el mundo (`Done`), Showdown arranca, salen `Cobblemon Mega Animations
  cargado`, `Animaciones por activador cargadas: 8` y el aviso de `MixinCheck`, y no hay errores de clases de cliente
  de `megaanim`. Los avisos `Error loading class: net/minecraft/client/...` son de mixins de Cobblemon y owo, no
  nuestros.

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
