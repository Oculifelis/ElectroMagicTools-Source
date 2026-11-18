package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Drills, chainsaws and omnitools: Tool-component tools that run on FE instead of durability. Without a use
 * worth of charge they dig at bare-hand speed and harvest nothing. The {@code electric_item} data map's
 * {@code area} mines a square around the target (Drill of the Rockbreaker) and {@code fell} cuts down the
 * connected logs (Chainsaw of the Stream); sneaking mines a single block.
 */
public class ElectricToolItem extends Item {
    /** Set while this tool breaks extra blocks, so those breaks do not start their own sweep. */
    private static final ThreadLocal<Boolean> SWEEPING = ThreadLocal.withInitial(() -> false);

    /** What a drill can do besides mining: nothing special. */
    public static final Set<ItemAbility> DRILL = Set.of();
    /** Chainsaws also shear leaves, vines, wool and sheep. (What they mine and how fast is the Tool component.) */
    public static final Set<ItemAbility> CHAINSAW = Set.of(ItemAbilities.SHEARS_DIG, ItemAbilities.SHEARS_HARVEST,
            ItemAbilities.SHEARS_CARVE);
    /** Omnitools: a drill and a chainsaw in one, minus the shears. */
    public static final Set<ItemAbility> OMNITOOL = Set.of();

    private final Set<ItemAbility> abilities;

    public ElectricToolItem(Properties properties, Set<ItemAbility> abilities) {
        super(properties);
        this.abilities = abilities;
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return abilities.contains(ability) && stack instanceof ItemStack s && ElectricItems.canUse(s);
    }

    /** The extra damage of a charged hit; the original added it only while the tool had a hit's worth of charge. */
    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.getItem() != this) {
            return 0;
        }
        EMTDataMaps.ElectricItem spec = ElectricItems.spec(weapon);
        return spec.hitCost() > 0 && ElectricItems.energy(weapon) >= spec.hitCost() ? spec.hitDamage() : 0;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        EMTDataMaps.ElectricItem spec = ElectricItems.spec(stack);
        if (spec.hitCost() > 0 && ElectricItems.use(stack, spec.hitCost()) && spec.ignite() > 0) {
            target.igniteForSeconds(spec.ignite());
        }
    }

    /** Right-click places a torch from the inventory, as the original's drills, chainsaws and omnitools did. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack torch = player.getInventory().getItem(slot);
            if (torch.is(Items.TORCH)) {
                BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
                return torch.useOn(new UseOnContext(context.getLevel(), player, context.getHand(), torch, hit));
            }
        }
        return InteractionResult.PASS;
    }

    /** Chainsaws shear sheep, mooshrooms, snow golems and anything else that can be sheared. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!abilities.contains(ItemAbilities.SHEARS_HARVEST) || !(target instanceof IShearable shearable)) {
            return InteractionResult.PASS;
        }
        Level level = target.level();
        BlockPos pos = target.blockPosition();
        if (!ElectricItems.canUse(stack) || !shearable.isShearable(player, stack, level, pos)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            for (ItemStack drop : shearable.onSheared(player, stack, level, pos)) {
                shearable.spawnShearedDrop(server, pos, drop);
            }
            ElectricItems.use(stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return ElectricItems.canUse(stack) ? super.getDestroySpeed(stack, state) : 1.0f;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return ElectricItems.canUse(stack) && super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity owner) {
        if (level.isClientSide() || state.getDestroySpeed(level, pos) == 0.0f) {
            return true;
        }
        ElectricItems.use(stack);
        if (!SWEEPING.get() && owner instanceof ServerPlayer player && !player.isShiftKeyDown()) {
            EMTDataMaps.ElectricItem spec = ElectricItems.spec(stack);
            SWEEPING.set(true);
            try {
                if (spec.fell() > 0 && state.is(BlockTags.LOGS)) {
                    fell(player, stack, pos, spec.fell());
                } else if (spec.area() > 0) {
                    area(player, stack, pos, spec.area());
                }
            } finally {
                SWEEPING.set(false);
            }
        }
        return true;
    }

    private static void area(ServerPlayer player, ItemStack stack, BlockPos origin, int radius) {
        HitResult hit = player.level().clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(player.blockInteractionRange() + 1)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Direction face = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b.getDirection() : Direction.UP;
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }
                BlockPos pos = switch (face.getAxis()) {
                    case X -> origin.offset(0, a, b);
                    case Y -> origin.offset(a, 0, b);
                    case Z -> origin.offset(a, b, 0);
                };
                if (!breakExtra(player, stack, pos)) {
                    return;
                }
            }
        }
    }

    private static void fell(ServerPlayer player, ItemStack stack, BlockPos origin, int limit) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);
        int cut = 0;
        while (!queue.isEmpty() && cut < limit) {
            BlockPos at = queue.poll();
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
                BlockPos p = n.immutable();
                if (seen.add(p) && player.level().getBlockState(p).is(BlockTags.LOGS)) {
                    if (!breakExtra(player, stack, p)) {
                        return;
                    }
                    queue.add(p);
                    cut++;
                }
            }
        }
    }

    /** Breaks one extra block as the player would; false once the tool runs out of charge. */
    private static boolean breakExtra(ServerPlayer player, ItemStack stack, BlockPos pos) {
        if (!ElectricItems.canUse(stack)) {
            return false;
        }
        BlockState state = player.level().getBlockState(pos);
        if (!state.isAir() && state.getDestroySpeed(player.level(), pos) >= 0 && stack.isCorrectToolForDrops(state)) {
            player.gameMode.destroyBlock(pos);
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ElectricItems.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return ElectricItems.barColor();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        ElectricItems.tooltip(stack, builder);
    }
}
