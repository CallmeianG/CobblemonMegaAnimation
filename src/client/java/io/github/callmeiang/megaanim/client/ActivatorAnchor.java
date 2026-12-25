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
	/** Teraesfera: en el puño de cada mano ({@link TeraOrbPath}). Siguen también la flexión del codo. */
	ORB_RIGHT_HAND("rightArm", -5.0F, 2.0F, 0.0F, -1.0F, 11.0F, -1.0F),
	ORB_LEFT_HAND("leftArm", 5.0F, 2.0F, 0.0F, 1.0F, 11.0F, -1.0F),
	/** Flecha de cristal del Omniaro: apoyada en la mano derecha, con el brazo estirado. */
	ARROW("rightArm", -5.0F, 2.0F, 0.0F, -1.0F, 14.0F, -1.0F),
	RIGHT_LEG("rightLeg", -1.9F, 12.0F, 0.0F, 0.0F, 1.5F, -3.0F),
	NECKLACE("torso", 0.0F, 0.0F, 0.0F, 0.0F, 5.0F, -3.0F),
	GLASSES("head", 0.0F, 0.0F, 0.0F, -3.0F, -5.0F, -4.5F),
	TIARA("head", 0.0F, 0.0F, 0.0F, 2.5F, -8.0F, -3.5F);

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

	/** Mega Showdown dibuja sus accesorios sobre el brazo sin doblar; la esfera, en cambio, va en la mano de verdad. */
	boolean followsElbow() {
		return this == ORB_RIGHT_HAND || this == ORB_LEFT_HAND;
	}

	/** @return la parte que lleva el activador en esa animación, o {@code null} si no se sabe */
	public static ActivatorAnchor of(ResourceLocation animation) {
		if (!animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return null;
		}
		return switch (animation.getPath()) {
			case "mega_bracelet", "bracelet_cross", "bracelet_lunge", "bracelet_turn", "mega_ring", "korrina_glove", "may_bracelet", "brendan_mega_cuff" -> LEFT_WRIST;
			case "omni_ring_mega", "omni_ring_tera" -> RIGHT_WRIST;
			case "lysandre_ring" -> LEFT_HAND;
			case "zinnia_mega_anklet" -> RIGHT_LEG;
			case "archie_anchor", "diantha_mega_charm" -> NECKLACE;
			case "maxie_glasses" -> GLASSES;
			case "lisia_mega_tiara" -> TIARA;
			default -> null;
		};
	}
}
