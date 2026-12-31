package io.github.callmeiang.megaanim.admin;

import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Un interruptor del menú de ajustes: una opción en un apartado, o la general.
 *
 * @param group apartado, o {@code null} si es el ajuste general
 */
public record ViewSetting(ViewOption option, AnimationGroup group) {

	private static final String GENERAL = "general";
	private static final int MAX_ID = 64;
	private static final int MAX_COUNT = 64;

	/** Los apartados con ajustes propios, en el orden del menú. */
	public static final List<AnimationGroup> SECTIONS = List.of(AnimationGroup.MEGA, AnimationGroup.TERA, AnimationGroup.DYNAMAX,
			AnimationGroup.Z_MOVE, AnimationGroup.OMNI_RING, AnimationGroup.BATTLE_END);

	/** Viajan por su nombre; los que esta versión no conozca se ignoran. */
	public static final StreamCodec<ByteBuf, Set<ViewSetting>> SET_CODEC = ByteBufCodecs.stringUtf8(MAX_ID)
			.apply(ByteBufCodecs.list(MAX_COUNT))
			.map(ViewSetting::parse, settings -> settings.stream().map(ViewSetting::id).toList());

	public ViewSetting {
		Objects.requireNonNull(option);
	}

	/** @return todos los interruptores del menú, los generales primero */
	public static List<ViewSetting> all() {
		List<ViewSetting> all = new ArrayList<>();
		for (ViewOption option : ViewOption.values()) {
			all.add(new ViewSetting(option, null));
		}
		for (AnimationGroup group : SECTIONS) {
			for (ViewOption option : ViewOption.values()) {
				all.add(new ViewSetting(option, group));
			}
		}
		return all;
	}

	public String id() {
		return option.id() + "/" + (group == null ? GENERAL : group.id());
	}

	public static Set<ViewSetting> parse(List<String> ids) {
		return ids.stream().map(ViewSetting::parse).flatMap(Optional::stream).collect(Collectors.toCollection(HashSet::new));
	}

	private static Optional<ViewSetting> parse(String id) {
		for (ViewOption option : ViewOption.values()) {
			if (id.equals(option.id() + "/" + GENERAL)) {
				return Optional.of(new ViewSetting(option, null));
			}
			for (AnimationGroup group : AnimationGroup.values()) {
				if (id.equals(option.id() + "/" + group.id())) {
					return Optional.of(new ViewSetting(option, group));
				}
			}
		}
		return Optional.empty();
	}

	/**
	 * Si esta lista de restricciones alcanza a un interruptor. Se guardan por apartado ({@link Restrictions}), así que el
	 * general solo está restringido cuando lo están todos.
	 */
	public static boolean restricts(Set<ViewSetting> restrictions, ViewOption option, AnimationGroup group) {
		if (group != null) {
			return restrictions.contains(new ViewSetting(option, group));
		}
		for (AnimationGroup each : AnimationGroup.values()) {
			if (!restrictions.contains(new ViewSetting(option, each))) {
				return false;
			}
		}
		return true;
	}
}
