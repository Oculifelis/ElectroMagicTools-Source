package com.electromagictools.block;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.casters.ICaster;
import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Industrial Wand Charging Station: turns FE into vis. A wand or staff placed in it, by hand or hopper, fills every
 * primal at once; other rechargeable items (the vis amulet and the like) fill their single charge pool.
 */
public class WandChargerBlockEntity extends BlockEntity {
    private final EMTDataMaps.Machine spec;
    private final SimpleEnergyHandler energy;
    private final Slot slot = new Slot();

    public WandChargerBlockEntity(BlockPos pos, BlockState state) {
        super(EMTRegistry.WAND_CHARGER_BE.get(), pos, state);
        spec = EMTDataMaps.machine(state.typeHolder());
        energy = new SimpleEnergyHandler(spec.buffer(), spec.input(), 0) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                setChanged();
            }
        };
    }

    public EnergyHandler energy() {
        return energy;
    }

    public ItemStacksResourceHandler items() {
        return slot;
    }

    public ItemStack stack() {
        return slot.stack();
    }

    public void setStack(ItemStack stack) {
        slot.setStack(stack);
        setChanged();
    }

    /** Wands and staves (per-primal vis) and anything else Thaumaturge can recharge (a single charge pool). */
    static boolean chargeable(ItemStack stack) {
        return stack.getItem() instanceof ICaster || RechargeAccess.isRechargeable(stack);
    }

    /**
     * Every {@code ticks} ticks, if it holds {@code cost} FE: tops each primal of a wand up by {@code amount}
     * centivis, or a rechargeable item by {@code amount / 100} vis. FE is spent for what actually went in, so a
     * nearly full wand costs little. The original: 50,000 EU (400,000 FE) for one vis of every primal.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, WandChargerBlockEntity be) {
        if (level.getGameTime() % be.spec.ticks() != 0) {
            return;
        }
        ItemStack stack = be.stack();
        boolean working = false;
        if (!stack.isEmpty() && be.energy.getAmountAsLong() >= be.spec.cost()) {
            int full = be.spec.amount();
            double done;
            if (stack.getItem() instanceof ICaster) {
                int added = 0;
                for (var primal : TTAspects.PRIMALS) {
                    int give = Math.min(full, WandVisHelper.capacityOf(stack) - WandVisHelper.storedIn(stack, primal));
                    if (give > 0) {
                        WandVisHelper.topUpCentivis(stack, primal, give, true);
                        added += give;
                    }
                }
                done = added / (double) (full * TTAspects.PRIMALS.size());
            } else {
                done = RechargeAccess.rechargeItemBlindly(stack, null, Math.max(1, full / 100)) / (double) Math.max(1, full / 100);
            }
            if (done > 0) {
                be.energy.set((int) (be.energy.getAmountAsLong() - Math.ceil(be.spec.cost() * done)));
                be.setChanged();
                working = true;
            }
        }
        FacingEntityBlock.setLit(level, pos, state, working);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !stack().isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out);
        slot.serialize(out);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.deserialize(in);
        slot.deserialize(in);
    }

    private final class Slot extends ItemStacksResourceHandler {
        Slot() {
            super(1);
        }

        ItemStack stack() {
            return stacks.get(0);
        }

        void setStack(ItemStack stack) {
            stacks.set(0, stack);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return chargeable(resource.toStack(1));
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
        }
    }
}
