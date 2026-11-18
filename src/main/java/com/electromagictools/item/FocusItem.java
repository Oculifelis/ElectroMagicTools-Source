package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.casters.ICaster;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Electro-Magic Tools' original wand foci, kept registered so old worlds keep them but no longer craftable: the
 * recipes now make Thaumaturge foci with the matching spell effect inscribed (see {@code com.electromagictools.spell}).
 * Each old focus is a hand-held item that takes its vis from a wand in the hotbar and its FE from worn armour. Costs and strength come
 * from the {@code focus} item data map.
 * <ul>
 * <li>Explosion: a beam that blows up where it lands.</li>
 * <li>Energy Ball: a ball of lightning that sticks where it hits and zaps everything near it for three seconds.</li>
 * <li>Shield: held, pushes creatures away and strips every effect from you, good or bad.</li>
 * <li>Kris-tmas: builds a snow golem on the block you click.</li>
 * <li>Charging: turns vis into FE for your armour, then your inventory.</li>
 * <li>Wand Charging: held, turns FE from all four armour pieces back into vis in a hotbar wand.</li>
 * </ul>
 */
public class FocusItem extends Item {
    public enum Kind { EXPLOSION, ENERGY_BALL, SHIELD, CHRISTMAS, CHARGING, WAND_CHARGING }

    public static final int ARMOR_START = Inventory.INVENTORY_SIZE;
    public static final int CHEST_SLOT = ARMOR_START + 2;
    private static final double BEAM_RANGE = 64;

    private final Kind kind;

    public FocusItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    private EMTDataMaps.Focus spec() {
        return EMTDataMaps.focus(BuiltInRegistries.ITEM.wrapAsHolder(this));
    }

