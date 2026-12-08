package io.github.callmeiang.megaanim.client.mixin;

import io.github.callmeiang.megaanim.client.camera.CinematicCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SEGUNDO MIXIN DEL PROYECTO (solo cliente). Frágil: depende de cómo coloca la cámara Minecraft.
 *
 * <p>Minecraft no tiene API para mover la cámara. Al final de {@code Camera.setup}, y solo mientras
 * {@code CinematicCamera} está activa, recoloca la cámara girada alrededor del jugador local.
 * Se aleja con la misma lógica de choque con bloques que la vista F5.</p>
 *
 * <p>Sin {@code require = 0}: el objetivo es vanilla y estable en 1.21.1. Si se rompe al actualizar,
 * ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

	/** Distancia de la vista en tercera persona de Minecraft, antes de escalar y de chocar. */
	private static final float MEGAANIM$DISTANCE = 4.0F;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 pos);

	@Shadow
	protected abstract void move(float zoom, float dy, float dx);

	@Shadow
	private float getMaxZoom(float zoom) {
		throw new AssertionError();
	}

	@Inject(method = "setup", at = @At("TAIL"))
	private void megaanim$orbit(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
			float partialTick, CallbackInfo ci) {
		if (!CinematicCamera.isActive() || entity != Minecraft.getInstance().player) {
			return;
		}
		CinematicCamera.Orbit orbit = CinematicCamera.orbit(partialTick);
		float scale = entity instanceof LivingEntity living ? living.getScale() : 1.0F;

		// El orden importa: getMaxZoom usa la posición y la orientación actuales de la cámara.
		setPosition(entity.getEyePosition(partialTick));
		setRotation(orbit.yaw(), orbit.pitch());
		move(-getMaxZoom(MEGAANIM$DISTANCE * scale), 0.0F, 0.0F);
	}
}
