package com.electromagictools.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Pushes FE from a generator into every neighbouring FE acceptor (cables, batteries, machines). */
final class EnergyPush {
    private EnergyPush() {
    }

    static void push(Level level, BlockPos pos, EnergyHandler from, int budget) {
        for (Direction d : Direction.values()) {
            if (budget <= 0 || from.getAmountAsLong() <= 0) {
                return;
            }
            EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, pos.relative(d), d.getOpposite());
            if (target == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int moved = EnergyHandlerUtil.move(from, target, budget, tx);
                tx.commit();
                budget -= moved;
            }
        }
    }

    /** An FE buffer that only lets neighbours extract, and tells its block entity when it changes. */
    static class Buffer extends net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler {
        private final Runnable changed;

        Buffer(int capacity, int maxExtract, Runnable changed) {
            super(capacity, 0, maxExtract);
            this.changed = changed;
        }

        int room() {
            return (int) (getCapacityAsLong() - getAmountAsLong());
        }

        void add(int amount) {
            set((int) Math.min(getCapacityAsLong(), getAmountAsLong() + amount));
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            changed.run();
        }
    }
}