    /** Takes the focus's vis from a hotbar wand; false (and nothing taken) if any aspect is short. */
    private boolean pay(Player player) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        var vis = spec().vis();
        for (var e : vis.entrySet()) {
            if (!WandVisHelper.consumeVisFromHotbar(player, e.getValue(), e.getKey(), false)) {
                player.sendOverlayMessage(Component.translatable("message.electromagictools.focus_no_vis", e.getKey().identifier().getPath()));
                return false;
            }
        }
        vis.forEach((k, v) -> WandVisHelper.consumeVisFromHotbar(player, v, k, true));
        return true;
    }

    /** Takes {@code amount} FE from the item in an inventory slot, all or nothing. */
    public static boolean drain(Player player, int slot, int amount, boolean simulate) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        EnergyHandler handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
        if (handler == null) {
            return false;
        }
        try (Transaction tx = Transaction.openRoot()) {
            if (handler.extract(amount, tx) < amount) {
                return false;
            }
            if (!simulate) {
                tx.commit();
            }
            return true;
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        switch (kind) {
            case SHIELD, WAND_CHARGING -> {
                player.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }
            case CHRISTMAS -> {
                return InteractionResult.PASS;
            }
            default -> {
            }
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        switch (kind) {
            case EXPLOSION -> {
                if (pay(player)) {
                    beam(server, player);
                }
            }
            case ENERGY_BALL -> {
                int cost = spec().energy();
                if (drain(player, CHEST_SLOT, cost, false)) {
                    EnergyBalls.launch(server, player);
                } else {
                    player.sendOverlayMessage(Component.translatable("message.electromagictools.focus_no_energy", cost));
                }
            }
            case CHARGING -> {
                if (pay(player)) {
                    charge(player, Math.round(spec().power()));
                }
            }
            default -> {
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The original's laser: runs until it hits a block or a creature, then explodes there. */
    private void beam(ServerLevel level, Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(BEAM_RANGE));
        HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        for (Entity e : level.getEntities(player, new AABB(from, end).inflate(1), e -> e.isPickable() && e.isAlive())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(from, end);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < end.distanceToSqr(from)) {
                end = hit.get();
            }
        }
        Vec3 step = end.subtract(from).normalize().scale(0.5);
        Vec3 at = from.add(step.scale(2));
        for (int i = 0; i < 128 && at.distanceToSqr(from) < end.distanceToSqr(from); i++, at = at.add(step)) {
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.4f);
        if (end != to) {
            level.explode(player, end.x, end.y, end.z, spec().power(), Level.ExplosionInteraction.TNT);
        }
    }

    /** The charging focus: {@code amount} FE into worn armour first, then the main inventory. */
    public static void charge(Player player, int amount) {
        for (int pass = 0; pass < 2 && amount > 0; pass++) {
            int from = pass == 0 ? ARMOR_START : 0;
            int to = pass == 0 ? ARMOR_START + 4 : Inventory.INVENTORY_SIZE;
            for (int slot = from; slot < to && amount > 0; slot++) {
                if (player.getInventory().getItem(slot).isEmpty()) {
                    continue;
                }
                EnergyHandler handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
                if (handler != null) {
                    try (Transaction tx = Transaction.openRoot()) {
                        amount -= handler.insert(amount, tx);
                        tx.commit();
                    }
                }
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (kind != Kind.CHRISTMAS || player == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && pay(player)) {
            BlockPos at = context.getClickedPos().above();
            EntityType.SNOW_GOLEM.spawn(level, at, EntitySpawnReason.MOB_SUMMONED);
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 30, 0.4, 0.8, 0.4, 0.02);
            level.playSound(null, at, SoundEvents.SNOW_GOLEM_AMBIENT, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return kind == Kind.SHIELD || kind == Kind.WAND_CHARGING ? 72000 : 0;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) {
            return;
        }
        if (kind == Kind.SHIELD) {
            if (!pay(player)) {
                player.stopUsingItem();
                return;
            }
            player.removeAllEffects();
            for (Entity e : server.getEntities(player, player.getBoundingBox().inflate(2.5), Entity::isPushable)) {
                e.push((e.getX() - player.getX()) / 5, 0, (e.getZ() - player.getZ()) / 5);
                e.hurtMarked = true;
            }
            if (remaining % 4 == 0) {
                server.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.5), player.getZ(), 6, 1.2, 0.8, 1.2, 0);
            }
        } else if (kind == Kind.WAND_CHARGING) {
            chargeWand(player);
        }
    }

    /** Wand charging: {@code energy} FE from each of the four armour pieces gives a hotbar wand {@code power} vis of every primal. */
    private void chargeWand(Player player) {
        ItemStack wand = ItemStack.EMPTY;
        for (int slot = 0; slot < 9 && wand.isEmpty(); slot++) {
            ItemStack s = player.getInventory().getItem(slot);
            if (s.getItem() instanceof ICaster && TTAspects.PRIMALS.stream().anyMatch(a -> WandVisHelper.storedIn(s, a) < WandVisHelper.capacityOf(s))) {
                wand = s;
            }
        }
        if (wand.isEmpty()) {
            return;
        }
        int cost = spec().energy();
        for (int slot = ARMOR_START; slot < ARMOR_START + 4; slot++) {
            if (!drain(player, slot, cost, true)) {
                return;
            }
        }
        for (int slot = ARMOR_START; slot < ARMOR_START + 4; slot++) {
            drain(player, slot, cost, false);
        }
        int centivis = Math.round(spec().power() * 100);
        for (var primal : TTAspects.PRIMALS) {
            WandVisHelper.topUpCentivis(wand, primal, centivis, true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        // Kept so old worlds keep their foci; the recipe now makes a Thaumaturge focus with this spell inscribed.
        builder.accept(Component.translatable("tooltip.electromagictools.focus.legacy").withStyle(ChatFormatting.GOLD));
        EMTDataMaps.Focus spec = spec();
        spec.vis().forEach((aspect, amount) -> builder.accept(Component.translatable("tooltip.electromagictools.focus.vis",
                amount, Component.translatable("aspect.thaumaturge." + aspect.identifier().getPath())).withStyle(ChatFormatting.GRAY)));
        if (spec.energy() > 0) {
            builder.accept(Component.translatable("tooltip.electromagictools.focus.energy." + kind.name().toLowerCase(java.util.Locale.ROOT),
                    spec.energy()).withStyle(ChatFormatting.GRAY));
        }
    }
}
