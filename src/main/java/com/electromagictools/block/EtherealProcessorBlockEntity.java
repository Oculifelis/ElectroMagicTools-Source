package com.electromagictools.block;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.electromagictools.ElectroMagicTools;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import org.jspecify.annotations.Nullable;

/**
 * Ethereal Processor: smelts ores and clusters at a magical yield, no power needed. Input goes in from the top,
 * output and the occasional bonus come out of the sides and bottom.
 */
public class EtherealProcessorBlockEntity extends BlockEntity {
    /** What it takes: ores, raw ores and Thaumaturge clusters unless a pack changes the tag. */
    public static final TagKey<Item> PROCESSABLE = TagKey.create(Registries.ITEM, ElectroMagicTools.id("ethereal_processable"));
    private static final int INPUT = 0;
    private static final int OUTPUT = 1;
    private static final int BONUS = 2;

    private final EMTDataMaps.@Nullable Processor spec;
    private final Slots slots = new Slots();
    private final ResourceHandler<ItemResource> top = RangedResourceHandler.ofSingleIndex(slots, INPUT);
    private final ResourceHandler<ItemResource> sides = RangedResourceHandler.of(slots, OUTPUT, BONUS + 1);
    private int progress;

    public EtherealProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(EMTRegistry.ETHEREAL_PROCESSOR_BE.get(), pos, state);
        spec = EMTDataMaps.processor(state.typeHolder());
    }

    public ResourceHandler<ItemResource> items(@Nullable Direction side) {
        return side == Direction.UP ? top : sides;
    }

    boolean accepts(ItemStack stack) {
        return stack.is(PROCESSABLE) && result(stack).isPresent();
    }

    void insert(ItemStack held) {
        ItemStack in = slots.get(INPUT);
        if (in.isEmpty()) {
            slots.put(INPUT, held.split(held.getCount()));
        } else if (ItemStack.isSameItemSameComponents(in, held)) {
            int moved = Math.min(held.getCount(), in.getMaxStackSize() - in.getCount());
            in.grow(moved);
            held.shrink(moved);
            setChanged();
        }
    }

    void takeAll(Player player) {
        for (int i = OUTPUT; i <= BONUS; i++) {
            if (!slots.get(i).isEmpty()) {
                player.getInventory().placeItemBackInInventory(slots.get(i));
                slots.put(i, ItemStack.EMPTY);
            }
        }
    }

    private Optional<ItemStack> result(ItemStack input) {
        if (!(level instanceof ServerLevel server) || input.isEmpty()) {
            return Optional.empty();
        }
        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        return server.recipeAccess().getRecipeFor(RecipeType.SMELTING, recipeInput, server)
                .map(r -> r.value().assemble(recipeInput)).filter(s -> !s.isEmpty());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EtherealProcessorBlockEntity be) {
        if (be.spec == null) {
            return;
        }
        Optional<ItemStack> out = be.result(be.slots.get(INPUT)).map(s -> s.copyWithCount(s.getCount() * be.spec.multiplier()));
        boolean working = out.isPresent() && be.fits(OUTPUT, out.get());
        if (!working) {
            be.progress = 0;
        } else if (++be.progress >= be.spec.ticks()) {
            be.progress = 0;
            be.slots.get(INPUT).shrink(1);
            be.add(OUTPUT, out.get());
            if (level.getRandom().nextDouble() < be.spec.bonusChance()) {
                ItemStack bonus = new ItemStack(be.spec.bonus());
                if (be.fits(BONUS, bonus)) {
                    be.add(BONUS, bonus);
                }
            }
        }
        be.setChanged();
        FacingEntityBlock.setLit(level, pos, state, working);
    }

    private boolean fits(int slot, ItemStack stack) {
        ItemStack in = slots.get(slot);
        return in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() + stack.getCount() <= in.getMaxStackSize();
    }

    private void add(int slot, ItemStack stack) {
        ItemStack in = slots.get(slot);
        if (in.isEmpty()) {
            slots.put(slot, stack);
        } else {
            in.grow(stack.getCount());
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            for (int i = 0; i < slots.size(); i++) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, slots.get(i));
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        slots.serialize(out);
        out.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        slots.deserialize(in);
        progress = in.getIntOr("Progress", 0);
    }

    private final class Slots extends ItemStacksResourceHandler {
        Slots() {
            super(3);
        }

        ItemStack get(int index) {
            return stacks.get(index);
        }

        void put(int index, ItemStack stack) {
            stacks.set(index, stack);
            setChanged();
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return index == INPUT && accepts(resource.toStack(1));
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
        }
    }
}
