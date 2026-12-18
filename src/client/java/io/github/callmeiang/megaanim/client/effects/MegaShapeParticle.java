package io.github.callmeiang.megaanim.client.effects;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Forma grande en pixel art (estrella, burbuja o destello) con su propia vida: crece, cambia de color por un degradado
 * y se encoge hasta desaparecer. No se vuelve transparente: los píxeles siguen nítidos, como en Cobblemon.
 *
 * <p>Se lanza con {@link #spawn} y se ajusta encadenando {@link #colors}, {@link #shape} y {@link #follow}.</p>
 */
final class MegaShapeParticle extends TextureSheetParticle {

	/** Recorrido de una partícula: posición según la parte de vida transcurrida (0 a 1). */
	interface Path {
		Vec3 at(float life);
	}

	private static final double MIN_CAMERA_DISTANCE = 1.3;

	private final SpriteSet sprites;
	private float[][] colors = {MegaColors.WHITE};
	private float size = 0.15F;
	private float growUntil = 0.15F;
	private float shrinkFrom = 0.5F;
	private Path path;

	MegaShapeParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
					  SpriteSet sprites) {
		super(level, x, y, z);
		this.sprites = sprites;
		this.xd = dx;
		this.yd = dy;
		this.zd = dz;
		this.friction = 0.86F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.lifetime = 20;
		this.quadSize = 0.0F;
		setSpriteFromAge(sprites);
	}

	/** @return la partícula, o null si el juego no la creó (p. ej. con las partículas al mínimo) */
	static MegaShapeParticle spawn(Minecraft client, SimpleParticleType type, Vec3 at, Vec3 velocity) {
		return client.particleEngine.createParticle(type, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z)
				instanceof MegaShapeParticle shape ? shape : null;
	}

	/** Degradado de color a lo largo de su vida. */
	MegaShapeParticle colors(float[]... gradient) {
		colors = gradient;
		applyLook(0.0F);
		return this;
	}

	/**
	 * @param ticks      cuánto vive
	 * @param halfWidth  medio ancho en bloques cuando es más grande
	 * @param growUntil  parte de la vida (0 a 1) en la que termina de crecer
	 * @param shrinkFrom parte de la vida en la que empieza a encoger
	 */
	MegaShapeParticle shape(int ticks, float halfWidth, float growUntil, float shrinkFrom) {
		this.lifetime = Math.max(1, ticks);
		this.size = halfWidth;
		this.growUntil = growUntil;
		this.shrinkFrom = shrinkFrom;
		applyLook(0.0F);
		return this;
	}

	/** Sigue un recorrido en vez de moverse por su velocidad. */
	MegaShapeParticle follow(Path path) {
		this.path = path;
		return this;
	}

	@Override
	public void tick() {
		super.tick(); // guarda la posición anterior y cuenta la edad
		if (removed) {
			return;
		}
		float life = (float) age / lifetime;
		if (path != null) {
			Vec3 next = path.at(life);
			setPos(next.x, next.y, next.z);
		}
		setSpriteFromAge(sprites);
		applyLook(life);
	}

	private void applyLook(float life) {
		float[] color = MegaColors.gradient(colors, life);
		setColor(color[0], color[1], color[2]);
		float grown = growUntil <= 0.0F ? 1.0F : Mth.clamp((life + 1.0F / lifetime) / growUntil, 0.0F, 1.0F);
		float left = shrinkFrom >= 1.0F ? 1.0F : Mth.clamp((1.0F - life) / (1.0F - shrinkFrom), 0.0F, 1.0F);
		quadSize = size * grown * left;
	}

	/** Pegada a la cámara taparía la pantalla entera: ahí no se dibuja. */
	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		if (camera.getPosition().distanceToSqr(x, y, z) > MIN_CAMERA_DISTANCE * MIN_CAMERA_DISTANCE) {
			super.render(buffer, camera, partialTick);
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}

	/** Brilla igual a oscuras. */
	@Override
	protected int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}
}
