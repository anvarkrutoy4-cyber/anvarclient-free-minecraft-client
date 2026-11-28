package dev.anvar.client;

import dev.anvar.client.config.ConfigManager;
import dev.anvar.client.gui.ClickGuiScreen;
import dev.anvar.client.gui.HudRenderer;
import dev.anvar.client.module.Module;
import dev.anvar.client.module.ModuleManager;
import dev.anvar.client.module.impl.combat.ComboCounterModule;
import dev.anvar.client.module.impl.combat.ReachDisplayModule;
import dev.anvar.client.module.impl.combat.TargetHUDModule;
import dev.anvar.client.module.impl.render.TimeChangerModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class AnvarClient implements ClientModInitializer {
    public static final String MOD_ID = "anvar";
    private static AnvarClient instance;

    private ModuleManager moduleManager;
    private ConfigManager configManager;
    private HudRenderer hudRenderer;
    private ClickGuiScreen clickGuiScreen;
    private KeyBinding clickGuiKey;
    private final Map<Integer, Boolean> previousKeyStates = new HashMap<>();

    @Override
    public void onInitializeClient() {
        instance = this;

        this.moduleManager = new ModuleManager();
        this.moduleManager.init();

        this.configManager = new ConfigManager();
        this.configManager.load(this.moduleManager);

        this.hudRenderer = new HudRenderer();
        this.clickGuiScreen = new ClickGuiScreen();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "general"));
        this.clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.anvar.clickgui",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            category
        ));

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (context, tickCounter) ->
            hudRenderer.render(context, tickCounter)
        );

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) {
                TargetHUDModule targetHud = moduleManager.getModule(TargetHUDModule.class);
                if (targetHud != null && targetHud.isEnabled()) targetHud.onAttackEntity(entity);

                ReachDisplayModule reach = moduleManager.getModule(ReachDisplayModule.class);
                if (reach != null && reach.isEnabled()) reach.onAttackEntity(entity);

                ComboCounterModule combo = moduleManager.getModule(ComboCounterModule.class);
                if (combo != null && combo.isEnabled()) combo.onAttackEntity(entity);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (clickGuiKey.wasPressed() && client.currentScreen == null) {
                client.setScreen(clickGuiScreen);
            }

            handleModuleKeybinds(client);
            moduleManager.onTick();

            TimeChangerModule timeChanger = moduleManager.getModule(TimeChangerModule.class);
            if (timeChanger != null && timeChanger.isEnabled() && client.world != null) {
                client.world.setTime(
                    client.world.getTime(),
                    timeChanger.getTargetTime(),
                    false
                );
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> configManager.save(moduleManager));
    }

    private void handleModuleKeybinds(MinecraftClient client) {
        if (client.currentScreen != null || client.getWindow() == null) return;
        for (Module module : moduleManager.getModules()) {
            int key = module.getKeyCode();
            if (key == GLFW.GLFW_KEY_UNKNOWN) continue;
            boolean down = InputUtil.isKeyPressed(client.getWindow(), key);
            boolean wasDown = previousKeyStates.getOrDefault(key, false);
            if (down && !wasDown) {
                module.toggle();
            }
            previousKeyStates.put(key, down);
        }
    }

    public static AnvarClient getInstance() { return instance; }
    public ModuleManager getModuleManager() { return moduleManager; }
    public ConfigManager getConfigManager() { return configManager; }
    public ClickGuiScreen getClickGuiScreen() { return clickGuiScreen; }
}
