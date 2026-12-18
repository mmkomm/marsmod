package de.unibremen.marsmod.item;

import java.util.function.Consumer;

import de.unibremen.marsmod.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** The battery as an item: the tooltip tells the charge. */
public class BatteryItem extends BlockItem {
    public BatteryItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        float charge = stack.getOrDefault(ModDataComponents.CHARGE.get(), 0.0F);
        builder.accept(Component.translatable("tooltip.marsmod.battery", Math.round(100.0F * charge)).withStyle(ChatFormatting.GRAY));
    }
}
