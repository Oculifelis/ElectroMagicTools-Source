package com.electromagictools.block;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.jspecify.annotations.Nullable;

/**
 * Compressed solar panels and their six infusions. The base rate, buffer and infusion come from the
 * {@code solar_panel} block data map; the infusion multipliers are the original's (see {@link EMTDataMaps.SolarMode}).
 */
public class SolarPanelBlockEntity extends BlockEntity {
    /** Aura vis the Fire-infused panel burns each second for its ×3. */
    private static final float IGNIS_VIS = 0.05f;

    private final EMTDataMaps.@Nullable SolarPanel spec;
    private final EnergyPush.Buffer energy;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(EMTRegistry.SOLAR_PANEL_BE.get(), pos, state);
        spec = EMTDataMaps.solar(state.typeHolder());
        energy = new EnergyPush.Buffer(spec != null ? spec.buffer() : 1, Integer.MAX_VALUE, this::setChanged);
    }

    public EnergyHandler energy() {
        return energy;
    }

    /** FE per tick right now; checked once a second, so Ignis drains its vis at that rate. */
    private int output(Level level, BlockPos pos) {
        EMTDataMaps.SolarPanel s = spec;
        boolean sky = level.canSeeSky(pos.above());
        boolean day = level.isBrightOutside();
        boolean rain = level.isRaining() || level.isThundering();
        boolean sun = day && sky && !rain;
        double multi = switch (s.mode()) {
            case NONE -> sun ? 1 : 0;
            case ORDO -> sky && !rain ? (day ? 2 : 0.75) : 0;
            case PERDITIO -> sky && !rain ? (day ? 0.75 : 2) : 0;
            case AER -> sun ? heightMulti(pos.getY(), false) : 0;
            case TERRA -> sun ? heightMulti(pos.getY(), true) : 0;
            case AQUA -> {
                double m = level.isThundering() ? 6 : level.isRaining() ? 3
                        : level.getFluidState(pos.above()).is(FluidTags.WATER) ? 2 : 1;
                // As the original: runs in clear sun, or by day whenever wet, and always in a thunderstorm.
                yield day && sky && !rain || m > 1 && day || m == 6 ? m : 0;
            }
            case IGNIS -> {
                boolean nether = level.dimension() == Level.NETHER;
                if (!nether && !sun) {
                    yield 0;
                }
                boolean fed = AuraHelper.drainVis(level, pos, IGNIS_VIS, true) >= IGNIS_VIS;
                if (fed) {
                    AuraHelper.drainVis(level, pos, IGNIS_VIS, false);
                }
                double m = fed ? 3 : 1;
                yield nether ? m * 2 : m;
            }
        };
        return (int) Math.round(s.output() * multi);
    }

    /** Aer: ×1 at y 5 rising to ×3 at y 220; Terra the other way round. */
    private static double heightMulti(int y, boolean inverse) {
        double t = Math.clamp((y - 5) / 215.0, 0, 1);
        return 1 + 2 * (inverse ? 1 - t : t);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity be) {
        if (be.spec == null) {
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            be.energy.add(be.output(level, pos) * 20);
        }
        EnergyPush.push(level, pos, be.energy, Integer.MAX_VALUE);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.deserialize(in);
    }
}
