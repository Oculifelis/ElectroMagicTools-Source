package com.electromagictools.block;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/**
 * Burns one aspect of essentia into FE. It draws its aspect from tubes and from jars within four blocks, keeps a few units
 * queued, burns each one over {@code burn_ticks} ticks, and pushes FE into every neighbouring FE acceptor
 * (FTB Industrial Contraptions cables and machines included). Neighbours can also pull from it.
 */
public class EssentiaGeneratorBlockEntity extends BlockEntity {
    private static final int MAX_FUEL = 64;
    private static final int SUCTION = 128;
    /** Jars this far away in any direction feed it too, like the original's 8x8x8 search. */
    private static final int JAR_RADIUS = 4;
    /** The original slept this long after failing to find essentia. */
    private static final int REFUEL_SLEEP = 40;

    private final EMTDataMaps.@Nullable EssentiaGenerator spec;
    private final SimpleEnergyHandler energy;
    private final EssentiaSink sink;
    private int fuel;
    private int burnLeft;
    private int sleep;

    public EssentiaGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(EMTRegistry.ESSENTIA_GENERATOR_BE.get(), pos, state);
        spec = EMTDataMaps.generator(state.typeHolder());
        int buffer = spec != null ? spec.buffer() : 1;
        int output = spec != null ? spec.output() : 0;
        energy = new SimpleEnergyHandler(buffer, 0, output) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                setChanged();
            }
        };
        sink = new EssentiaSink(this::accept, this::aspect, () -> fuel < MAX_FUEL ? SUCTION : 0);
    }

    public EnergyHandler energy() {
        return energy;
    }

    public EssentiaSink sink() {
        return sink;
    }

    private @Nullable Holder<IAspect> aspect() {
        if (spec == null || level == null) {
            return null;
        }
        return level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).get(spec.aspect()).orElse(null);
    }

    private int accept(Holder<IAspect> type, int count, boolean simulate) {
        if (spec == null || !type.is(spec.aspect())) {
            return 0;
        }
        int moved = Math.max(0, Math.min(count, MAX_FUEL - fuel));
        if (!simulate && moved > 0) {
            fuel += moved;
            setChanged();
        }
        return moved;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EssentiaGeneratorBlockEntity be) {
        if (be.spec == null) {
            return;
        }
        be.refuel(level, pos);
        boolean lit = be.burn();
        be.push(level, pos);
        if (state.getValue(EssentiaGeneratorBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(EssentiaGeneratorBlock.LIT, lit), 3);
        }
    }

    private void refuel(Level level, BlockPos pos) {
        if (fuel >= MAX_FUEL || --sleep > 0) {
            return;
        }
        Holder<IAspect> wanted = aspect();
        if (wanted != null && (EssentiaSink.pull(level, pos, wanted, SUCTION) != null || EssentiaSink.pullNearby(level, pos, wanted, JAR_RADIUS))) {
            fuel++;
            setChanged();
        } else {
            sleep = REFUEL_SLEEP;
        }
    }

    /** Burns the current unit; returns whether it produced anything this tick. */
    private boolean burn() {
        int perTick = Math.max(1, spec.fePerEssentia() / spec.burnTicks());
        if (burnLeft <= 0) {
            if (fuel <= 0 || energy.getAmountAsLong() + perTick > energy.getCapacityAsLong()) {
                return false;
            }
            fuel--;
            burnLeft = spec.burnTicks();
        }
        int room = (int) (energy.getCapacityAsLong() - energy.getAmountAsLong());
        if (room < perTick) {
            return false;
        }
        energy.set((int) energy.getAmountAsLong() + perTick);
        burnLeft--;
        setChanged();
        return true;
    }

    private void push(Level level, BlockPos pos) {
        EnergyPush.push(level, pos, energy, spec.output());
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out);
        out.putInt("Fuel", fuel);
        out.putInt("BurnLeft", burnLeft);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.deserialize(in);
        fuel = in.getIntOr("Fuel", 0);
        burnLeft = in.getIntOr("BurnLeft", 0);
    }
}
