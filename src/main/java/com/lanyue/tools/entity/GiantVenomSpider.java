package com.lanyue.tools.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 巨毒蜘蛛：沿用原版洞穴蜘蛛（毒蜘蛛）的代码，体型放大到 1.5 倍，
 * 血量翻倍再 +10 到 34、护甲 10、伤害 3，一口咬上中毒 II + 虚弱 II，
 * 死亡时放出 4 只原版洞穴蜘蛛。
 *
 * <p>体型：原版洞穴蜘蛛是 0.7×0.5 / 模型 0.7 倍，这里统一乘 1.5（碰撞箱 1.05×0.75、模型 1.05），
 * 也就是"比原版洞穴蜘蛛大一半"。</p>
 *
 * <p>不受原版影响：原版蜘蛛的目标选择器只在亮度依赖值 &lt; 0.5 时才锁玩家（白天完全不理人），
 * 这里把蜘蛛那套目标整组换掉，换成不看亮度的锁玩家——它任何时段都会追。</p>
 */
public class GiantVenomSpider extends CaveSpider {
    /** 原版洞穴蜘蛛 12 血的两倍，再 +10 = 34 */
    public static final double MAX_HEALTH = 34.0D;
    /** 原版蜘蛛 2 点 + 1 */
    public static final double ATTACK_DAMAGE = 3.0D;
    /** 10 点护甲（大约减伤 40%） */
    public static final double ARMOR = 10.0D;
    /** 中毒 II / 虚弱 II 各 10 秒 */
    public static final int EFFECT_TICKS = 20 * 10;
    /** 死亡时放出的原版洞穴蜘蛛数量 */
    public static final int CAVE_SPIDER_COUNT = 4;
    private static final double SPAWN_RADIUS = 1.5D;

    public GiantVenomSpider(EntityType<? extends GiantVenomSpider> entityType, Level level) {
        super(entityType, level);
        this.targetSelector.removeAllGoals(goal -> true);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 咬人：中毒 II + 虚弱 II。super 里那口中毒 I 会被这里的 II 覆盖掉。 */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_TICKS, 1), this);
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_TICKS, 1), this);
        }
        return hit;
    }

    /** 死亡时放出 4 只原版洞穴蜘蛛 */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) {
            return;
        }
        for (int i = 0; i < CAVE_SPIDER_COUNT; i++) {
            CaveSpider baby = EntityType.CAVE_SPIDER.create(level());
            if (baby == null) {
                continue;
            }
            double angle = Math.PI * 2.0D / CAVE_SPIDER_COUNT * i;
            baby.moveTo(
                    getX() + Math.cos(angle) * SPAWN_RADIUS,
                    getY(),
                    getZ() + Math.sin(angle) * SPAWN_RADIUS,
                    getYRot(),
                    0.0F
            );
            baby.setHealth(baby.getMaxHealth());
            level().addFreshEntity(baby);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        applyStats();
        return spawnData;
    }

    private void applyStats() {
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setAttributeBaseValue(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE);
        setAttributeBaseValue(Attributes.ARMOR, ARMOR);
        setHealth(getMaxHealth());
    }

    private void setAttributeBaseValue(Attribute attribute, double value) {
        if (getAttribute(attribute) != null) {
            getAttribute(attribute).setBaseValue(value);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        applyStats();
        setHealth(Math.min(getHealth(), getMaxHealth()));
    }
}
