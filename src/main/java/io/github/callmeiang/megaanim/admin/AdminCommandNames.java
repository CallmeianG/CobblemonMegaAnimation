package io.github.callmeiang.megaanim.admin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Nombres de los subcomandos de {@code /megaadmin} en cada idioma. La raíz no se traduce.
 *
 * <p>Se leen de los archivos de idioma del mod ({@code megaanim.admin.name.*}). El servidor no los carga por su cuenta, solo
 * el inglés, así que se abren aquí. En inglés, el nombre es su id, y vale siempre; los demás solo se ofrecen a quien juega en
 * ese idioma (o en una variante suya), y todos en la consola.</p>
 */
final class AdminCommandNames {

	private static final String KEY_PREFIX = "megaanim.admin.name.";

	/** Idioma sin región ({@code es}) → id del subcomando → su nombre. */
	private static final Map<String, Map<String, String>> LANGUAGES = new TreeMap<>();

	private AdminCommandNames() {
	}

	/** Lee los archivos de idioma. Uno que no se pueda leer se salta con un aviso. */
	static void load() {
		LANGUAGES.clear();
		Path folder = FabricLoader.getInstance().getModContainer(MegaAnimMod.MOD_ID)
				.flatMap(mod -> mod.findPath("assets/" + MegaAnimMod.MOD_ID + "/lang")).orElse(null);
		if (folder == null) {
			return;
		}
		try (Stream<Path> files = Files.list(folder)) {
			files.filter(file -> file.toString().endsWith(".json")).sorted().forEach(AdminCommandNames::read);
		} catch (IOException e) {
			MegaAnimMod.LOGGER.warn("No se pudieron leer los nombres de /{}: {}", AdminCommand.ROOT, e.toString());
		}
	}

	private static void read(Path file) {
		try (Reader reader = Files.newBufferedReader(file)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			Map<String, String> names = LANGUAGES.computeIfAbsent(language(file.getFileName().toString()), key -> new TreeMap<>());
			for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
				String name = entry.getKey().startsWith(KEY_PREFIX) ? entry.getValue().getAsString().trim() : "";
				if (!name.isEmpty() && !name.contains(" ")) { // Brigadier separa por espacios
					names.putIfAbsent(entry.getKey().substring(KEY_PREFIX.length()), name);
				}
			}
		} catch (IOException | RuntimeException e) {
			MegaAnimMod.LOGGER.warn("No se pudieron leer los nombres de comando de {}: {}", file, e.toString());
		}
	}

	/**
	 * @param ids todos los subcomandos de un mismo nivel
	 * @return cada nombre distinto con su subcomando. Un nombre repetido en varios idiomas sale una sola vez; si en ellos
	 *         fuera de subcomandos distintos, se queda el primero
	 */
	static Map<String, Word> words(List<String> ids) {
		Map<String, Word> words = new LinkedHashMap<>();
		ids.forEach(id -> words.put(id, new Word(id, new TreeSet<>())));
		LANGUAGES.forEach((language, names) -> {
			for (String id : ids) {
				String name = names.getOrDefault(id, id);
				Word word = words.computeIfAbsent(name, key -> new Word(id, new TreeSet<>()));
				if (word.id().equals(id)) {
					word.languages().add(language);
				}
			}
		});
		return words;
	}

	/** @return el nombre de ese subcomando en el idioma de quien usa el comando; en la consola, en inglés */
	static String localized(CommandSourceStack source, String id) {
		return source.getEntity() instanceof ServerPlayer player
				? LANGUAGES.getOrDefault(language(player.clientInformation().language()), Map.of()).getOrDefault(id, id) : id;
	}

	private static String language(String code) {
		return code.split("[_.]", 2)[0];
	}

	/** @param languages idiomas en los que se llama así */
	record Word(String id, Set<String> languages) {
		boolean offeredTo(CommandSourceStack source, String name) {
			return name.equals(id) || !(source.getEntity() instanceof ServerPlayer player)
					|| languages.contains(language(player.clientInformation().language()));
		}
	}
}
