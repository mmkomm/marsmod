package de.unibremen.marsmod.registry;

import de.unibremen.marsmod.MarsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The menus of the blocks with a screen. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MarsMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> BOX = box("box", 3);
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> LARGE_BOX = box("large_box", 6);

    private static DeferredHolder<MenuType<?>, MenuType<ChestMenu>> box(String name, int rows) {
        return MENUS.register(name, key -> new MenuType<>((id, inventory) ->
                new ChestMenu(rows == 3 ? ModMenus.BOX.get() : ModMenus.LARGE_BOX.get(), id, inventory, new SimpleContainer(rows * 9), rows), FeatureFlags.VANILLA_SET));
    }

    private ModMenus() {
    }
}
