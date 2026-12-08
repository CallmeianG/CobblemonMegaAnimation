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
  - §1.4: sus assets son CC BY-NC-SA 4.0. No usaremos ninguno.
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
> esos tags, conviene admitir también tags además de ítems concretos. Lo decidiremos en la Fase 4.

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
