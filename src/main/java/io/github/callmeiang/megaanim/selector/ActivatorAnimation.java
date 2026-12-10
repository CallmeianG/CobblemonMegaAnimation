package io.github.callmeiang.megaanim.selector;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Una asignación "activadores → animación", leída de un archivo de {@code data/<ns>/activator_animations/}.
 *
 * @param id            id del archivo (p. ej. {@code megaanim:bracelets}); sirve para ordenar y para los logs
 * @param items         ítems concretos que usan esta animación
 * @param tags          tags de ítems que usan esta animación
 * @param animation     id de la animación de playerAnimator ({@code <modid>:<name>})
 * @param durationTicks duración de la animación en ticks; el servidor la usa para avisar a quien llega tarde
 */
public record ActivatorAnimation(ResourceLocation id, List<ResourceLocation> items, List<TagKey<Item>> tags,
								 ResourceLocation animation, int durationTicks) {
}
