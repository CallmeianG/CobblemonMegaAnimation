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
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Elige la animación que corresponde al activador equipado.
 *
 * <p>Prioridad: ítem exacto, luego tag (el primer archivo por orden de id), luego la entrada por defecto,
 * y por último una de respaldo fija en código.</p>
 */
public final class AnimationSelector {

	/** Respaldo si el pack de datos no tiene {@code default.json}; mismos valores que el {@code default.json} del mod. */
	private static final ActivatorAnimation FALLBACK = new ActivatorAnimation(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "fallback"),
			List.of(), List.of(),
			MegaAnimAnimations.MEGA_BRACELET, 60, OptionalInt.of(27), OptionalInt.empty(),
			Optional.of(new Vec3(-0.5, 1.82, 0.0)));

	private static final AtomicBoolean FALLBACK_WARNED = new AtomicBoolean();

	private AnimationSelector() {
	}

	public static ActivatorAnimation select(ItemStack activator) {
		ActivatorAnimations.Snapshot snapshot = ActivatorAnimations.snapshot();

		if (!activator.isEmpty()) {
			ActivatorAnimation exact = snapshot.byItem().get(BuiltInRegistries.ITEM.getKey(activator.getItem()));
			if (exact != null) {
				return exact;
			}
			for (ActivatorAnimation entry : snapshot.all()) {
				for (TagKey<Item> tag : entry.tags()) {
					if (activator.is(tag)) {
						return entry;
					}
				}
			}
		}

		if (snapshot.defaultEntry() != null) {
			return snapshot.defaultEntry();
		}
		if (FALLBACK_WARNED.compareAndSet(false, true)) {
			MegaAnimMod.LOGGER.warn("No hay {}; se usa la animación de respaldo {}.",
					ActivatorAnimations.DEFAULT_ID, FALLBACK.animation());
		}
		return FALLBACK;
	}
}
