package io.github.callmeiang.megaanim.client.mixin;

import io.github.callmeiang.megaanim.client.effects.DynamaxEffects;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SEXTO MIXIN DEL PROYECTO (solo cliente). No dibuja al Pokémon mientras está dentro de la Poké Ball del Dinamax.
 *
 * <p>Es solo la imagen en este cliente: el Pokémon sigue en su sitio y en la batalla. Cuándo se oculta lo decide
 * {@link DynamaxEffects#hides}.</p>
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void megaanim$hideInBall(Entity entity, Frustum frustum, double x, double y, double z,
									 CallbackInfoReturnable<Boolean> cir) {
		if (DynamaxEffects.hides(entity)) {
			cir.setReturnValue(false);
		}
	}
}
