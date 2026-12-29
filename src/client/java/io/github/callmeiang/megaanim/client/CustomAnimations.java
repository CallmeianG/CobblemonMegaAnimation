package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Animaciones personalizadas de victoria y derrota: los archivos {@code .json} de {@code config/megaanim/animations}.
 *
 * <p>Valen los de Blockbench (animación de jugador, formato GeckoLib) y los de Emotecraft; de cada archivo se usa la
 * primera animación. La elegida se manda al servidor, y este a los demás ({@link CustomAnimationFile}).</p>
 */
public final class CustomAnimations {

	/** Resultado de leer un archivo; {@code problem} es la clave de traducción de lo que falla, o vacío si vale. */
	public record Loaded(byte[] packed, int durationTicks, Optional<String> problem) {

		private static Loaded failed(String reason) {
			return new Loaded(new byte[0], 0, Optional.of("megaanim.battle_end.custom." + reason));
		}
	}

	private static final String EXTENSION = ".json";
	/** Id con el que se reproduce la vista previa del menú. */
	private static final ResourceLocation PREVIEW_ID = ResourceLocation.fromNamespaceAndPath("megaanim_custom", "preview");

	private CustomAnimations() {
	}

	public static void register() {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(AnimationPlayer::clearCustom));
	}

	/** La carpeta; se crea la primera vez que se pide. */
	public static Path folder() {
		Path folder = FabricLoader.getInstance().getConfigDir().resolve(MegaAnimMod.MOD_ID).resolve("animations");
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			MegaAnimMod.LOGGER.warn("No se pudo crear {}: {}", folder, e.toString());
		}
		return folder;
	}

	/** Los nombres de los archivos, sin la extensión y en orden. */
	public static List<String> names() {
		try (Stream<Path> files = Files.list(folder())) {
			return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString())
					.filter(CustomAnimations::isJson).map(name -> name.substring(0, name.length() - EXTENSION.length()))
					.sorted(String.CASE_INSENSITIVE_ORDER).toList();
		} catch (IOException e) {
			MegaAnimMod.LOGGER.warn("No se pudo leer la carpeta de animaciones: {}", e.toString());
			return List.of();
		}
	}

	private static boolean isJson(String fileName) {
		return fileName.toLowerCase(Locale.ROOT).endsWith(EXTENSION);
	}

	/**
	 * Copia a la carpeta los archivos que valgan. Si ya hay uno con ese nombre, no lo pisa: añade un número.
	 *
	 * @return el nombre del último copiado, o vacío si no valía ninguno
	 */
	public static Optional<String> add(List<Path> files) {
		Optional<String> added = Optional.empty();
		for (Path file : files) {
			String fileName = file.getFileName().toString();
			if (!isJson(fileName) || read(file).problem().isPresent()) {
				continue;
			}
			String base = fileName.substring(0, fileName.length() - EXTENSION.length());
			String name = base;
			for (int i = 2; Files.exists(folder().resolve(name + EXTENSION)); i++) {
				name = base + " (" + i + ")";
			}
			try {
				Files.copy(file, folder().resolve(name + EXTENSION), StandardCopyOption.COPY_ATTRIBUTES);
				added = Optional.of(name);
			} catch (IOException e) {
				MegaAnimMod.LOGGER.warn("No se pudo copiar {}: {}", file, e.toString());
			}
		}
		return added;
	}

	/** Lee un archivo de la carpeta y lo deja listo para la vista previa ({@link #previewId}). */
	public static Loaded load(String name) {
		// El nombre sale de los ajustes, que se pueden editar a mano: solo vale uno que esté de verdad en la carpeta.
		return names().contains(name) ? read(folder().resolve(name + EXTENSION)) : Loaded.failed("missing");
	}

	public static ResourceLocation previewId() {
		return PREVIEW_ID;
	}

	private static Loaded read(Path file) {
		try {
			if (Files.size(file) > CustomAnimationFile.MAX_JSON_BYTES) {
				return Loaded.failed("too_big");
			}
			byte[] json = Files.readAllBytes(file);
			if (!CustomAnimationFile.isValid(json)) {
				return Loaded.failed("invalid");
			}
			OptionalInt duration = AnimationPlayer.loadCustom(PREVIEW_ID, json);
			if (duration.isEmpty()) {
				return Loaded.failed("invalid");
			}
			byte[] packed = CustomAnimationFile.pack(json);
			return packed.length > CustomAnimationFile.MAX_PACKED_BYTES ? Loaded.failed("too_big")
					: new Loaded(packed, Math.min(duration.getAsInt(), CustomAnimationFile.MAX_TICKS), Optional.empty());
		} catch (IOException e) {
			MegaAnimMod.LOGGER.warn("No se pudo leer {}: {}", file, e.toString());
			return Loaded.failed("missing");
		}
	}

	/** Llega del servidor el archivo de la animación personalizada de un jugador. */
	public static void received(ResourceLocation animation, byte[] file) {
		if (CustomAnimationFile.isCustom(animation)) {
			CustomAnimationFile.unpack(file).ifPresent(json -> AnimationPlayer.loadCustom(animation, json));
		}
	}

	/** @return si se ven las animaciones personalizadas de ese jugador: las propias siempre; las de otros, según los ajustes */
	public static boolean shown(Minecraft client, UUID player) {
		return client.player != null && client.player.getUUID().equals(player) || ClientSettings.customFromOthers();
	}
}
