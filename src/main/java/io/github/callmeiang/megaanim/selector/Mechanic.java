package io.github.callmeiang.megaanim.selector;

import java.util.Optional;

/**
 * Mecánica de combate a la que pertenece una animación ({@code "mechanic"} en {@code activator_animations}).
 *
 * <p>Un mismo activador puede tener una animación por mecánica: el Omniaro sirve para todas. Hoy solo la mega y la
 * tera tienen detector; las demás ya se pueden escribir en los datos, pero no se reproducen hasta que un detector las pida con
 * {@link AnimationSelector#select(net.minecraft.world.item.ItemStack, Mechanic)}.</p>
 *
 * <p>Para añadir una: un detector que llame al selector con ella, y sus archivos de datos con
 * {@code "mechanic": "<id>"}. Para que tenga su apartado en el menú, ver {@link AnimationGroup}.</p>
 */
public enum Mechanic {
	/** Megaevolución. */
	MEGA("mega"),
	/** Movimientos Z (sin detector todavía). */
	Z_MOVE("z_move"),
	/** Dinamax y Gigamax (sin detector todavía). */
	DYNAMAX("dynamax"),
	/** Teracristalización. */
	TERA("tera");

	private final String id;

	Mechanic(String id) {
		this.id = id;
	}

	/** Nombre en los archivos de datos. */
	public String id() {
		return id;
	}

	/** @return la mecánica con ese nombre, o vacío si no existe */
	public static Optional<Mechanic> byId(String id) {
		for (Mechanic mechanic : values()) {
			if (mechanic.id.equals(id)) {
				return Optional.of(mechanic);
			}
		}
		return Optional.empty();
	}

	/** Los nombres válidos, para los avisos del log. */
	static String validIds() {
		StringBuilder ids = new StringBuilder();
		for (Mechanic mechanic : values()) {
			ids.append(ids.isEmpty() ? "" : ", ").append(mechanic.id);
		}
		return ids.toString();
	}
}
