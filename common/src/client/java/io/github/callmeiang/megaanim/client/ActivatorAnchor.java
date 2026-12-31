package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;

/**
 * Parte del cuerpo que lleva el activador en cada animación del mod, para que la esfera de luz la siga
 * ({@link AnimationPlayer#anchorPosition}). Las animaciones de otros packs no tienen: su esfera se queda en
 * {@code activator_position}.
 *
 * <p>Medidas en píxeles del modelo de jugador: X hacia su izquierda, Y hacia abajo, Z hacia atrás.</p>
 */
public enum ActivatorAnchor {

	/** Pulseras, aros y guante: Mega Showdown los pone en la muñeca izquierda. */
	LEFT_WRIST("leftArm", 5.0F, 2.0F, 0.0F, 1.0F, 8.5F, 0.0F),
	/** Omniaro: Mega Showdown lo pone en la muñeca del brazo principal (el derecho, salvo en zurdos). */
	RIGHT_WRIST("rightArm", -5.0F, 2.0F, 0.0F, -1.0F, 8.5F, 0.0F),
	/** Anillo de Lysandre: en la mano, más abajo que las pulseras. */
	LEFT_HAND("leftArm", 5.0F, 2.0F, 0.0F, 1.0F, 10.0F, 0.0F),
	/** Teraesfera: en el puño de cada mano ({@link TeraOrbPath}). */
	ORB_RIGHT_HAND("rightArm", -5.0F, 2.0F, 0.0F, -1.0F, 11.0F, -1.0F),
	ORB_LEFT_HAND("leftArm", 5.0F, 2.0F, 0.0F, 1.0F, 11.0F, -1.0F),
	/** Flecha de cristal del Omniaro: apoyada en la mano derecha, con el brazo estirado. */
	ARROW("rightArm", -5.0F, 2.0F, 0.0F, -1.0F, 14.0F, -1.0F),
	RIGHT_LEG("rightLeg", -1.9F, 12.0F, 0.0F, 0.0F, 1.5F, -3.0F),
	/** Cadera y pie derechos, con la rodilla estirada: la chilena del Dinamax. */
	RIGHT_HIP("rightLeg", -1.9F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F),
	RIGHT_FOOT("rightLeg", -1.9F, 12.0F, 0.0F, 0.0F, 12.0F, -1.0F),
	SHOULDERS("torso", 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F),
	NECKLACE("torso", 0.0F, 0.0F, 0.0F, 0.0F, 5.0F, -3.0F),
	GLASSES("head", 0.0F, 0.0F, 0.0F, -3.0F, -5.0F, -4.5F),
	TIARA("head", 0.0F, 0.0F, 0.0F, 2.5F, -8.0F, -3.5F),
	/** Sin activador, para los efectos de victorias y derrotas. */
	RIGHT_EYE("head", 0.0F, 0.0F, 0.0F, -2.0F, -3.5F, -4.5F),
	LEFT_EYE("head", 0.0F, 0.0F, 0.0F, 2.0F, -3.5F, -4.5F),
	HEAD_TOP("head", 0.0F, 0.0F, 0.0F, 0.0F, -10.0F, 0.0F),
	CHEST("torso", 0.0F, 0.0F, 0.0F, 0.0F, 6.0F, 0.0F);

	/** Nombre de la parte en playerAnimator. */
	final String part;
	/** Dónde gira esa parte. */
	final float pivotX;
	final float pivotY;
	final float pivotZ;
	/** Centro del accesorio respecto a ese punto, con la parte sin girar. */
	final float x;
	final float y;
	final float z;

	ActivatorAnchor(String part, float pivotX, float pivotY, float pivotZ, float x, float y, float z) {
		this.part = part;
		this.pivotX = pivotX;
		this.pivotY = pivotY;
		this.pivotZ = pivotZ;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/** Lo que va en el antebrazo o en la mano sigue también el codo ({@link WristAccessories} hace lo mismo con el dibujo). */
	boolean followsElbow() {
		return part.endsWith("Arm");
	}

	/** @return la parte que lleva el activador en esa animación, o {@code null} si no se sabe */
	public static ActivatorAnchor of(ResourceLocation animation) {
		if (!animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return null;
		}
		return switch (animation.getPath()) {
			case "mega_bracelet", "bracelet_cross", "bracelet_lunge", "bracelet_turn", "mega_ring", "korrina_glove", "may_bracelet", "brendan_mega_cuff" -> LEFT_WRIST;
			case "omni_ring_mega", "omni_ring_tera", "omni_ring_dynamax" -> RIGHT_WRIST;
			case "lysandre_ring" -> LEFT_HAND;
			case "zinnia_mega_anklet" -> RIGHT_LEG;
			case "archie_anchor", "diantha_mega_charm" -> NECKLACE;
			case "maxie_glasses" -> GLASSES;
			case "lisia_mega_tiara" -> TIARA;
			// Un baile por tipo y por cristal ({@code z_fire}, {@code omni_ring_z_fire}...).
			default -> animation.getPath().startsWith("omni_ring_z_") ? RIGHT_WRIST
					: animation.getPath().startsWith("z_") ? LEFT_WRIST : null;
		};
	}
}
