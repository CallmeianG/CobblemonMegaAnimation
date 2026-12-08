package io.github.callmeiang.megaanim.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Preferencias de este cliente, guardadas en {@code config/megaanim-client.json}.
 * Solo afectan a lo que ve este jugador.
 */
public final class ClientSettings {

	private static final String ENABLED_KEY = "animationsEnabled";

	private static final Gson GSON = new Gson();

	private static boolean animationsEnabled = true;

	private ClientSettings() {
	}

	/** Lee el archivo. Si no existe o está mal, se usa el valor por defecto sin fallar. */
	public static void load() {
		Path file = file();
		if (!Files.exists(file)) {
			return; // primera vez: valor por defecto, no es un problema
		}
		try {
			JsonObject json = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
			if (json == null || !json.has(ENABLED_KEY) || !json.get(ENABLED_KEY).isJsonPrimitive()
					|| !json.getAsJsonPrimitive(ENABLED_KEY).isBoolean()) {
				MegaAnimMod.LOGGER.warn("{} no tiene un {} válido; se usa el valor por defecto", file, ENABLED_KEY);
				return;
			}
			animationsEnabled = json.get(ENABLED_KEY).getAsBoolean();
		} catch (IOException | RuntimeException e) {
			// RuntimeException: JSON mal formado.
			MegaAnimMod.LOGGER.warn("No se pudo leer {}; se usa el valor por defecto", file, e);
		}
	}

	public static boolean animationsEnabled() {
		return animationsEnabled;
	}

	public static void setAnimationsEnabled(boolean enabled) {
		animationsEnabled = enabled;
		JsonObject json = new JsonObject();
		json.addProperty(ENABLED_KEY, enabled);
		try {
			Files.writeString(file(), GSON.toJson(json), StandardCharsets.UTF_8);
		} catch (IOException e) {
			MegaAnimMod.LOGGER.warn("No se pudo guardar {}; el cambio solo dura hasta cerrar el juego", file(), e);
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("megaanim-client.json");
	}
}
