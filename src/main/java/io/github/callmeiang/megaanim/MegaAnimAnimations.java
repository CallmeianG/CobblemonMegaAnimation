package io.github.callmeiang.megaanim;

import net.minecraft.resources.ResourceLocation;

/** Ids de las animaciones del mod. */
public final class MegaAnimAnimations {

	/**
	 * Animación de prueba. Por ahora es la que se lanza en cada mega; en la Fase 4 la animación
	 * de la mega la elegirá el selector según el activador.
	 */
	public static final ResourceLocation TEST_RAISE =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "test_raise");

	private MegaAnimAnimations() {
	}
}
