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

	private MegaParticles() {
	}

	public static void register() {
		register("mega_spark", MEGA_SPARK);
		register("mega_dot", MEGA_DOT);
		ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
		registry.register(MEGA_SPARK,
				sprites -> (type, level, x, y, z, dx, dy, dz) -> new MegaSparkParticle(level, x, y, z, dx, dy, dz, sprites));
		registry.register(MEGA_DOT,
				sprites -> (type, level, x, y, z, dx, dy, dz) -> new MegaDotParticle(level, x, y, z, sprites));
	}

	private static void register(String name, SimpleParticleType type) {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, name), type);
	}
}
