package io.github.callmeiang.megaanim.selector;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import net.minecraft.resources.ResourceLocation;


/**
 * Apartado del menú de ajustes al que pertenece una animación. Cada jugador ajusta cada uno por separado.
 *
 * <p>El Omniaro va aparte, sea cual sea la mecánica. Para una mecánica nueva: añade aquí su valor, con el mismo id que
 * en {@link Mechanic}, y su apartado en {@code MegaAnimConfigModel}. Hasta entonces solo le afectan los ajustes
 * generales ({@link #OTHER}).</p>
 */
public enum AnimationGroup {
	MEGA("mega"),
	TERA("tera"),
	DYNAMAX("dynamax"),
	Z_MOVE("z_move"),
	OMNI_RING("omni_ring"),
	/** Victorias y derrotas entre jugadores; no es una {@link Mechanic}: no depende de ningún activador. */
	BATTLE_END("battle_end"),
	OTHER("other");

	private static final ResourceLocation OMNI_RING_ITEM = ResourceLocation.fromNamespaceAndPath("mega_showdown", "omni_ring");

	private final String id;

	AnimationGroup(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	/** @return el apartado con ese id, u {@link #OTHER} si esta versión no lo conoce */
	public static AnimationGroup byId(String id) {
		for (AnimationGroup group : values()) {
			if (group.id.equals(id)) {
				return group;
			}
		}
		return OTHER;
	}

	/** En el servidor: según los datos cargados, así que también vale para las animaciones de otros packs. */
	public static AnimationGroup of(ResourceLocation animation) {
		return ActivatorAnimations.snapshot().all().stream()
				.filter(entry -> entry.options().anyMatch(option -> option.animation().equals(animation)))
				.findFirst()
				.map(AnimationGroup::of)
				.orElseGet(() -> guess(animation));
	}

	/** Apartado de la entrada del activador equipado: el de su animación y también el de la broma que la sustituya. */
	public static AnimationGroup of(ActivatorAnimation entry) {
		return usesOmniRing(entry) ? OMNI_RING : byId(entry.mechanic().id());
	}

	/** Sin datos (un servidor con una versión anterior, o una animación que no usa ningún activador): por el nombre. */
	public static AnimationGroup guess(ResourceLocation animation) {
		if (CustomAnimationFile.outcomeOf(animation).isPresent()) {
			return BATTLE_END;
		}
		if (animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			if (animation.getPath().startsWith("omni_ring")) {
				return OMNI_RING;
			}
			if (animation.getPath().startsWith("tera_")) {
				return TERA;
			}
			if (animation.getPath().startsWith("dynamax_")) {
				return DYNAMAX;
			}
			if (animation.getPath().startsWith("z_")) {
				return Z_MOVE;
			}
		}
		return MEGA;
	}

	private static boolean usesOmniRing(ActivatorAnimation entry) {
		return entry.items().contains(OMNI_RING_ITEM)
				|| entry.tags().stream().anyMatch(tag -> tag.location().equals(OMNI_RING_ITEM));
	}
}
