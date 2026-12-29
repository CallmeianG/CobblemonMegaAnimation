package io.github.callmeiang.megaanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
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

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Hace que las pulseras, los aros y el guante sigan el codo durante las animaciones.
 *
 * <p>Mega Showdown los pone en la muñeca según el giro del hombro, como si el brazo estuviera siempre estirado. Al
 * doblar el codo, la mano se va a otro sitio y el objeto se quedaba flotando. Aquí no se toca su código: se envuelve el
 * dibujador que registró y, antes de llamarlo, se añade la flexión del codo.</p>
 *
 * <p>El enlace con Accessories está en {@link AccessoryRenderHooks}.</p>
 */
public final class WristAccessories {

	/** En el brazo secundario (el izquierdo, salvo en zurdos). */
	private static final List<String> OFF_ARM = List.of(
			"mega_bracelet", "mega_bracelet_red", "mega_bracelet_yellow", "mega_bracelet_pink", "mega_bracelet_green",
			"mega_bracelet_blue", "mega_bracelet_black", "may_bracelet", "mega_ring", "lysandre_ring", "brendan_mega_cuff",
			"korrina_glove", "z_ring", "z_ring_black", "z_ring_yellow", "z_ring_green", "z_ring_blue", "z_ring_pink",
			"z_ring_red", "olivias_z_ring", "hapus_z_ring", "z_power_ring", "olivia_z_power_ring", "hapu_z_power_ring",
			"rocket_z_power_ring", "gladion_z_power_ring", "nanu_z_power_ring");
	/** En el brazo principal. */
	private static final String DYNAMAX_BAND = "dynamax_band";
	private static final String OMNI_RING = "omni_ring";

	private WristAccessories() {
	}

	public static void register() {
		OFF_ARM.forEach(item -> wrap(item, original -> new OnForearm(original, false)));
		wrap(DYNAMAX_BAND, original -> new OnForearm(original, true));
		// Primero el codo y, ya sobre el antebrazo, el giro de la ruleta.
		wrap(OMNI_RING, original -> new OnForearm(OmniRingSpin.spinning(original), true));
	}

	private static void wrap(String item, UnaryOperator<AccessoryRenderer> wrapper) {
		AccessoryRenderHooks.wrap(ResourceLocation.fromNamespaceAndPath("mega_showdown", item), wrapper);
	}

	/** Dibujador de Mega Showdown con la flexión del codo delante. */
	private static final class OnForearm implements AccessoryRenderer {

		private final AccessoryRenderer original;
		private final boolean mainArm;

		private OnForearm(AccessoryRenderer original, boolean mainArm) {
			this.original = original;
			this.mainArm = mainArm;
		}

		@Override
		public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
													EntityModel<M> model, MultiBufferSource multiBufferSource, int light,
													float limbSwing, float limbSwingAmount, float partialTicks,
													float ageInTicks, float netHeadYaw, float headPitch) {
			LivingEntity entity = reference.entity();
			Quaternionf elbow = null;
			HumanoidArm side = mainArm ? entity.getMainArm() : entity.getMainArm().getOpposite();
			if (entity instanceof AbstractClientPlayer player && model instanceof HumanoidModel<?>) {
				elbow = AnimationPlayer.elbow(player, side, partialTicks);
			}
			matrices.pushPose();
			if (elbow != null) {
				bend(matrices, side == HumanoidArm.RIGHT ? ((HumanoidModel<?>) model).rightArm : ((HumanoidModel<?>) model).leftArm, elbow);
			}
			original.render(stack, reference, matrices, model, multiBufferSource, light, limbSwing, limbSwingAmount,
					partialTicks, ageInTicks, netHeadYaw, headPitch);
			matrices.popPose();
		}

		/**
		 * Dobla por el codo lo que se dibuje después. El dibujador original aplicará la pose del brazo, así que aquí se
		 * aplica, se dobla y se deshace: queda pose · codo · (lo suyo).
		 */
		private static void bend(PoseStack matrices, ModelPart arm, Quaternionf elbow) {
			float down = AnimationPlayer.ELBOW / 16.0F;
			matrices.translate(arm.x / 16.0F, arm.y / 16.0F, arm.z / 16.0F);
			matrices.mulPose(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot));
			matrices.translate(0.0F, down, 0.0F);
			matrices.mulPose(elbow);
			matrices.translate(0.0F, -down, 0.0F);
			matrices.mulPose(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).conjugate());
			matrices.translate(-arm.x / 16.0F, -arm.y / 16.0F, -arm.z / 16.0F);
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
