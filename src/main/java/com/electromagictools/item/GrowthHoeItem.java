package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Electric Hoe of Growth: tills the 3x3 around the clicked block for {@code cost} FE a block, and anywhere it
 * cannot till it works as bone meal for {@code special_cost} FE, without using any bone meal.
 */
public class GrowthHoeItem extends ElectricToolItem {
    public GrowthHoeItem(Properties properties) {
        super(properties, Set.of(ItemAbilities.HOE_TILL));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        BlockPos origin = context.getClickedPos();
        if (till(context, origin, true) != null) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 0, 1))) {
                BlockState tilled = till(context, pos, false);
                if (tilled == null || !ElectricItems.use(stack)) {
                    continue;
                }
                level.setBlock(pos, tilled, Block.UPDATE_ALL_IMMEDIATE);
            }
            level.playSound(null, origin, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }
        EMTDataMaps.ElectricItem spec = ElectricItems.spec(stack);
        if (ElectricItems.energy(stack) < spec.specialCost()) {
            return InteractionResult.PASS;
        }
        // A throwaway stack, so no real bone meal is spent.
        if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, origin, player)) {
            if (!level.isClientSide()) {
                ElectricItems.use(stack, spec.specialCost());
                level.levelEvent(1505, origin, 15);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** The farmland (or path) this block would turn into, or null if it cannot be tilled from above. */
    private static BlockState till(UseOnContext context, BlockPos pos, boolean simulate) {
        Level level = context.getLevel();
        if (!level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        UseOnContext at = new UseOnContext(level, context.getPlayer(), context.getHand(), context.getItemInHand(),
                new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false));
        return level.getBlockState(pos).getToolModifiedState(at, ItemAbilities.HOE_TILL, simulate);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        ElectricItems.tooltip(stack, builder);
    }
}
