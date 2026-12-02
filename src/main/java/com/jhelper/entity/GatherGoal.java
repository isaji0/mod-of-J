package com.jhelper.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** «Добудь»: J ищет рядом блоки, из которых выпадает предмет-образец, ломает их и собирает дроп. */
public class GatherGoal extends Goal {
    private final JEntity j;
    private BlockPos target;
    private int cooldown;

    public GatherGoal(JEntity j) {
        this.j = j;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return j.isGathering() && !j.isLocked();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        target = null;
        cooldown = 0;
    }

    @Override
    public void tick() {
        if (--cooldown > 0) return;
        cooldown = 5;

        if (target == null || !j.dropsSample(j.level().getBlockState(target), target)) {
            target = findTarget();
            if (target == null) {
                j.finishGather();
                return;
            }
        }

        Vec3 c = Vec3.atCenterOf(target);
        double feet = j.distanceToSqr(c.x, c.y, c.z);
        double eye = j.getEyePosition().distanceToSqr(c);
        if (feet < 9.0 || eye < 12.0) {
            j.getNavigation().stop();
            j.getLookControl().setLookAt(c.x, c.y, c.z);
            j.level().destroyBlock(target, true);
            j.addGathered();
            cooldown = 10;
            target = null;
        } else {
            double s = j.getJBrain().speedFactor();
            if (!j.getNavigation().moveTo(c.x, c.y, c.z, s)) {
                j.getMoveControl().setWantedPosition(c.x, c.y, c.z, s);
            }
        }
    }

    @Override
    public void stop() {
        target = null;
        j.getNavigation().stop();
    }

    private BlockPos findTarget() {
        BlockPos base = j.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int dy = -3; dy <= 9; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    BlockState state = j.level().getBlockState(p);
                    if (state.isAir()) continue;
                    if (j.dropsSample(state, p)) {
                        double d = base.distSqr(p);
                        if (d < bestDist) {
                            bestDist = d;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }
}
