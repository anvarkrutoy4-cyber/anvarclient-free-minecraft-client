package dev.anvar.client.module;

import dev.anvar.client.module.impl.combat.*;
import dev.anvar.client.module.impl.hud.*;
import dev.anvar.client.module.impl.misc.*;
import dev.anvar.client.module.impl.movement.*;
import dev.anvar.client.module.impl.player.*;
import dev.anvar.client.module.impl.render.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public void init() {
        // Combat Helpers
        register(new TargetHUDModule());
        register(new ReachDisplayModule());
        register(new ComboCounterModule());
        register(new TotemCounterModule());
        register(new AttackCooldownModule());
        register(new LowHealthAlertModule());

        // HUD
        register(new WatermarkModule());
        register(new ArrayListModule());
        register(new CoordsHUDModule());
        register(new KeystrokesModule());
        register(new ArmorHUDModule());
        register(new PotionHUDModule());

        // Render / Visuals
        register(new FullbrightModule());
        register(new ZoomModule());
        register(new CustomFOVModule());
        register(new NoHurtCamModule());
        register(new TimeChangerModule());
        register(new NoWeatherModule());
        register(new AntiBlindModule());

        // Movement
        register(new ToggleSprintModule());
        register(new NoJumpDelayModule());

        // Player
        register(new AutoRespawnModule());
        register(new FastPlaceModule());
        register(new DeathCoordsModule());

        // Misc
        register(new ClickGuiModule());
        register(new BetterChatModule());
        register(new FPSBoostModule());
    }

    private void register(Module module) { modules.add(module); }
    public List<Module> getModules() { return modules; }

    public List<Module> getByCategory(Category category) {
        return modules.stream().filter(m -> m.getCategory() == category).collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T getModule(Class<T> clazz) {
        for (Module module : modules) {
            if (clazz.isInstance(module)) return (T) module;
        }
        return null;
    }

    public void onTick() {
        for (Module module : modules) {
            if (module.isEnabled()) module.onTick();
        }
    }
}
