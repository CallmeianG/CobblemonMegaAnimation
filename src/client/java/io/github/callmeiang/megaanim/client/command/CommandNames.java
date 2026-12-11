package io.github.callmeiang.megaanim.client.command;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.camera.CameraShot;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Nombres de los subcomandos de {@code /megaanim} en un idioma. La raíz {@code /megaanim} no se traduce.
 *
 * <p>Se leen de los archivos de idioma ({@code megaanim.command.name.*}), así que se traducen como cualquier otro
 * texto. Los comandos del cliente se registran una sola vez al entrar al mundo, pero el jugador puede cambiar de
 * idioma sin salir: por eso se registran los nombres de <b>todos</b> los idiomas ({@link #loadAll}) y cada uno solo
 * se ofrece mientras es el del idioma actual o el inglés ({@link #isActive}).</p>
 */
record CommandNames(String enable, String disable, String status, String camera, String info, String config,
					String test, Map<CameraShot, String> shots) {

	private static final String KEY_PREFIX = "megaanim.command.name.";
	/** Las tomas de cámara: {@code megaanim.command.name.shot.<id de la toma>}. */
	private static final String SHOT_PREFIX = "shot.";

	/** Los nombres en inglés: siempre valen, para que una guía o un comando compartido sirvan en todo idioma. */
	static final CommandNames ENGLISH = new CommandNames("enable", "disable", "status", "camera", "info", "config",
			"test", englishShots());

	/** @return el nombre de una toma de cámara en este idioma */
	String shot(CameraShot shot) {
		return shots.get(shot);
	}

	/** En inglés, el nombre de cada toma es su id ({@code orbit}, {@code top}...). */
	private static Map<CameraShot, String> englishShots() {
		Map<CameraShot, String> shots = new EnumMap<>(CameraShot.class);
		for (CameraShot shot : CameraShot.values()) {
			shots.put(shot, shot.id());
		}
		return shots;
	}

	/** @return los nombres en el idioma actual del juego; los que falten o no valgan, en inglés */
	static CommandNames current() {
		Language language = Language.getInstance();
		return build(name -> language.has(KEY_PREFIX + name) ? language.getOrDefault(KEY_PREFIX + name) : null);
	}

	/**
	 * @return si {@code name} es, ahora mismo, un nombre válido para ese subcomando: el del idioma actual o el
	 *         inglés. Se consulta en cada pulsación del autocompletado, así que sigue al idioma en vivo.
	 */
	static boolean isActive(Function<CommandNames, String> role, String name) {
		return name.equals(role.apply(ENGLISH)) || name.equals(role.apply(current()));
	}

	/**
	 * Lee los nombres de todos los archivos de idioma del mod, incluidos los que traiga un paquete de recursos.
	 * Un archivo que no se pueda leer se salta con un aviso; el inglés siempre va el primero.
	 */
	static List<CommandNames> loadAll(ResourceManager resources) {
		List<CommandNames> all = new ArrayList<>();
		all.add(ENGLISH);
		resources.listResourceStacks("lang", location -> location.getNamespace().equals(MegaAnimMod.MOD_ID)
				&& location.getPath().endsWith(".json")).forEach((location, stack) -> {
			for (Resource resource : stack) {
				try (Reader reader = resource.openAsReader()) {
					JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
					all.add(build(name -> {
						JsonElement value = json.get(KEY_PREFIX + name);
						return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
					}));
				} catch (IOException | RuntimeException e) {
					MegaAnimMod.LOGGER.warn("No se pudieron leer los nombres de comando de {}: {}", location, e.toString());
				}
			}
		});
		return all;
	}

	private static CommandNames build(Function<String, String> lookup) {
		Map<CameraShot, String> shots = new EnumMap<>(CameraShot.class);
		for (CameraShot shot : CameraShot.values()) {
			shots.put(shot, valid(lookup.apply(SHOT_PREFIX + shot.id()), ENGLISH.shot(shot)));
		}
		return new CommandNames(
				valid(lookup.apply("enable"), ENGLISH.enable),
				valid(lookup.apply("disable"), ENGLISH.disable),
				valid(lookup.apply("status"), ENGLISH.status),
				valid(lookup.apply("camera"), ENGLISH.camera),
				valid(lookup.apply("info"), ENGLISH.info),
				valid(lookup.apply("config"), ENGLISH.config),
				valid(lookup.apply("test"), ENGLISH.test),
				Map.copyOf(shots));
	}

	/**
	 * Un nombre de subcomando no puede tener espacios (Brigadier separa por ellos) ni ir vacío; si el archivo de
	 * idioma trae uno así, o no lo trae, se usa el inglés.
	 */
	private static String valid(String value, String fallback) {
		if (value == null) {
			return fallback;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() || trimmed.contains(" ") ? fallback : trimmed;
	}
}
