package io.github.callmeiang.megaanim;

import net.minecraft.resources.ResourceLocation;

/** Ids de las animaciones del mod. */
public final class MegaAnimAnimations {

	/**
	 * Animación de prueba de ejes (5 s): comprueba en el juego el sentido de los giros de brazo, codo, cabeza y
	 * cuerpo. No se lanza en las megas; se prueba a mano con {@code /megaanim test megaanim:test_axes}.
	 * Solo existe en desarrollo: {@code build.gradle} la excluye del jar publicado.
	 */
	public static final ResourceLocation TEST_AXES =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "test_axes");

	/** Animación por defecto, para activadores sin animación propia (y respaldo del selector). */
	public static final ResourceLocation MEGA_BRACELET =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "mega_bracelet");

	private MegaAnimAnimations() {
	}
}
