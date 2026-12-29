package io.github.callmeiang.megaanim.selector;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Una asignación "activadores → animación", leída de un archivo de {@code data/<ns>/activator_animations/}.
 *
 * @param id              id del archivo (p. ej. {@code megaanim:bracelets}); sirve para ordenar y para los logs
 * @param mechanic        mecánica en la que se reproduce (por defecto, la mega)
 * @param items           ítems concretos que usan esta animación
 * @param tags            tags de ítems que usan esta animación
 * @param animation       id de la animación de playerAnimator ({@code <modid>:<name>})
 * @param durationTicks   duración de la animación en ticks; el servidor la usa para avisar a quien llega tarde
 * @param transformAtTick tick del momento clave de la animación, que debe coincidir con el cambio de forma del
 *                        Pokémon; vacío si el archivo no lo indica (la animación se reproduce seguida)
 * @param holdLoopFromTick durante la pausa en {@code transformAtTick}, repetir el tramo desde este tick en vez de
 *                         quedarse quieta; vacío = quedarse en la pose (con el tambaleo)
 * @param activatorPosition dónde está el activador en la pose clave, en bloques respecto a los pies del jugador:
 *                          x = a su derecha, y = hacia arriba, z = hacia delante. Ahí se forma la esfera de luz;
 *                          vacío = delante del pecho
 * @param variants          otras animaciones para los mismos activadores; si hay, {@link AnimationDice} elige entre esta
 *                          (el número 1) y ellas (del 2 en adelante). Las variantes no tienen variantes
 * @param crystals          movimientos Z: animación de cada cristal, por su id o por el tipo ({@link #forCrystal})
 */
public record ActivatorAnimation(ResourceLocation id, Mechanic mechanic, List<ResourceLocation> items, List<TagKey<Item>> tags,
								 ResourceLocation animation, int durationTicks, OptionalInt transformAtTick,
								 OptionalInt holdLoopFromTick, Optional<Vec3> activatorPosition,
								 List<ActivatorAnimation> variants, Map<String, ActivatorAnimation> crystals) {

	/** @return la animación de ese cristal; si no tiene, la de su tipo; y si tampoco, esta misma entrada */
	public ActivatorAnimation forCrystal(ResourceLocation crystal, String type) {
		ActivatorAnimation own = crystals.get(crystal.toString());
		return own != null ? own : crystals.getOrDefault(type, this);
	}

	/** Esta entrada y todas las animaciones que cuelgan de ella. */
	Stream<ActivatorAnimation> options() {
		return Stream.of(Stream.of(this), variants.stream(), crystals.values().stream()).flatMap(Function.identity());
	}
}
