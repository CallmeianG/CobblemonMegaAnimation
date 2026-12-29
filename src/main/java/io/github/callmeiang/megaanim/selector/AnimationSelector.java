package io.github.callmeiang.megaanim.selector;

import io.github.callmeiang.megaanim.MegaAnimAnimations;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Elige la animación que corresponde al activador equipado.
 *
 * <p>Solo busca la entrada: si tiene variantes, la que toca la decide {@link AnimationDice} al lanzarla.</p>
 *
 * <p>Cada mecánica busca solo entre sus entradas. Prioridad: ítem exacto, luego tag (el primer archivo por orden de id), luego la entrada por defecto,
 * y, en la mega, por último una de respaldo fija en código.</p>
 */
public final class AnimationSelector {

	/** Respaldo si el pack de datos no tiene {@code default.json}; mismos valores que el {@code default.json} del mod. */
	private static final ActivatorAnimation FALLBACK = new ActivatorAnimation(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "fallback"), Mechanic.MEGA,
			List.of(), List.of(),
			MegaAnimAnimations.MEGA_BRACELET, 60, OptionalInt.of(27), OptionalInt.empty(),
			Optional.of(new Vec3(-0.45, 1.78, -0.03)), List.of(), Map.of());

	private static final AtomicBoolean FALLBACK_WARNED = new AtomicBoolean();

	private AnimationSelector() {
	}

	/** Animación de megaevolución para el activador equipado; nunca vacía (como último recurso, la de respaldo). */
	public static ActivatorAnimation select(ItemStack activator) {
		Optional<ActivatorAnimation> chosen = select(activator, Mechanic.MEGA);
		if (chosen.isPresent()) {
			return chosen.get();
		}
		if (FALLBACK_WARNED.compareAndSet(false, true)) {
			MegaAnimMod.LOGGER.warn("No hay {}; se usa la animación de respaldo {}.",
					ActivatorAnimations.DEFAULT_ID, FALLBACK.animation());
		}
		return FALLBACK;
	}

	/**
	 * Animación de una mecánica para el activador equipado. Solo mira las entradas de esa mecánica.
	 *
	 * @return la entrada, o vacío si ni el activador ni la entrada por defecto de la mecánica tienen animación
	 */
	public static Optional<ActivatorAnimation> select(ItemStack activator, Mechanic mechanic) {
		ActivatorAnimations.Snapshot snapshot = ActivatorAnimations.snapshot();

		if (!activator.isEmpty()) {
			ActivatorAnimation exact = snapshot.byItem().get(
					new ActivatorAnimations.ItemKey(mechanic, BuiltInRegistries.ITEM.getKey(activator.getItem())));
			if (exact != null) {
				return Optional.of(exact);
			}
			for (ActivatorAnimation entry : snapshot.all()) {
				if (entry.mechanic() != mechanic) {
					continue;
				}
				for (TagKey<Item> tag : entry.tags()) {
					if (activator.is(tag)) {
						return Optional.of(entry);
					}
				}
			}
		}
		return Optional.ofNullable(snapshot.defaults().get(mechanic));
	}
}
