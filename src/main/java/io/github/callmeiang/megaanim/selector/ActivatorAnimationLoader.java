package io.github.callmeiang.megaanim.selector;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Lee {@code data/<namespace>/activator_animations/*.json} al cargar datos y con {@code /reload}.
 *
 * <p>Nunca lanza excepciones por un archivo malo: avisa en el log con su nombre y lo salta.</p>
 */
public final class ActivatorAnimationLoader implements SimpleSynchronousResourceReloadListener {

	private static final ResourceLocation LOADER_ID =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "activator_animations");
	private static final FileToIdConverter CONVERTER = FileToIdConverter.json("activator_animations");

	private static final int MIN_DURATION = 1;
	private static final int MAX_DURATION = 1200;
	/** Límite de cada coordenada de {@code activator_position}, en bloques: más lejos ya no es el cuerpo. */
	private static final double MAX_POSITION = 3.0;

	@Override
	public ResourceLocation getFabricId() {
		return LOADER_ID;
	}

	@Override
	public void onResourceManagerReload(ResourceManager manager) {
		List<ActivatorAnimation> entries = new ArrayList<>();
		for (Map.Entry<ResourceLocation, Resource> file : CONVERTER.listMatchingResources(manager).entrySet()) {
			ResourceLocation id = CONVERTER.fileToId(file.getKey());
			ActivatorAnimation entry = readFile(id, file.getKey(), file.getValue());
			if (entry != null) {
				entries.add(entry);
			}
		}
		// Orden por id: así "el primero gana" es estable entre cargas.
		entries.sort(Comparator.comparing(ActivatorAnimation::id));
		ActivatorAnimations.publish(entries);

		boolean hasDefault = ActivatorAnimations.snapshot().defaults().containsKey(Mechanic.MEGA);
		MegaAnimMod.LOGGER.info("Animaciones por activador cargadas: {} (por defecto: {})",
				entries.size(), hasDefault ? "sí" : "no");
	}

	/** Devuelve la entrada, o {@code null} (tras avisar) si el archivo no es válido. */
	private static ActivatorAnimation readFile(ResourceLocation id, ResourceLocation path, Resource resource) {
		JsonObject json;
		try (BufferedReader reader = resource.openAsReader()) {
			JsonElement root = JsonParser.parseReader(reader);
			if (!root.isJsonObject()) {
				return skip(path, "no es un objeto JSON");
			}
			json = root.getAsJsonObject();
		} catch (Exception e) {
			return skip(path, "JSON mal formado (" + e.getMessage() + ")");
		}

		ResourceLocation animation = parseAnimation(json);
		if (animation == null) {
			return skip(path, "falta \"animation\" o no es un id válido");
		}
		Integer duration = parseDuration(json);
		if (duration == null) {
			return skip(path, "\"duration_ticks\" debe ser un entero entre " + MIN_DURATION + " y " + MAX_DURATION);
		}

		Mechanic mechanic = parseMechanic(json);
		if (mechanic == null) {
			return skip(path, "\"mechanic\" debe ser uno de: " + Mechanic.validIds());
		}

		List<ResourceLocation> items = new ArrayList<>();
		List<TagKey<Item>> tags = new ArrayList<>();
		if (json.has("activators")) {
			if (!json.get("activators").isJsonArray()) {
				return skip(path, "\"activators\" debe ser una lista");
			}
			parseActivators(path, json.getAsJsonArray("activators"), items, tags);
		}
		// Los campos desconocidos se ignoran a propósito (sitio para ampliar el formato).
		return build(id, mechanic, path, json, items, tags, animation, duration, parseVariants(id, mechanic, path, json),
				parseCrystals(id, mechanic, path, json));
	}

	/** Añade los campos opcionales, que son los mismos en una entrada y en sus variantes. */
	private static ActivatorAnimation build(ResourceLocation id, Mechanic mechanic, ResourceLocation path, JsonObject json,
											List<ResourceLocation> items, List<TagKey<Item>> tags,
											ResourceLocation animation, int duration, List<ActivatorAnimation> variants,
											Map<String, ActivatorAnimation> crystals) {
		OptionalInt transformAtTick = parseTransformAtTick(path, json, duration);
		return new ActivatorAnimation(id, mechanic, List.copyOf(items), List.copyOf(tags), animation, duration, transformAtTick,
				parseHoldLoopFromTick(path, json, transformAtTick), parseActivatorPosition(path, json), variants, crystals);
	}

	/**
	 * {@code variants} es opcional: una lista de objetos con los mismos campos que la entrada, sin {@code activators}.
	 * Son de la misma mecánica que la entrada. Una variante mal escrita se avisa y se salta; las demás siguen valiendo.
	 */
	private static List<ActivatorAnimation> parseVariants(ResourceLocation id, Mechanic mechanic, ResourceLocation path, JsonObject json) {
		JsonElement element = json.get("variants");
		if (element == null) {
			return List.of();
		}
		if (!element.isJsonArray()) {
			MegaAnimMod.LOGGER.warn("{}: \"variants\" debe ser una lista; se ignora.", path);
			return List.of();
		}
		List<ActivatorAnimation> variants = new ArrayList<>();
		for (JsonElement item : element.getAsJsonArray()) {
			JsonObject variant = item.isJsonObject() ? item.getAsJsonObject() : new JsonObject();
			ResourceLocation animation = parseAnimation(variant);
			Integer duration = parseDuration(variant);
			if (animation == null || duration == null) {
				MegaAnimMod.LOGGER.warn("{}: variante sin \"animation\" o \"duration_ticks\" válidos; se ignora: {}", path, item);
				continue;
			}
			variants.add(build(id, mechanic, path, variant, List.of(), List.of(), animation, duration, List.of(), Map.of()));
		}
		return List.copyOf(variants);
	}

	/**
	 * {@code crystals} es opcional y solo se usa en los movimientos Z: un objeto con el id del cristal
	 * ({@code "mega_showdown:pikanium_z"}) o el tipo ({@code "fire"}) y, en cada uno, los mismos campos que una variante.
	 */
	private static Map<String, ActivatorAnimation> parseCrystals(ResourceLocation id, Mechanic mechanic, ResourceLocation path, JsonObject json) {
		JsonElement element = json.get("crystals");
		if (element == null) {
			return Map.of();
		}
		if (!element.isJsonObject()) {
			MegaAnimMod.LOGGER.warn("{}: \"crystals\" debe ser un objeto; se ignora.", path);
			return Map.of();
		}
		Map<String, ActivatorAnimation> crystals = new LinkedHashMap<>();
		for (Map.Entry<String, JsonElement> item : element.getAsJsonObject().entrySet()) {
			JsonObject crystal = item.getValue().isJsonObject() ? item.getValue().getAsJsonObject() : new JsonObject();
			ResourceLocation animation = parseAnimation(crystal);
			Integer duration = parseDuration(crystal);
			if (animation == null || duration == null) {
				MegaAnimMod.LOGGER.warn("{}: cristal {} sin \"animation\" o \"duration_ticks\" válidos; se ignora.", path, item.getKey());
				continue;
			}
			crystals.put(item.getKey(), build(id, mechanic, path, crystal, List.of(), List.of(), animation, duration, List.of(), Map.of()));
		}
		return Collections.unmodifiableMap(crystals);
	}

	/**
	 * {@code activator_position} es opcional: {@code [derecha, arriba, delante]} en bloques respecto a los pies, cada
	 * valor entre -{@value #MAX_POSITION} y {@value #MAX_POSITION}. Si está mal, se avisa y se ignora solo ese campo
	 * (la esfera sale delante del pecho).
	 */
	private static Optional<Vec3> parseActivatorPosition(ResourceLocation path, JsonObject json) {
		JsonElement element = json.get("activator_position");
		if (element == null) {
			return Optional.empty();
		}
		if (element.isJsonArray() && element.getAsJsonArray().size() == 3) {
			double[] values = new double[3];
			boolean valid = true;
			for (int i = 0; i < 3; i++) {
				JsonElement value = element.getAsJsonArray().get(i);
				valid &= value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
						&& Math.abs(value.getAsDouble()) <= MAX_POSITION;
				values[i] = valid ? value.getAsDouble() : 0;
			}
			if (valid) {
				return Optional.of(new Vec3(values[0], values[1], values[2]));
			}
		}
		MegaAnimMod.LOGGER.warn("{}: \"activator_position\" debe ser [derecha, arriba, delante] con números entre -{} y {}; "
				+ "se ignora.", path, MAX_POSITION, MAX_POSITION);
		return Optional.empty();
	}

	/**
	 * {@code transform_at_tick} es opcional. Si está mal, se avisa y se ignora solo ese campo: la animación
	 * sigue siendo válida, pero empezará en el acto en lugar de sincronizarse con el cambio de forma.
	 */
	private static OptionalInt parseTransformAtTick(ResourceLocation path, JsonObject json, int duration) {
		JsonElement element = json.get("transform_at_tick");
		if (element == null) {
			return OptionalInt.empty();
		}
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			double value = element.getAsDouble();
			if (value == Math.rint(value) && value >= 0 && value < duration) {
				return OptionalInt.of((int) value);
			}
		}
		MegaAnimMod.LOGGER.warn("{}: \"transform_at_tick\" debe ser un entero entre 0 y {}; se ignora.",
				path, duration - 1);
		return OptionalInt.empty();
	}

	/**
	 * {@code hold_loop_from_tick} es opcional y solo tiene sentido con {@code transform_at_tick}: debe ser menor.
	 * Si está mal, se avisa y se ignora solo ese campo (la pausa será quieta, con el tambaleo).
	 */
	private static OptionalInt parseHoldLoopFromTick(ResourceLocation path, JsonObject json, OptionalInt transformAtTick) {
		JsonElement element = json.get("hold_loop_from_tick");
		if (element == null) {
			return OptionalInt.empty();
		}
		if (transformAtTick.isPresent() && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			double value = element.getAsDouble();
			if (value == Math.rint(value) && value >= 0 && value < transformAtTick.getAsInt()) {
				return OptionalInt.of((int) value);
			}
		}
		MegaAnimMod.LOGGER.warn("{}: \"hold_loop_from_tick\" necesita \"transform_at_tick\" y debe ser un entero entre 0 y "
				+ "\"transform_at_tick\" - 1; se ignora.", path);
		return OptionalInt.empty();
	}

	/** {@code mechanic} es opcional (por defecto, la mega); devuelve {@code null} si no es una mecánica conocida. */
	private static Mechanic parseMechanic(JsonObject json) {
		JsonElement element = json.get("mechanic");
		if (element == null) {
			return Mechanic.MEGA;
		}
		boolean isText = element.isJsonPrimitive() && element.getAsJsonPrimitive().isString();
		return isText ? Mechanic.byId(element.getAsString()).orElse(null) : null;
	}

	private static ResourceLocation parseAnimation(JsonObject json) {
		JsonElement element = json.get("animation");
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			return null;
		}
		return ResourceLocation.tryParse(element.getAsString());
	}

	private static Integer parseDuration(JsonObject json) {
		JsonElement element = json.get("duration_ticks");
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			return null;
		}
		double value = element.getAsDouble();
		if (value != Math.rint(value) || value < MIN_DURATION || value > MAX_DURATION) {
			return null;
		}
		return (int) value;
	}

	/** Separa ítems y tags (los que empiezan por {@code #}); lo inválido se avisa y se ignora. */
	private static void parseActivators(ResourceLocation path, JsonArray array,
										List<ResourceLocation> items, List<TagKey<Item>> tags) {
		for (JsonElement element : array) {
			String text = element.isJsonPrimitive() ? element.getAsString() : null;
			boolean isTag = text != null && text.startsWith("#");
			ResourceLocation id = text == null ? null : ResourceLocation.tryParse(isTag ? text.substring(1) : text);
			if (id == null) {
				MegaAnimMod.LOGGER.warn("{}: activador no válido {}; se ignora.", path, element);
			} else if (isTag) {
				tags.add(TagKey.create(Registries.ITEM, id));
			} else if (BuiltInRegistries.ITEM.containsKey(id)) {
				items.add(id);
			} else {
				// Puede ser de un mod que no está instalado.
				MegaAnimMod.LOGGER.warn("{}: el ítem {} no existe; se ignora.", path, id);
			}
		}
	}

	private static ActivatorAnimation skip(ResourceLocation path, String reason) {
		MegaAnimMod.LOGGER.warn("Animación por activador ignorada: {}: {}", path, reason);
		return null;
	}
}
