package io.github.callmeiang.megaanim.client.config;

import io.github.callmeiang.megaanim.admin.ViewSetting;
import io.github.callmeiang.megaanim.battleend.Outcome;
import io.github.callmeiang.megaanim.client.ServerControl;
import io.wispforest.owo.config.Option;
import io.wispforest.owo.config.ui.ConfigScreen;
import io.wispforest.owo.config.ui.OptionComponentFactory;
import io.wispforest.owo.config.ui.OptionComponents;
import io.wispforest.owo.config.ui.component.ConfigToggleButton;
import io.wispforest.owo.config.ui.component.OptionValueProvider;
import io.wispforest.owo.config.ui.component.SearchAnchorComponent;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.parsing.UIModel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * La pantalla de ajustes de owo, con dos diferencias:
 *
 * <ul>
 *   <li>La animación de victoria y la de derrota no se escriben, se eligen en otra pantalla ({@link BattleEndScreen}) que
 *       abre un botón.</li>
 *   <li>Lo que restringe el servidor ({@link ServerControl}) sale bloqueado. Y lo que cambie un operador con ella abierta
 *       se ve al momento: owo guarda al cerrar lo que marquen los botones, y si no se perdería.</li>
 * </ul>
 */
final class MegaAnimConfigScreen extends ConfigScreen {

	/** La última que se abrió; puede estar debajo de {@link BattleEndScreen}. */
	private static WeakReference<MegaAnimConfigScreen> last = new WeakReference<>(null);

	private final List<Runnable> switches = new ArrayList<>();
	private final Map<Outcome, Runnable> refresh = new EnumMap<>(Outcome.class);

	MegaAnimConfigScreen(MegaAnimConfig config, Screen parent) {
		super(DEFAULT_MODEL_ID, config, parent);
		for (Outcome outcome : Outcome.values()) {
			Option<String> choice = config.battleEnd.choice(outcome);
			OptionComponentFactory<String> factory = (model, option) -> choiceButton(model, option, outcome);
			extraFactories.put(option -> option == choice, factory);
		}
		for (ViewSetting setting : ViewSetting.all()) {
			Option<Boolean> toggle = config.option(setting.option(), setting.group());
			OptionComponentFactory<Boolean> factory = (model, option) -> toggleButton(model, option, setting);
			extraFactories.put(option -> option == toggle, factory);
		}
		last = new WeakReference<>(this);
	}

	/** Lleva a los botones de la pantalla abierta lo que acaba de cambiar o restringir el servidor. */
	static void refreshOpen() {
		MegaAnimConfigScreen screen = last.get();
		if (screen != null) {
			screen.switches.forEach(Runnable::run);
		}
	}

	private OptionComponentFactory.Result<FlowLayout, ConfigToggleButton> toggleButton(UIModel model, Option<Boolean> option,
																						 ViewSetting setting) {
		OptionComponentFactory.Result<FlowLayout, ConfigToggleButton> row = OptionComponents.createToggleButton(model, option);
		ConfigToggleButton toggle = row.optionProvider();
		ButtonComponent reset = row.baseComponent().childById(ButtonComponent.class, "reset-button");
		Runnable update = () -> {
			boolean restricted = ServerControl.restricts(setting.option(), setting.group());
			toggle.enabled(option.value()); // también le devuelve su texto
			toggle.active = !restricted;
			reset.active = !restricted && !option.value().equals(option.defaultValue());
			if (restricted) {
				toggle.setMessage(Component.translatable("megaanim.admin.menu.restricted"));
				toggle.tooltip(Component.translatable("megaanim.admin.menu.restricted.tooltip"));
			} else {
				toggle.tooltip((List<ClientTooltipComponent>) null);
			}
		};
		update.run();
		switches.add(update);
		return row;
	}

	private OptionComponentFactory.Result<FlowLayout, OptionValueProvider> choiceButton(UIModel model, Option<String> option, Outcome outcome) {
		// La misma fila que las opciones con varios valores, con otro botón.
		FlowLayout row = model.expandTemplate(FlowLayout.class, "enum-config-option",
				OptionComponents.packParameters(option.translationKey(), option.value()));
		FlowLayout controls = row.childById(FlowLayout.class, "controls-flow");
		controls.removeChild(controls.childById(ButtonComponent.class, "enum-button"));
		ButtonComponent open = Components.button(BattleEndScreen.choiceName(outcome, option.value()),
				button -> minecraft.setScreen(new BattleEndScreen(this, outcome)));
		open.sizing(Sizing.fixed(120), Sizing.fixed(20));
		controls.child(0, open);

		ButtonComponent reset = row.childById(ButtonComponent.class, "reset-button");
		Runnable update = () -> {
			open.setMessage(BattleEndScreen.choiceName(outcome, option.value()));
			reset.active = !option.value().equals(option.defaultValue());
		};
		reset.onPress(button -> {
			option.set(option.defaultValue());
			update.run();
		});
		update.run();
		refresh.put(outcome, update);
		row.child(new SearchAnchorComponent(row, option.key(),
				() -> row.childById(LabelComponent.class, "option-name").text().getString(), () -> open.getMessage().getString()));

		return new OptionComponentFactory.Result<>(row, new OptionValueProvider() {
			@Override
			public boolean isValid() {
				return true;
			}

			@Override
			public Object parsedValue() {
				return option.value(); // lo guarda la otra pantalla
			}
		});
	}

	/** También al volver de elegir una animación. */
	@Override
	protected void init() {
		super.init();
		refresh.values().forEach(Runnable::run);
	}
}
