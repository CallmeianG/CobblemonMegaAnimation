package io.github.callmeiang.megaanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Hace girar el Omniaro alrededor de la muñeca mientras se elige la mecánica ({@link OmniDial}).
 *
 * <p>El Omniaro lo dibuja Mega Showdown. Aquí no se toca su código: se toma el dibujador que registró en Accessories,
 * se envuelve en uno que gira el aro sobre el eje del antebrazo y luego le llama para que lo dibuje como siempre.</p>
 *
 * <p>Parte frágil: para que el cambio valga sin recargar los recursos, llama a
 * {@link AccessoriesRendererRegistry#onReload()}, que Accessories marca como interno. Si algo falla, el aro se dibuja
 * como siempre, sin girar.</p>
 */
public final class OmniRingSpin {

	private static final ResourceLocation OMNI_RING = ResourceLocation.fromNamespaceAndPath("mega_showdown", "omni_ring");
	/** Centro del brazo respecto a su pivote, en píxeles del modelo, hacia fuera del cuerpo. */
	private static final float ARM_CENTER_X = 1.0F;

	private static boolean wrapped;

	private OmniRingSpin() {
	}

	/** Envuelve el dibujador en cuanto Accessories lo tenga cargado (tras la primera carga de recursos). */
	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> wrapOnce());
	}

	private static void wrapOnce() {
		if (wrapped) {
			return;
		}
		AccessoryRenderer original = AccessoriesRendererRegistry.getRenderer(OMNI_RING);
		if (original == null) {
			return; // aún no se ha cargado
		}
		wrapped = true;
		if (original instanceof Spinning) {
			return;
		}
		try {
			AccessoriesRendererRegistry.registerRenderer(OMNI_RING, () -> new Spinning(original));
			AccessoriesRendererRegistry.onReload();
			MegaAnimMod.LOGGER.info("Omniaro: el aro girará en la ruleta.");
		} catch (RuntimeException | LinkageError e) {
			MegaAnimMod.LOGGER.warn("Omniaro: no se pudo preparar el giro del aro; se dibuja sin girar.", e);
		}
	}

	/** Dibujador de Mega Showdown con el giro de la ruleta delante. */
	private static final class Spinning implements AccessoryRenderer {

		private final AccessoryRenderer original;

		private Spinning(AccessoryRenderer original) {
			this.original = original;
		}

		@Override
		public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
													EntityModel<M> model, MultiBufferSource multiBufferSource, int light,
													float limbSwing, float limbSwingAmount, float partialTicks,
													float ageInTicks, float netHeadYaw, float headPitch) {
			LivingEntity entity = reference.entity();
			float angle = entity instanceof AbstractClientPlayer player ? OmniDial.angle(player, partialTicks) : 0.0F;
			if (angle == 0.0F || !(model instanceof HumanoidModel<?> humanoid)) {
				original.render(stack, reference, matrices, model, multiBufferSource, light, limbSwing, limbSwingAmount,
						partialTicks, ageInTicks, netHeadYaw, headPitch);
				return;
			}
			matrices.pushPose();
			spinAroundForearm(matrices, humanoid, entity.getMainArm(), angle);
			original.render(stack, reference, matrices, model, multiBufferSource, light, limbSwing, limbSwingAmount,
					partialTicks, ageInTicks, netHeadYaw, headPitch);
			matrices.popPose();
		}

		/**
		 * Gira lo que se dibuje después alrededor del eje del brazo principal (Mega Showdown pone ahí el Omniaro). El
		 * eje sale de la pose del brazo en este fotograma, ya con la animación aplicada.
		 */
		private static void spinAroundForearm(PoseStack matrices, HumanoidModel<?> model, HumanoidArm side, float degrees) {
			ModelPart arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
			Quaternionf pose = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot);
			Vector3f axis = pose.transform(new Vector3f(0.0F, 1.0F, 0.0F));
			float outward = side == HumanoidArm.RIGHT ? -ARM_CENTER_X : ARM_CENTER_X;
			Vector3f center = pose.transform(new Vector3f(outward, 0.0F, 0.0F)).add(arm.x, arm.y, arm.z).div(16.0F);
			matrices.translate(center.x, center.y, center.z);
			matrices.mulPose(new Quaternionf().rotateAxis((float) Math.toRadians(degrees), axis));
			matrices.translate(-center.x, -center.y, -center.z);
		}

		@Override
		public boolean shouldRender(boolean isRendering) {
			return original.shouldRender(isRendering);
		}

		@Override
		public boolean shouldRenderInFirstPerson(HumanoidArm arm, ItemStack stack, SlotReference reference) {
			return original.shouldRenderInFirstPerson(arm, stack, reference);
		}

		@Override
		public <M extends LivingEntity> void renderOnFirstPerson(HumanoidArm arm, ItemStack stack,
																 SlotReference reference, PoseStack matrices,
																 EntityModel<M> model, MultiBufferSource multiBufferSource,
																 int light) {
			original.renderOnFirstPerson(arm, stack, reference, matrices, model, multiBufferSource, light);
		}
	}
}
