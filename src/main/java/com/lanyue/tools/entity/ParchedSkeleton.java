package com.lanyue.tools.entity;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 焦骸（Parched）家族共用的沙漠特性，对照原版 1.21.11 加入的焦骸：
 * <ul>
 *   <li>箭上挂 30 秒虚弱 I（600 tick，与原版一致）</li>
 *   <li>白天日晒不燃烧——干尸不怕晒</li>
 *   <li>免疫虚弱效果，给它泼虚弱药水没用</li>
 *   <li>掉进细雪也不会被冻成普通骷髅</li>
 * </ul>
 *
 * <p>1.20.1 没有原版 Parched 类可以继承，所以这里拿 Skeleton 当底子，只补这几处差异。</p>
 */
public class ParchedSkeleton extends Skeleton {
    /** 原版焦骸的虚弱箭持续 600 tick（30 秒） */
    private static final int WEAKNESS_DURATION_TICKS = 600;

    public ParchedSkeleton(EntityType<? extends Skeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected AbstractArrow getArrow(ItemStack bowStack, float velocity) {
        AbstractArrow arrow = super.getArrow(bowStack, velocity);
        // 和原版 Stray 一样：只有射出的是普通箭（Arrow）才能挂药水，药水箭不受影响
        if (arrow instanceof Arrow tippedArrow) {
            tippedArrow.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_DURATION_TICKS));
        }
        return arrow;
    }

    /** 干尸不怕晒：正午站在沙漠地表也不会起火 */
    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    /** 骨渣子不会冻伤 */
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect() == MobEffects.WEAKNESS) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    /**
     * 覆写父类的细雪变身：计时走完也不转成别的骷髅。
     * 沙漠里用不上这层保险，纯粹防止玩家把焦骸拖进细雪里"洗"成普通骷髅。
     */
    @Override
    protected void doFreezeConversion() {
        // 故意留空
    }
}
