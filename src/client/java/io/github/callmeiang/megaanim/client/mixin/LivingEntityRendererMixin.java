package io.github.callmeiang.megaanim.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.callmeiang.megaanim.client.BattleEndVisibility;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SÉPTIMO MIXIN DEL PROYECTO (solo cliente). Se salta las capas del jugador que estorban en las victorias y derrotas: lo
 * que lleva en las manos y, en las animaciones personalizadas, los accesorios. Cuáles, lo decide
 * {@link BattleEndVisibility}.
 *
 * <p>Va en el bucle de Minecraft que dibuja las capas, no en el código de Accessories.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

	@WrapWithCondition(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"))
	private boolean megaanim$skipLayer(RenderLayer<?, ?> layer, PoseStack matrices, MultiBufferSource buffers, int light, Entity entity,
									   float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
		return !BattleEndVisibility.hides(entity, layer);
	}
}
