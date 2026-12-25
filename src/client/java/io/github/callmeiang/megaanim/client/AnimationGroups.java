package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** De qué apartado del menú es la última animación de cada jugador. */
public final class AnimationGroups {

	/** Lo que avisó el servidor para la animación que está a punto de llegar. */
	private static final Map<UUID, AnimationGroup> ANNOUNCED = new HashMap<>();
	private static final Map<UUID, AnimationGroup> CURRENT = new HashMap<>();

	private AnimationGroups() {
	}

	public static void register() {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ANNOUNCED.clear();
			CURRENT.clear();
		});
	}

	public static void announced(UUID player, String group) {
		ANNOUNCED.put(player, AnimationGroup.byId(group));
	}

	/** Llega la animación. @return su apartado; si el servidor no lo dijo, se deduce del nombre */
	public static AnimationGroup arrived(UUID player, ResourceLocation animation) {
		AnimationGroup announced = ANNOUNCED.remove(player);
		AnimationGroup group = announced != null ? announced : AnimationGroup.guess(animation);
		CURRENT.put(player, group);
		return group;
	}

	public static AnimationGroup of(UUID player) {
		return CURRENT.getOrDefault(player, AnimationGroup.OTHER);
	}
}
