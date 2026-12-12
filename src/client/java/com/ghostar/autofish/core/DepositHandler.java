package com.ghostar.autofish.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 背包满时的存箱流程（Donut 售卖关闭时使用）：
 * 找身边最近的箱子/陷阱箱/木桶 -> 转头打开 -> 逐件 shift 存入钓鱼产物 ->
 * 关箱 -> 恢复原视角。找不到箱子或打不开直接报失败，由状态机停机提示，
 * 不再像旧版那样反复收竿重试死循环。
 */
public final class DepositHandler {

    public enum Result {RUNNING, DONE, FAILED_NO_CHEST, FAILED_CANNOT_OPEN}

    private enum Phase {SEARCH, OPEN, MOVE, CLOSE}

    private Phase phase = Phase.SEARCH;
    private int timer;
    private int moveIndex;
    private BlockPos chestPos;
    private float savedYaw;
    private float savedPitch;

    public void start(Minecraft client) {
        savedYaw = client.player.getYRot();
        savedPitch = client.player.getXRot();
        phase = Phase.SEARCH;
        timer = 5;
        chestPos = null;
    }

    public Result tick(Minecraft client) {
        return switch (phase) {
            case SEARCH -> search(client);
            case OPEN -> open(client);
            case MOVE -> move(client);
            case CLOSE -> close(client);
        };
    }

    private Result search(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        BlockPos origin = client.player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 1; y++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    BlockState state = client.level.getBlockState(pos);
                    if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)
                            || state.is(Blocks.BARREL)) {
                        double dist = pos.distSqr(origin);
                        if (dist < bestDist) {
                            bestDist = dist;
                            best = pos;
                        }
                    }
                }
            }
        }
        if (best == null) {
            restoreView(client);
            return Result.FAILED_NO_CHEST;
        }
        chestPos = best;
        client.player.lookAt(Anchor.EYES, Vec3.atCenterOf(chestPos));
        phase = Phase.OPEN;
        timer = 10;
        return Result.RUNNING;
    }

    private Result open(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(chestPos), Direction.UP, chestPos, false);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        phase = Phase.MOVE;
        timer = 40;
        moveIndex = 0;
        return Result.RUNNING;
    }

    private Result move(Minecraft client) {
        if (!(client.gui.screen() instanceof AbstractContainerScreen)) {
            if (--timer <= 0) {
                restoreView(client);
                return Result.FAILED_CANNOT_OPEN;
            }
            return Result.RUNNING;
        }
        if (timer > 0) {
            timer--;
            return Result.RUNNING;
        }
        int containerId = client.player.containerMenu.containerId;
        int chestSize = client.player.containerMenu.slots.size() - 36;
        while (moveIndex < 36) {
            int slotId = chestSize + moveIndex++;
            ItemStack stack = client.player.containerMenu.getSlot(slotId).getItem();
            if (!stack.isEmpty() && shouldDeposit(stack)) {
                client.gameMode.handleContainerInput(
                        containerId, slotId, 0, ContainerInput.QUICK_MOVE, client.player);
                timer = 3;
                return Result.RUNNING;
            }
        }
        client.player.closeContainer();
        phase = Phase.CLOSE;
        timer = 10;
        return Result.RUNNING;
    }

    private Result close(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        restoreView(client);
        return Result.DONE;
    }

    private void restoreView(Minecraft client) {
        client.player.setYRot(savedYaw);
        client.player.setXRot(savedPitch);
    }

    /** 存钓鱼产物；鱼竿只存快坏的（剩余 <= 2），好竿留在身上继续钓。 */
    private static boolean shouldDeposit(ItemStack stack) {
        if (!LootCatalog.isLoot(stack.getItem())) {
            return false;
        }
        if (stack.getItem() == Items.FISHING_ROD) {
            return InventoryUtil.remainingDurability(stack) <= 2;
        }
        return true;
    }
}
