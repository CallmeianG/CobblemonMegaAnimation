package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.function.Function;

/**
 * Partículas propias del mod. Se registran <b>solo en el cliente</b>: el servidor nunca las manda, solo las crea el
 * cliente. Si se registraran también en el servidor, Fabric sincronizaría la entrada y echaría a quien entre sin el
 * mod; una entrada que solo existe en el cliente la acepta (ver {@code docs/research.md}).
 */
public final class MegaParticles {

	/** Chispa de la Mega Evolución ({@code megaanim:mega_spark}). */
	public static final SimpleParticleType MEGA_SPARK = create(false);
	/**
	 * Punto de luz controlado ({@code megaanim:mega_dot}): con ellos se forman la esfera ({@link OrbEffect}) y el
	 * emblema ({@link EmblemEffect}). "Siempre visible": si faltaran puntos, la forma no se entendería.
	 */
	public static final SimpleParticleType MEGA_DOT = create(true);

	/** Burbuja controlada, como {@link #MEGA_DOT} pero con volumen: esfera del activador y espirales. */
	public static final SimpleParticleType MEGA_ORB = create(true);
	/** Estrella grande de cuatro puntas ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_STAR = create(true);
	/** Burbuja con volumen ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_BUBBLE = create(true);
	/** Disco macizo para los destellos ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_FLASH = create(true);

	/** Fragmento de cristal de la tera ({@link MegaShapeParticle}). */
	public static final SimpleParticleType TERA_SHARD = create(true);

	/** Números de la animación de broma ({@link SixSevenDigits}), controlados como {@link #MEGA_DOT}. */
	public static final SimpleParticleType DIGIT_SIX = create(true);
	public static final SimpleParticleType DIGIT_SEVEN = create(true);

	/** Papelillo y lágrima de las victorias y derrotas ({@link MegaShapeParticle}). */
	public static final SimpleParticleType CONFETTI = create(true);
	public static final SimpleParticleType TEAR = create(true);

	private MegaParticles() {
	}

	/** El constructor es protegido: se llega a él con una subclase vacía. */
	private static SimpleParticleType create(boolean alwaysVisible) {
		return new SimpleParticleType(alwaysVisible) {
		};
	}

	public static void register() {
		register("mega_spark", MEGA_SPARK,
				sprites -> (type, level, x, y, z, dx, dy, dz) -> new MegaSparkParticle(level, x, y, z, dx, dy, dz, sprites));
		Map.of("mega_dot", MEGA_DOT, "mega_orb", MEGA_ORB, "digit_six", DIGIT_SIX, "digit_seven", DIGIT_SEVEN)
				.forEach((name, dot) -> register(name, dot, sprites -> (type, level, x, y, z, dx, dy, dz) ->
						new MegaDotParticle(level, x, y, z, sprites)));
		Map.of("mega_star", MEGA_STAR, "mega_bubble", MEGA_BUBBLE, "mega_flash", MEGA_FLASH, "tera_shard", TERA_SHARD,
						"confetti", CONFETTI, "tear", TEAR)
				.forEach((name, shape) -> register(name, shape, sprites -> (type, level, x, y, z, dx, dy, dz) ->
						new MegaShapeParticle(level, x, y, z, dx, dy, dz, sprites)));
	}

	private static void register(String name, SimpleParticleType type,
								 Function<SpriteSet, ParticleProvider<SimpleParticleType>> provider) {
		ClientPlatform.get().registerParticle(ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, name), type, provider);
	}
}
