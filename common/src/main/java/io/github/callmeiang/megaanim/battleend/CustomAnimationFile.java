package io.github.callmeiang.megaanim.battleend;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Archivo de una animación personalizada tal como viaja por la red: el JSON comprimido. Lo manda un jugador y lo reciben
 * los demás, así que ni el servidor ni los clientes se fían de él: tamaño limitado, también al descomprimir.
 */
public final class CustomAnimationFile {

	/** Comprimido. Minecraft no admite más de 32 767 bytes por paquete del cliente al servidor. */
	public static final int MAX_PACKED_BYTES = 30_000;
	/** Sin comprimir. */
	public static final int MAX_JSON_BYTES = 512 * 1024;
	/** Duración máxima que se reproduce (15 s) y mínima. */
	public static final int MAX_TICKS = 300;
	public static final int MIN_TICKS = 5;

	private static final String NAMESPACE = "megaanim_custom";

	private CustomAnimationFile() {
	}

	/** Id con el que se reproduce la animación personalizada de un jugador. */
	public static ResourceLocation id(UUID player, Outcome outcome) {
		return ResourceLocation.fromNamespaceAndPath(NAMESPACE, outcome.id() + "/" + player);
	}

	public static boolean isCustom(ResourceLocation animation) {
		return animation.getNamespace().equals(NAMESPACE);
	}

	/** @return si la animación, del mod o personalizada, es de victoria; vacío si no es ni de victoria ni de derrota */
	public static Optional<Outcome> outcomeOf(ResourceLocation animation) {
		if (isCustom(animation)) {
			return Outcome.byId(animation.getPath().split("/", 2)[0]);
		}
		return BattleEndAnimations.byAnimation(animation).map(BattleEndAnimations.Entry::outcome);
	}

	public static byte[] pack(byte[] json) {
		ByteArrayOutputStream packed = new ByteArrayOutputStream();
		try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
			gzip.write(json);
		} catch (IOException e) {
			throw new UncheckedIOException(e); // en memoria no puede pasar
		}
		return packed.toByteArray();
	}

	/** @return el JSON, o vacío si se pasa del tamaño, está roto o no es un objeto JSON */
	public static Optional<byte[]> unpack(byte[] packed) {
		if (packed.length == 0 || packed.length > MAX_PACKED_BYTES) {
			return Optional.empty();
		}
		try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
			// Se lee como mucho un byte de más: un archivo que se infla sin fin no llega a ocupar memoria.
			byte[] json = gzip.readNBytes(MAX_JSON_BYTES + 1);
			return isValid(json) ? Optional.of(json) : Optional.empty();
		} catch (IOException e) {
			return Optional.empty();
		}
	}

	public static boolean isValid(byte[] json) {
		if (json.length > MAX_JSON_BYTES) {
			return false;
		}
		try {
			return JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).isJsonObject();
		} catch (JsonParseException | StackOverflowError e) {
			return false;
		}
	}
}
