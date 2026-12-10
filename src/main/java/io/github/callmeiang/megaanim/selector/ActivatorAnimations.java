package io.github.callmeiang.megaanim.selector;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Resultado de la última carga de {@code activator_animations}.
 *
 * <p>Es una instantánea inmutable guardada en una referencia {@code volatile}: al recargar se sustituye
 * entera, así que quien la lea nunca ve una carga a medias.</p>
 */
public final class ActivatorAnimations {

	/** Id del archivo que hace de entrada por defecto. */
	public static final ResourceLocation DEFAULT_ID =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "default");

	/**
	 * @param all          todas las entradas válidas, ordenadas por id
	 * @param byItem       ítem exacto → entrada (la primera por orden de id)
	 * @param defaultEntry entrada por defecto, o {@code null} si no existe
	 */
	record Snapshot(List<ActivatorAnimation> all, Map<ResourceLocation, ActivatorAnimation> byItem,
					ActivatorAnimation defaultEntry) {
		static final Snapshot EMPTY = new Snapshot(List.of(), Map.of(), null);
	}

	private static volatile Snapshot current = Snapshot.EMPTY;

	private ActivatorAnimations() {
	}

	/** Sustituye la instantánea. {@code entries} debe venir ya ordenada por id. */
	static void publish(List<ActivatorAnimation> entries) {
		Map<ResourceLocation, ActivatorAnimation> byItem = new HashMap<>();
		ActivatorAnimation defaultEntry = null;
		for (ActivatorAnimation entry : entries) {
			if (entry.id().equals(DEFAULT_ID)) {
				defaultEntry = entry;
			}
			for (ResourceLocation item : entry.items()) {
				ActivatorAnimation previous = byItem.putIfAbsent(item, entry);
				if (previous != null) {
					MegaAnimMod.LOGGER.warn("El ítem {} está en {} y en {}; se usa {}.",
							item, previous.id(), entry.id(), previous.id());
				}
			}
		}
		current = new Snapshot(List.copyOf(entries), Map.copyOf(byItem), defaultEntry);
	}

	static Snapshot snapshot() {
		return current;
	}

	/** Primera entrada (por orden de id) que usa esta animación, para saber su duración. */
	public static Optional<ActivatorAnimation> findByAnimation(ResourceLocation animation) {
		return current.all().stream().filter(entry -> entry.animation().equals(animation)).findFirst();
	}
}
