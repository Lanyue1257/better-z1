package com.lanyue.tools.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

/**
 * 村民士兵射出去的箭。
 *
 * 弓手瞄准不准，箭会从头上的方框里飞到旁边的人身上，目标是让这种误伤完全不存在：
 * 碰到村民、其他村民士兵、铁傀儡时直接穿透，不结算伤害，也就不会拉仇恨。
 * 箭穿过之后还会继续飞，照样能打到后面的怪。
 */
public class GuardArrow extends Arrow {

    public GuardArrow(Level level, LivingEntity owner) {
        super(level, owner);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof AbstractVillager
                || target instanceof VillageGuard
                || target instanceof IronGolem) {
            return false;
        }
        return super.canHitEntity(target);
    }
}
