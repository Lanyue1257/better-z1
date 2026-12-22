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
 * 血量翻倍再 +10 到 34、护甲 12、伤害 5，一口咬上中毒 II + 虚弱 II，
 * 血量掉到 2/3 和 1/3 时各放 2 只洞穴蜘蛛，死亡再放 4 只。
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
    /** 原版蜘蛛 2 点 + 3 */
    public static final double ATTACK_DAMAGE = 5.0D;
    /** 12 点护甲（大约减伤 48%） */
    public static final double ARMOR = 12.0D;
    /** 中毒 II / 虚弱 II 各 10 秒 */
    public static final int EFFECT_TICKS = 20 * 10;
    /** 2/3 血时放 1 只洞穴蜘蛛 */
    public static final int WAVE_TWO_THIRDS_COUNT = 1;
    /** 1/3 血时放 2 只洞穴蜘蛛 */
    public static final int WAVE_ONE_THIRD_COUNT = 2;
    private static final double SPAWN_RADIUS = 1.5D;
    /** 白天锁人的搜索半径 */
    private static final double LOCK_RANGE = 24.0D;

    /** 2/3 血那一波放过了没 */
    private boolean waveTwoThirds = false;
    /** 1/3 血那一波放过了没 */
    private boolean waveOneThird = false;

    public GiantVenomSpider(EntityType<? extends GiantVenomSpider> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 100;
        this.targetSelector.removeAllGoals(goal -> true);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 全天敌对：不管亮度，身边有玩家就直接锁上（原版蜘蛛白天完全不理人） */
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        lockNearestPlayer();
        maybeSpawnWave();
    }

    private void lockNearestPlayer() {
        if (getTarget() instanceof Player current && current.isAlive() && !current.isCreative()) {
            return;
        }
        Player nearest = level().getNearestPlayer(this, LOCK_RANGE);
        if (nearest != null && nearest.isAlive() && !nearest.isCreative()) {
            setTarget(nearest);
        }
    }

    /** 掉到 2/3 血放 1 只，掉到 1/3 血再放 2 只（死亡不再放） */
    private void maybeSpawnWave() {
        float maxHealth = getMaxHealth();
        if (!waveTwoThirds && getHealth() <= maxHealth * (2.0F / 3.0F)) {
            waveTwoThirds = true;
            spawnCaveSpiders(WAVE_TWO_THIRDS_COUNT);
        }
        if (!waveOneThird && getHealth() <= maxHealth / 3.0F) {
            waveOneThird = true;
            spawnCaveSpiders(WAVE_ONE_THIRD_COUNT);
        }
    }

    private void spawnCaveSpiders(int count) {
        LivingEntity target = getTarget();
        for (int i = 0; i < count; i++) {
            CaveSpider baby = EntityType.CAVE_SPIDER.create(level());
            if (baby == null) {
                continue;
            }
            double angle = Math.PI * 2.0D / count * i;
            baby.moveTo(
                    getX() + Math.cos(angle) * SPAWN_RADIUS,
                    getY(),
                    getZ() + Math.sin(angle) * SPAWN_RADIUS,
                    getYRot(),
                    0.0F
            );
            baby.setHealth(baby.getMaxHealth());
            if (target != null) {
                baby.setTarget(target);
            }
            level().addFreshEntity(baby);
        }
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
        waveTwoThirds = tag.getBoolean("VenomWaveTwoThirds");
        waveOneThird = tag.getBoolean("VenomWaveOneThird");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("VenomWaveTwoThirds", waveTwoThirds);
        tag.putBoolean("VenomWaveOneThird", waveOneThird);
    }
}
