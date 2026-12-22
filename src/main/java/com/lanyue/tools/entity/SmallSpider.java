package com.lanyue.tools.entity;

import com.lanyue.tools.advancement.SpiderAdvancements;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 小蜘蛛：完全沿用原版蜘蛛的行为（爬墙、变暗时主动攻击、节肢动物减伤），
 * 只是体型缩到原版的三分之一、血量 3、伤害 1，并且活满 15 秒就自己死掉。
 *
 * <p>三套配色（黑 / 深红 / 深绿）共用一个实体类型，靠 UUID 哈希决定用哪张贴图：
 * UUID 双端都有，不用额外同步字段，渲染时算一次即可，重登世界也不会变。</p>
 *
 * <p>不调用 {@code super.finalizeSpawn}，是为了跳过原版蜘蛛的两件事：
 * 骑骷髅的蜘蛛骑士，以及随机刷出的隐身/加速等药水效果——一只 3 血的小蜘蛛带着这些会很怪。</p>
 */
public class SmallSpider extends Spider {
    public static final double MAX_HEALTH = 3.0D;
    public static final double ATTACK_DAMAGE = 1.0D;
    /** 15 秒自然死亡 */
    public static final int LIFETIME_TICKS = 20 * 15;
    /** 配色数量：黑 / 深红 / 深绿 */
    public static final int VARIANT_COUNT = 3;

    public SmallSpider(EntityType<? extends SmallSpider> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 5;
        // 原版蜘蛛的目标选择器只在"亮度依赖值 < 0.5"时才锁玩家（白天完全不理人）。
        // 小蜘蛛是蛛母放出来的崽，永远敌对：把蜘蛛那套目标整组换掉，换成不看亮度的锁玩家。
        this.targetSelector.removeAllGoals(goal -> true);
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (tickCount >= LIFETIME_TICKS) {
            kill();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer player) {
            SpiderAdvancements.onSmallSpiderKilled(player, level().getGameTime());
        }
    }

    /** 0 = 黑，1 = 深红，2 = 深绿。纯函数，双端一致。 */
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
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setAttributeBaseValue(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE);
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
