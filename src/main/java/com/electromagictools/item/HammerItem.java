package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The three hammers of Thor.
 * <ul>
 * <li>The Legend (the broken relic, found in dungeons): six alumentum-strength blasts around and on top of you.</li>
 * <li>Mjolnir: calls lightning where you look, 20 durability a strike.</li>
 * <li>Supercharged Mjolnir: FE instead of durability (electric_item data map: hit cost and damage, special_cost per
 * call); a ring of 24 bolts eight blocks out and four snow golem guards. With too little charge it strikes you.</li>
 * </ul>
 */
public class HammerItem extends ElectricToolItem {
    public enum Kind { LEGEND, MJOLNIR, SUPERCHARGED }

    private static final double REACH = 256;
    /** The original's alumentum blasts: four eight blocks out at the corners, two dropped on the wielder. */
    private static final int[][] BLASTS = {{8, 0, -8}, {-8, 0, 8}, {-8, 0, -8}, {8, 0, 8}, {0, 0, 0}, {0, 0, 0}};
    /** The original's 24 bolts, listed as it spawned them. */
    private static final int[][] RING = {{8, -8}, {-8, 8}, {-8, -8}, {8, 8}, {8, 0}, {-8, 0}, {0, -8}, {0, 8},
            {8, 1}, {-8, 2}, {8, 3}, {-8, 4}, {8, -1}, {-8, -2}, {8, -3}, {-8, -4},
            {1, 8}, {2, -8}, {3, 8}, {4, -8}, {-1, 8}, {-2, -8}, {-3, 8}, {-4, -8}};
    private static final int[][] GUARDS = {{8, -8}, {-8, 8}, {-8, -8}, {8, 8}};

    private final Kind kind;

    public HammerItem(Properties properties, Kind kind) {
        super(properties, Set.of());
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        switch (kind) {
            case LEGEND -> {
                for (int[] b : BLASTS) {
                    server.explode(player, player.getX() + b[0], player.getY() + b[1], player.getZ() + b[2], 1.4f, Level.ExplosionInteraction.TNT);
                }
                stack.hurtAndBreak(20, player, hand);
            }
            case MJOLNIR -> {
                Vec3 at = aim(server, player);
                if (at != null) {
                    bolt(server, player, at.x, at.y, at.z);
                    stack.hurtAndBreak(20, player, hand);
                }
            }
            case SUPERCHARGED -> {
                EMTDataMaps.ElectricItem spec = ElectricItems.spec(stack);
                if (player.hasInfiniteMaterials() || ElectricItems.use(stack, spec.specialCost())) {
                    for (int[] r : RING) {
                        bolt(server, player, player.getX() + r[0], player.getY(), player.getZ() + r[1]);
                    }
                    for (int[] g : GUARDS) {
                        SnowGolem golem = EntityType.SNOW_GOLEM.create(server, EntitySpawnReason.MOB_SUMMONED);
                        if (golem != null) {
                            golem.setPos(player.getX() + g[0], player.getY() + 2, player.getZ() + g[1]);
                            golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                            golem.setHealth(40);
                            golem.setPumpkin(false);
                            golem.setCustomName(Component.translatable("entity.electromagictools.thor_guard"));
                            server.addFreshEntity(golem);
                        }
                    }
                } else {
                    bolt(server, null, player.getX(), player.getY(), player.getZ());
                    player.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 1));
                }
            }
        }
        player.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /** Where the wielder is looking: the creature or block the line of sight meets first, or null. */
    private static Vec3 aim(ServerLevel level, Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(REACH));
        HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        Vec3 end = block.getType() == HitResult.Type.MISS ? null : block.getLocation();
        Vec3 limit = end != null ? end : to;
        for (Entity e : level.getEntities(player, new AABB(from, limit).inflate(1), e -> e.isPickable() && e.isAlive())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(from, limit);
            if (hit.isPresent() && (end == null || hit.get().distanceToSqr(from) < end.distanceToSqr(from))) {
                end = e.position();
                limit = hit.get();
            }
        }
        return end;
    }

    private static void bolt(ServerLevel level, Player cause, double x, double y, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(x, y, z);
            if (cause instanceof ServerPlayer sp) {
                bolt.setCause(sp);
            }
            level.addFreshEntity(bolt);
        }
    }

    /** Hammers place no torches. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return kind == Kind.SUPERCHARGED ? super.isBarVisible(stack) : stack.isDamaged();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return kind == Kind.SUPERCHARGED ? super.getBarWidth(stack) : Math.round(13.0f - stack.getDamageValue() * 13.0f / stack.getMaxDamage());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return kind == Kind.SUPERCHARGED ? super.getBarColor(stack) : net.minecraft.util.Mth.hsvToRgb(Math.max(0.0F, 1.0f - stack.getDamageValue() / (float) stack.getMaxDamage()) / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        if (kind == Kind.SUPERCHARGED) {
            super.appendHoverText(stack, context, display, builder, flag);
        }
        String key = "tooltip.electromagictools." + kind.name().toLowerCase(java.util.Locale.ROOT);
        builder.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        if (kind == Kind.LEGEND) {
            builder.accept(Component.translatable(key + ".danger").withStyle(ChatFormatting.RED));
        }
    }
}
