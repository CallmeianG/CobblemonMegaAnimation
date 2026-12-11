package io.github.callmeiang.megaanim.selector;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Una asignación "activadores → animación", leída de un archivo de {@code data/<ns>/activator_animations/}.
 *
 * @param id              id del archivo (p. ej. {@code megaanim:bracelets}); sirve para ordenar y para los logs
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
 */
public record ActivatorAnimation(ResourceLocation id, List<ResourceLocation> items, List<TagKey<Item>> tags,
								 ResourceLocation animation, int durationTicks, OptionalInt transformAtTick,
								 OptionalInt holdLoopFromTick, Optional<Vec3> activatorPosition) {
}
