package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Efectos Effekseer de la mega, con AAA Particles. <b>Opcional</b>: si AAA Particles no está instalado, o el efecto no
 * existe, no hace nada y solo se ven los efectos propios.
 *
 * <p>Los efectos son archivos {@code .efkefc} hechos con el editor de Effekseer, en
 * {@code assets/megaanim/effeks/<ruta>.efkefc}; su id es {@code megaanim:<ruta>}. Un paquete de recursos puede
 * añadirlos o cambiarlos. Ver {@code docs/efectos-effekseer.md}.</p>
 *
 * <p>Esta clase no importa nada de AAA Particles, para poder cargarse sin él. Todo lo que lo usa está en
 * {@link AaaEffectsImpl}, que solo se toca si el mod está cargado.</p>
 */
public final class AaaEffects {

	/** Mientras la esfera se forma en el activador y espera al Pokémon. */
	public static final ResourceLocation CHARGE = id("mega/charge");
	/** Cuando la esfera estalla, al cambiar de forma el Pokémon. */
	public static final ResourceLocation BURST = id("mega/burst");

	private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("aaa_particles");
	private static final AtomicBoolean WARNED = new AtomicBoolean();

	private AaaEffects() {
	}

	private static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, path);
	}

	/** @return si AAA Particles está instalado */
	public static boolean available() {
		return LOADED;
	}

	/**
	 * Lanza un efecto en una posición del mundo.
	 *
	 * @return si se lanzó (AAA Particles instalado y el efecto existe)
	 */
	public static boolean play(ClientLevel level, ResourceLocation effect, Vec3 position, float scale) {
		if (!LOADED) {
			return false;
		}
		try {
			return AaaEffectsImpl.play(level, effect, position, scale);
		} catch (LinkageError | RuntimeException e) {
			// LinkageError: AAA Particles cambió su API. No debe tumbar el juego: se queda en los efectos propios.
			if (WARNED.compareAndSet(false, true)) {
				MegaAnimMod.LOGGER.warn("No se pudo lanzar el efecto de AAA Particles {}; se desactivan", effect, e);
			}
			return false;
		}
	}
}
