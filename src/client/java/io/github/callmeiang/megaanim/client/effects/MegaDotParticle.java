package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;

/**
 * Un punto de luz controlado desde fuera. Con muchos de ellos se forman la esfera del activador ({@link OrbEffect}) y
 * el emblema ({@link EmblemEffect}).
 *
 * <p>No se mueve solo: quien lo controla lo coloca cada tick ({@link #place}) y le da color, tamaño y opacidad
 * ({@link #look}). Al final se le despide ({@link #dismiss}): sale disparado con la velocidad indicada y se apaga.
 * Si deja de recibir {@link #place} unos ticks (por ejemplo, porque el efecto se cortó), se apaga solo.</p>
 */
final class MegaDotParticle extends TextureSheetParticle {

	private static final int ORPHAN_TICKS = 3;

	private int ticksWithoutPlace;
	private float baseAlpha = 1.0F;
	/** Duración del apagado al despedirlo, o -1 si sigue activo. */
	private int fadeTicks = -1;
	private int fadeLeft;

	MegaDotParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z);
		pickSprite(sprites);
		this.hasPhysics = false;
		this.gravity = 0.0F;
		this.friction = 1.0F;
		this.lifetime = 20 * 120; // tope de seguridad; normalmente acaba con dismiss()
		this.quadSize = 0.03F;
	}

	/** Coloca el punto y lo mantiene vivo un tick más. Despedido, ya no se mueve a mano. */
	void place(double x, double y, double z) {
		if (fadeTicks < 0) {
			setPos(x, y, z);
			ticksWithoutPlace = 0;
		}
	}

	Vec3 position() {
		return new Vec3(x, y, z);
	}

	/** Color (0 a 1), medio ancho en bloques y opacidad. */
	void look(float red, float green, float blue, float size, float opacity) {
		setColor(red, green, blue);
		quadSize = size;
		baseAlpha = opacity;
		if (fadeTicks < 0) {
			setAlpha(opacity);
		}
	}

	/** Lo suelta: sale con esa velocidad (bloques por tick), frena y se apaga en {@code ticks}. */
	void dismiss(int ticks, double dx, double dy, double dz) {
		if (fadeTicks >= 0) {
			return;
		}
		fadeTicks = Math.max(1, ticks);
		fadeLeft = fadeTicks;
		setParticleSpeed(dx, dy, dz);
		friction = 0.85F;
	}

	@Override
	public void tick() {
		super.tick();
		if (removed) {
			return;
		}
		if (fadeTicks >= 0) {
			fadeLeft--;
			setAlpha(baseAlpha * fadeLeft / fadeTicks);
			if (fadeLeft <= 0) {
				remove();
			}
		} else if (++ticksWithoutPlace > ORPHAN_TICKS) {
			dismiss(4, 0.0, 0.0, 0.0);
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	protected int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}
}
