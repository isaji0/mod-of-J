package com.jhelper.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** J идёт за игроком, который ему сказал «иди за мной». */
public class FollowMasterGoal extends Goal {
    private final JEntity j;
    private final double speed;
    private final float startDistance;
    private final float stopDistance;
    private Player master;

    public FollowMasterGoal(JEntity j, double speed, float startDistance, float stopDistance) {
        this.j = j;
        this.speed = speed;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!j.isFollowing() || j.isLocked()) return false;
        Player p = j.getMaster();
        if (p == null || p.isSpectator()) return false;
        master = p;
        return j.distanceToSqr(p) > startDistance * startDistance;
    }

    @Override
    public boolean canContinueToUse() {
        return j.isFollowing() && !j.isLocked() && master != null && master.isAlive()
                && j.distanceToSqr(master) > stopDistance * stopDistance;
    }

    @Override
    public void tick() {
        j.getLookControl().setLookAt(master, 10.0F, j.getMaxHeadXRot());
        if (j.tickCount % 10 == 0) {
            double s = speed * j.getJBrain().speedFactor();
            // если путь построить не удалось (огромный рост), идём прямо на игрока
            if (!j.getNavigation().moveTo(master, s)) {
                j.getMoveControl().setWantedPosition(master.getX(), master.getY(), master.getZ(), s);
            }
        }
    }

    @Override
    public void stop() {
        master = null;
        j.getNavigation().stop();
    }
}
