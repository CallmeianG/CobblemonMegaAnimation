package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import io.wispforest.accessories.client.AccessoriesRenderLayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Qué deja de dibujarse sobre un jugador mientras hace una victoria o una derrota. Es solo la imagen: no se toca su
 * inventario ni lo que lleva equipado, y vuelve en cuanto acaba la animación.
 *
 * <ul>
 *   <li><b>Lo que lleva en las manos:</b> siempre; estorba al cruzar los brazos o señalar.</li>
 *   <li><b>Los accesorios:</b> solo en las personalizadas. Las del mod están hechas con ellos en mente, pero una animación
 *       cualquiera puede mover el cuerpo de formas que los dejen descolocados.</li>
 * </ul>
 */
public final class BattleEndVisibility {

	private BattleEndVisibility() {
	}

	public static boolean hides(Entity entity, RenderLayer<?, ?> layer) {
		boolean accessories = layer instanceof AccessoriesRenderLayer<?, ?>;
		if (!(entity instanceof AbstractClientPlayer player) || !accessories && !(layer instanceof ItemInHandLayer<?, ?>)) {
			return false;
		}
		ResourceLocation animation = AnimationPlayer.currentAnimation(player);
		if (animation == null) {
			return false;
		}
		boolean custom = CustomAnimationFile.isCustom(animation);
		return custom || !accessories && CustomAnimationFile.outcomeOf(animation).isPresent();
	}
}
