package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

/**
 * Chispa de la Mega Evolución: una estrella que brilla con luz propia, se encoge (los 4 fotogramas de la textura van
 * de grande a punto) y se desvanece al final. Cada una toma un color de {@link MegaColors}.
 */
final class MegaSparkParticle extends TextureSheetParticle {

	/** Parte final de la vida en la que se desvanece. */
	private static final float FADE_FROM = 0.6F;

	private final SpriteSet sprites;

	MegaSparkParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
					  SpriteSet sprites) {
		// El constructor de 3 coordenadas no añade velocidad al azar: la fija quien la lanza.
		super(level, x, y, z);
		this.sprites = sprites;
		this.xd = dx;
		this.yd = dy;
		this.zd = dz;
		this.friction = 0.88F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.lifetime = 14 + random.nextInt(8);
		this.quadSize = 0.12F + random.nextFloat() * 0.06F;
		float[] color = MegaColors.random(random);
		setColor(color[0], color[1], color[2]);
		setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		if (removed) {
			return;
		}
		setSpriteFromAge(sprites);
		float life = (float) age / lifetime;
		setAlpha(life < FADE_FROM ? 1.0F : 1.0F - (life - FADE_FROM) / (1.0F - FADE_FROM));
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	/** Brilla igual a oscuras. */
	@Override
	protected int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}
}
