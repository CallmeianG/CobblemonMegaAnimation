package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Partículas propias del mod. Se registran <b>solo en el cliente</b>: el servidor nunca las manda, solo las crea el
 * cliente. Si se registraran también en el servidor, Fabric sincronizaría la entrada y echaría a quien entre sin el
 * mod; una entrada que solo existe en el cliente la acepta (ver {@code docs/research.md}).
 */
public final class MegaParticles {

	/** Chispa de la Mega Evolución ({@code megaanim:mega_spark}). */
	public static final SimpleParticleType MEGA_SPARK = FabricParticleTypes.simple();
	/**
	 * Punto de luz controlado ({@code megaanim:mega_dot}): con ellos se forman la esfera ({@link OrbEffect}) y el
	 * emblema ({@link EmblemEffect}). "Siempre visible": si faltaran puntos, la forma no se entendería.
	 */
	public static final SimpleParticleType MEGA_DOT = FabricParticleTypes.simple(true);

	/** Burbuja controlada, como {@link #MEGA_DOT} pero con volumen: esfera del activador y espirales. */
	public static final SimpleParticleType MEGA_ORB = FabricParticleTypes.simple(true);
	/** Estrella grande de cuatro puntas ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_STAR = FabricParticleTypes.simple(true);
	/** Burbuja con volumen ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_BUBBLE = FabricParticleTypes.simple(true);
	/** Disco macizo para los destellos ({@link MegaShapeParticle}). */
	public static final SimpleParticleType MEGA_FLASH = FabricParticleTypes.simple(true);

	/** Fragmento de cristal de la tera ({@link MegaShapeParticle}). */
	public static final SimpleParticleType TERA_SHARD = FabricParticleTypes.simple(true);

	/** Números de la animación de broma ({@link SixSevenDigits}), controlados como {@link #MEGA_DOT}. */
	public static final SimpleParticleType DIGIT_SIX = FabricParticleTypes.simple(true);
	public static final SimpleParticleType DIGIT_SEVEN = FabricParticleTypes.simple(true);

	/** Papelillo y lágrima de las victorias y derrotas ({@link MegaShapeParticle}). */
	public static final SimpleParticleType CONFETTI = FabricParticleTypes.simple(true);
	public static final SimpleParticleType TEAR = FabricParticleTypes.simple(true);

	private MegaParticles() {
	}

	public static void register() {
		register("mega_spark", MEGA_SPARK);
		register("mega_dot", MEGA_DOT);
		register("mega_orb", MEGA_ORB);
		register("mega_star", MEGA_STAR);
		register("mega_bubble", MEGA_BUBBLE);
		register("mega_flash", MEGA_FLASH);
		register("tera_shard", TERA_SHARD);
		register("confetti", CONFETTI);
		register("tear", TEAR);
		register("digit_six", DIGIT_SIX);
		register("digit_seven", DIGIT_SEVEN);
		ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
		registry.register(MEGA_SPARK,
				sprites -> (type, level, x, y, z, dx, dy, dz) -> new MegaSparkParticle(level, x, y, z, dx, dy, dz, sprites));
		for (SimpleParticleType dot : new SimpleParticleType[] {MEGA_DOT, MEGA_ORB, DIGIT_SIX, DIGIT_SEVEN}) {
			registry.register(dot, sprites -> (type, level, x, y, z, dx, dy, dz) ->
					new MegaDotParticle(level, x, y, z, sprites));
		}
		for (SimpleParticleType shape : new SimpleParticleType[] {MEGA_STAR, MEGA_BUBBLE, MEGA_FLASH, TERA_SHARD, CONFETTI, TEAR}) {
			registry.register(shape, sprites -> (type, level, x, y, z, dx, dy, dz) ->
					new MegaShapeParticle(level, x, y, z, dx, dy, dz, sprites));
		}
	}

	private static void register(String name, SimpleParticleType type) {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, name), type);
	}
}
