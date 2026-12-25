package io.github.callmeiang.megaanim.selector;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Resultado de la última carga de {@code activator_animations}.
 *
 * <p>Es una instantánea inmutable guardada en una referencia {@code volatile}: al recargar se sustituye
 * entera, así que quien la lea nunca ve una carga a medias.</p>
 */
public final class ActivatorAnimations {

	/** Id del archivo que hace de entrada por defecto de la mega. */
	public static final ResourceLocation DEFAULT_ID =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "default");

	/** Entrada por defecto de cada mecánica: {@code megaanim:default} para la mega, {@code megaanim:default_<id>} para el resto. */
	public static ResourceLocation defaultId(Mechanic mechanic) {
		return mechanic == Mechanic.MEGA ? DEFAULT_ID
				: ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "default_" + mechanic.id());
	}

	/** Animación de broma de cada mecánica: {@code megaanim:joke} para la mega, {@code megaanim:joke_<id>} para el resto. */
	public static ResourceLocation jokeId(Mechanic mechanic) {
		return ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID,
				mechanic == Mechanic.MEGA ? "joke" : "joke_" + mechanic.id());
	}

	/** @return la entrada de la broma de esa mecánica, si los datos la tienen; la lanza {@link JokeDice} */
	static Optional<ActivatorAnimation> joke(Mechanic mechanic) {
		ResourceLocation id = jokeId(mechanic);
		return current.all().stream().filter(entry -> entry.id().equals(id) && entry.mechanic() == mechanic).findFirst();
	}

	/** Un ítem dentro de una mecánica: el mismo ítem puede tener una animación en cada una. */
	record ItemKey(Mechanic mechanic, ResourceLocation item) {
	}

	/**
	 * @param all          todas las entradas válidas, ordenadas por id
	 * @param byItem   mecánica e ítem exacto → entrada (la primera por orden de id)
	 * @param defaults entrada por defecto de cada mecánica que la tenga
	 */
	record Snapshot(List<ActivatorAnimation> all, Map<ItemKey, ActivatorAnimation> byItem,
					Map<Mechanic, ActivatorAnimation> defaults) {
		static final Snapshot EMPTY = new Snapshot(List.of(), Map.of(), Map.of());
	}

	private static volatile Snapshot current = Snapshot.EMPTY;

	private ActivatorAnimations() {
	}

	/** Sustituye la instantánea. {@code entries} debe venir ya ordenada por id. */
	static void publish(List<ActivatorAnimation> entries) {
		Map<ItemKey, ActivatorAnimation> byItem = new HashMap<>();
		Map<Mechanic, ActivatorAnimation> defaults = new EnumMap<>(Mechanic.class);
		for (ActivatorAnimation entry : entries) {
			if (entry.id().equals(defaultId(entry.mechanic()))) {
				defaults.put(entry.mechanic(), entry);
			}
			for (ResourceLocation item : entry.items()) {
				ActivatorAnimation previous = byItem.putIfAbsent(new ItemKey(entry.mechanic(), item), entry);
				if (previous != null) {
					MegaAnimMod.LOGGER.warn("El ítem {} está en {} y en {} para la misma mecánica ({}); se usa {}.",
							item, previous.id(), entry.id(), entry.mechanic().id(), previous.id());
				}
			}
		}
		current = new Snapshot(List.copyOf(entries), Map.copyOf(byItem), Map.copyOf(defaults));
	}

	static Snapshot snapshot() {
		return current;
	}

	/** Primera entrada o variante (por orden de id) que usa esta animación, para saber su duración. */
	public static Optional<ActivatorAnimation> findByAnimation(ResourceLocation animation) {
		return current.all().stream()
				.flatMap(entry -> Stream.concat(Stream.of(entry), entry.variants().stream()))
				.filter(entry -> entry.animation().equals(animation)).findFirst();
	}
}
