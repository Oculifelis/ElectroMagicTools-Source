package com.electromagictools.block;

import com.electromagictools.EMTRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Electrified nitor: a light source you walk through, crackling with sparks. Right-clicking a placed nitor block
 * with any FE item holding at least {@link #COST} FE turns it into one.
 */
public class ElectricCloudBlock extends Block {
    /** The original's 256 EU. */
    public static final int COST = 256 * 8;
    private static final VoxelShape SHAPE = Block.box(5, 5, 5, 11, 11, 11);

    public ElectricCloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(ElectricCloudBlock::new);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, (random.nextDouble() - 0.5) * 0.4, (random.nextDouble() - 0.5) * 0.4,
                (random.nextDouble() - 0.5) * 0.4);
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WITCH, x + (random.nextDouble() - 0.5) * 0.25, y, z + (random.nextDouble() - 0.5) * 0.25, 0, 0.02, 0);
        }
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockState state = level.getBlockState(event.getPos());
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("thaumaturge") || !id.getPath().startsWith("nitor_")) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (held.isEmpty()) {
            return;
        }
        int slot = event.getEntity().getInventory().getSelectedSlot();
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        EnergyHandler handler = ItemAccess.forPlayerSlot(event.getEntity(), slot).getCapability(Capabilities.Energy.ITEM);
        if (handler == null) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            if (handler.extract(COST, tx) < COST) {
                return;
            }
            tx.commit();
        }
        level.setBlockAndUpdate(event.getPos(), EMTRegistry.ELECTRIC_CLOUD.get().defaultBlockState());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
