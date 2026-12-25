package io.github.callmeiang.megaanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * La Teraesfera sale del cinturón: Mega Showdown la dibuja ahí y, mientras dura la animación, este dibujador la quita en
 * cuanto la mano la coge. Desde ese momento la dibujan los efectos de la tera ({@code TeraEffects}), siguiendo su guion
 * ({@link TeraOrbPath}); al acabar la animación vuelve al cinturón.
 *
 * <p>El enlace con Accessories está en {@link AccessoryRenderHooks}.</p>
 */
public final class TeraOrbInHand {

	public static final ResourceLocation TERA_ORB = ResourceLocation.fromNamespaceAndPath("mega_showdown", "tera_orb");

	private TeraOrbInHand() {
	}

	public static void register() {
		AccessoryRenderHooks.wrap(TERA_ORB, OnBelt::new);
	}

	/** @return si la esfera ya no está en el cinturón */
	private static boolean taken(AbstractClientPlayer player, float partialTicks) {
		ResourceLocation animation = AnimationPlayer.currentAnimation(player);
		TeraOrbPath path = animation == null ? null : TeraOrbPath.of(animation);
		return path != null && path.throwsOrb() && AnimationPlayer.currentTime(player, partialTicks) >= path.grab();
	}

	/** Dibujador de Mega Showdown, salvo mientras la esfera está fuera del cinturón. */
	private static final class OnBelt implements AccessoryRenderer {

		private final AccessoryRenderer original;

		private OnBelt(AccessoryRenderer original) {
			this.original = original;
		}

		@Override
		public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
													EntityModel<M> model, MultiBufferSource multiBufferSource, int light,
													float limbSwing, float limbSwingAmount, float partialTicks,
													float ageInTicks, float netHeadYaw, float headPitch) {
			if (!(reference.entity() instanceof AbstractClientPlayer player) || !taken(player, partialTicks)) {
				original.render(stack, reference, matrices, model, multiBufferSource, light, limbSwing, limbSwingAmount,
						partialTicks, ageInTicks, netHeadYaw, headPitch);
			}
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
