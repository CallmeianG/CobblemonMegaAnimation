package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.resources.ResourceLocation;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Envuelve los dibujadores que Mega Showdown registró en Accessories para sus activadores, para que la animación
 * interactúe con el objeto (el aro del Omniaro gira, la Teraesfera pasa a la mano...).
 *
 * <p>No toca el código de Mega Showdown ni nombra sus clases: toma el dibujador ya registrado para el id del ítem y
 * lo pone dentro del nuestro, que decide cuándo llamarlo y con qué transformación.</p>
 *
 * <p>Parte frágil: para que el cambio valga sin recargar los recursos, llama a
 * {@link AccessoriesRendererRegistry#onReload()}, que Accessories marca como interno. Si algo falla, los objetos se
 * dibujan como siempre.</p>
 */
public final class AccessoryRenderHooks {

	/** Ítem → cómo envolver su dibujador; se quita al envolverlo. */
	private static final Map<ResourceLocation, UnaryOperator<AccessoryRenderer>> PENDING = new LinkedHashMap<>();

	private AccessoryRenderHooks() {
	}

	/** Pide envolver el dibujador de un ítem en cuanto Accessories lo tenga cargado. */
	public static void wrap(ResourceLocation item, UnaryOperator<AccessoryRenderer> wrapper) {
		PENDING.put(item, wrapper);
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> wrapPending());
	}

	/** Tras la primera carga de recursos ya están todos: se envuelven y se recarga la caché una sola vez. */
	private static void wrapPending() {
		if (PENDING.isEmpty()) {
			return;
		}
		boolean changed = false;
		try {
			Iterator<Map.Entry<ResourceLocation, UnaryOperator<AccessoryRenderer>>> it = PENDING.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<ResourceLocation, UnaryOperator<AccessoryRenderer>> entry = it.next();
				AccessoryRenderer original = AccessoriesRendererRegistry.getRenderer(entry.getKey());
				if (original == null) {
					continue; // aún no se ha cargado
				}
				it.remove();
				UnaryOperator<AccessoryRenderer> wrapper = entry.getValue();
				AccessoriesRendererRegistry.registerRenderer(entry.getKey(), () -> wrapper.apply(original));
				changed = true;
				MegaAnimMod.LOGGER.info("Accesorio {}: dibujo enlazado con las animaciones.", entry.getKey());
			}
			if (changed) {
				AccessoriesRendererRegistry.onReload();
			}
		} catch (RuntimeException | LinkageError e) {
			PENDING.clear();
			MegaAnimMod.LOGGER.warn("No se pudieron enlazar los accesorios con las animaciones; se dibujan como siempre.", e);
		}
	}
}
