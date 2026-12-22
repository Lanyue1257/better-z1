package com.lanyue.tools.entity;

import com.lanyue.tools.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 蛛母：原版蜘蛛的放大版（1.5 倍体型、30 血、3.5 伤害、2 点护甲），三套配色和黑 / 深红 / 深绿，
 * 白天（亮度依赖值 ≥ 0.5，和原版蜘蛛的索敌判定同一个阈值）不主动攻击玩家，
 * 死亡时在尸体周围放出 4 只小蜘蛛。
 *
 * <p>原版蜘蛛的目标选择器本身就只在暗处才锁玩家（{@code SpiderTargetGoal} 里判
 * {@code getLightLevelDependentMagicValue() < 0.5f}），这里再补一道"变亮就放弃目标"，
 * 免得它天亮了还追着玩家跑。</p>
 *
 * <p>和原版一样不调用 {@code super.finalizeSpawn}，避开蜘蛛骑士和随机药水效果。</p>
 */
public class SpiderMother extends Spider {
    /** 30 血 */
    public static final double MAX_HEALTH = 30.0D;
    /** 原版蜘蛛 2 点 + 1.5 */
    public static final double ATTACK_DAMAGE = 3.5D;
    /** 2 点护甲（约减伤 8%） */
    public static final double ARMOR = 2.0D;
    /** 死亡时放出的小蜘蛛数量 */
    public static final int BABY_COUNT = 4;
    /** 配色数量：黑 / 深红 / 深绿 */
    public static final int VARIANT_COUNT = 3;
    /** 和原版蜘蛛索敌判定同一个亮度阈值 */
    private static final float DARK_ENOUGH = 0.5F;
    private static final double BABY_SPAWN_RADIUS = 1.2D;

    public SpiderMother(EntityType<? extends SpiderMother> entityType, Level level) {
        super(entityType, level);
        this.xpReward *= 5;
        // 蛛母的碰撞箱被放大到了 2.1 宽，原版 MeleeAttackGoal 按宽度算出来的攻击距离是 4.3 格，
        // 会隔着两格就在半空中撕咬。换成带距离上限的版本，让开咬位置回到前肢真正够得到的地方。
        this.goalSelector.removeAllGoals(goal -> goal instanceof MeleeAttackGoal
                && !(goal instanceof CappedMeleeAttackGoal));
        this.goalSelector.addGoal(4, new CappedMeleeAttackGoal(this, 1.0D, true, maxAttackReach()));
    }

    /** 开咬的最远距离（格），子类可以覆盖（大蛛母模型更大，要给得多一点） */
    protected double maxAttackReach() {
        return 2.6D;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (getLightLevelDependentMagicValue() >= DARK_ENOUGH && getTarget() != null) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) {
            return;
        }
        spawnDeathSpawns();
    }

    /**
     * 死亡时放出来的东西。默认 4 只小蜘蛛，子类（大蛛母）可以换成别的。
     * 抽成方法是为了让子类替换"放什么"，又不用重写整套 die() 流程。
     */
    protected void spawnDeathSpawns() {
        for (int i = 0; i < BABY_COUNT; i++) {
            SmallSpider baby = ModEntities.SMALL_SPIDER.create(level());
            if (baby == null) {
                continue;
            }
            double angle = Math.PI * 2.0D / BABY_COUNT * i;
            baby.moveTo(
                    getX() + Math.cos(angle) * BABY_SPAWN_RADIUS,
                    getY(),
                    getZ() + Math.sin(angle) * BABY_SPAWN_RADIUS,
                    getYRot(),
                    0.0F
            );
            baby.setHealth(baby.getMaxHealth());
            level().addFreshEntity(baby);
        }
    }

    /** 0 = 黑，1 = 深红，2 = 深绿。和小蜘蛛一样靠 UUID 决定，双端一致。 */
    public int getVariant() {
        long mixed = getUUID().getLeastSignificantBits()
                ^ Long.rotateLeft(getUUID().getMostSignificantBits(), 17);
        return (int) Math.floorMod(mixed, (long) VARIANT_COUNT);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        applyStats();
        return spawnData;
    }

    private void applyStats() {
        setAttributeBaseValue(Attributes.MAX_HEALTH, maxHealth());
        setAttributeBaseValue(Attributes.ATTACK_DAMAGE, attackDamage());
        setAttributeBaseValue(Attributes.ARMOR, armorValue());
        setHealth(getMaxHealth());
    }

    /** 血量上限，子类可以覆盖（大蛛母是 48 血） */
    protected double maxHealth() {
        return MAX_HEALTH;
    }

    /** 攻击力，子类可以覆盖 */
    protected double attackDamage() {
        return ATTACK_DAMAGE;
    }

    /** 护甲，子类可以覆盖（大蛛母保持 0） */
    protected double armorValue() {
        return ARMOR;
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
