package io.github.callmeiang.megaanim.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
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

	private static final String ANIMATIONS_KEY = "animationsEnabled";
	private static final String CAMERA_KEY = "cameraEnabled";

	private static final Gson GSON = new Gson();

	private static boolean animationsEnabled = true;
	private static boolean cameraEnabled = true;

	private ClientSettings() {
	}

	/** Lee el archivo. Si no existe o está mal, se usan los valores por defecto sin fallar. */
	public static void load() {
		Path file = file();
		if (!Files.exists(file)) {
			return; // primera vez: valores por defecto, no es un problema
		}
		try {
			JsonObject json = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
			if (json == null) {
				MegaAnimMod.LOGGER.warn("{} está vacío; se usan los valores por defecto", file);
				return;
			}
			animationsEnabled = readBoolean(file, json, ANIMATIONS_KEY, animationsEnabled);
			cameraEnabled = readBoolean(file, json, CAMERA_KEY, cameraEnabled);
		} catch (IOException | RuntimeException e) {
			// RuntimeException: JSON mal formado.
			MegaAnimMod.LOGGER.warn("No se pudo leer {}; se usan los valores por defecto", file, e);
		}
	}

	/** Una opción que falta (p. ej. un archivo de una versión anterior) se queda con su valor por defecto. */
	private static boolean readBoolean(Path file, JsonObject json, String key, boolean fallback) {
		JsonElement element = json.get(key);
		if (element == null) {
			return fallback;
		}
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
			return element.getAsBoolean();
		}
		MegaAnimMod.LOGGER.warn("{} no tiene un {} válido; se usa el valor por defecto", file, key);
		return fallback;
	}

	public static boolean animationsEnabled() {
		return animationsEnabled;
	}

	public static void setAnimationsEnabled(boolean enabled) {
		animationsEnabled = enabled;
		save();
	}

	/** @return si la cámara cinemática gira alrededor de este jugador durante su animación */
	public static boolean cameraEnabled() {
		return cameraEnabled;
	}

	public static void setCameraEnabled(boolean enabled) {
		cameraEnabled = enabled;
		save();
	}

	private static void save() {
		JsonObject json = new JsonObject();
		json.addProperty(ANIMATIONS_KEY, animationsEnabled);
		json.addProperty(CAMERA_KEY, cameraEnabled);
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
