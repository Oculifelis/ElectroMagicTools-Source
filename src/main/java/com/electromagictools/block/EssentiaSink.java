package com.electromagictools.block;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;

/** A tube endpoint that only takes essentia in (adapted from the Thaumic Horizons port). */
public final class EssentiaSink implements IEssentiaTransport {
    public interface Acceptor {
        int accept(Holder<IAspect> type, int count, boolean simulate);
    }

    private final Acceptor acceptor;
    private final Supplier<@Nullable Holder<IAspect>> suctionType;
    private final Supplier<Integer> suction;

    public EssentiaSink(Acceptor acceptor, Supplier<@Nullable Holder<IAspect>> suctionType, Supplier<Integer> suction) {
        this.acceptor = acceptor;
        this.suctionType = suctionType;
        this.suction = suction;
    }

    /**
     * Thaumaturge tubes are pulled from, not pushed into: draws one unit from any neighbouring tube or jar
     * whose suction is below ours. {@code wanted} null takes any aspect. Returns the aspect taken, or null.
     */
    public static @Nullable Holder<IAspect> pull(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                                 @Nullable Holder<IAspect> wanted, int suction) {
        for (Direction d : Direction.values()) {
            net.minecraft.core.BlockPos n = pos.relative(d);
            Direction face = d.getOpposite();
            IEssentiaTransport source = level.getCapability(com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities.TRANSPORT, n, face);
            if (source == null || source instanceof EssentiaSink || !source.canOutputTo(face) || source.getEssentiaAmount(face) <= 0
                    || source.getSuctionAmount(face) >= suction || suction < source.getMinimumSuction()) {
                continue;
            }
            Holder<IAspect> type = source.getEssentiaType(face);
            if (type == null || (wanted != null && !type.equals(wanted))) {
                continue;
            }
            if (source.takeEssentia(type, 1, face) > 0) {
                return type;
            }
        }
        return null;
    }

    /**
     * Takes one unit of {@code wanted} from any jar (or other essentia holder) within {@code radius} blocks,
     * reached through its top face as a tube would. Returns whether a unit was taken.
     */
    public static boolean pullNearby(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                     Holder<IAspect> wanted, int radius) {
        for (net.minecraft.core.BlockPos n : net.minecraft.core.BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius))) {
            if (n.equals(pos) || !level.isLoaded(n)) {
                continue;
            }
            IEssentiaTransport source = level.getCapability(com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities.TRANSPORT, n, Direction.UP);
            if (source == null || source instanceof EssentiaSink || source.getEssentiaAmount(Direction.UP) <= 0) {
                continue;
            }
            Holder<IAspect> type = source.getEssentiaType(Direction.UP);
            if (wanted.equals(type) && source.takeEssentia(wanted, 1, Direction.UP) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int count, Direction side) {
        return acceptor.accept(type, count, false);
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        return acceptor.accept(type, count, simulate);
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int count, Direction side) {
        return 0;
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(@Nullable Direction side) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction side) {
        return 0;
    }

    @Override
    public void setSuction(@Nullable Holder<IAspect> type, int count) {
    }

    @Override
    public @Nullable Holder<IAspect> getSuctionType(@Nullable Direction side) {
        return suctionType.get();
    }

    @Override
    public int getSuctionAmount(@Nullable Direction side) {
        return suction.get();
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    public boolean canOutputTo(Direction side) {
        return false;
    }

    @Override
    public boolean canInputFrom(Direction side) {
        return true;
    }

    @Override
    public boolean isConnectable(Direction side) {
        return true;
    }
}
