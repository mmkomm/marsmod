package de.unibremen.marsmod.item;

import java.util.Optional;

import de.unibremen.marsmod.energy.SignalBeacons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A compass that points to the nearest signal beacon that is sending; a right click tells the distance. */
public class NavigationToolItem extends Item {
    private static final int INTERVAL = 20;

    public NavigationToolItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (level.getGameTime() % INTERVAL == 0) {
            LodestoneTracker target = new LodestoneTracker(
                    SignalBeacons.of(level).nearest(level, owner.blockPosition()).map(pos -> GlobalPos.of(level.dimension(), pos)), false);
            if (!target.equals(stack.get(DataComponents.LODESTONE_TRACKER))) {
                stack.set(DataComponents.LODESTONE_TRACKER, target);
            }
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            Optional<BlockPos> beacon = SignalBeacons.of(server).nearest(server, player.blockPosition());
            player.sendOverlayMessage(beacon.isPresent()
                    ? Component.translatable("message.marsmod.navigation", Math.round(Math.sqrt(beacon.get().distToCenterSqr(player.position()))))
                    : Component.translatable("message.marsmod.navigation.none"));
        }
        return InteractionResult.SUCCESS;
    }
}
