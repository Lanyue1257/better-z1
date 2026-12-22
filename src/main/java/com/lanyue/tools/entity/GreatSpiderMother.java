package com.lanyue.tools.entity;

import com.lanyue.tools.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * 大蛛母：蛛母的三倍放大版，48 血、伤害 4.5、护甲 4，白天一样不主动攻击。
 * 死亡时放出 2 只蛛母 + 8 只小蜘蛛（蛛母死后再各放 4 只小蜘蛛）。
 *
 * <p>直接继承 {@link SpiderMother}：爬墙、白天不锁人、UUID 配色、三套贴图全都沿用，
 * 只改四件事——血量上限、攻击力、护甲、体型（渲染器里放大）和"死的时候放什么"。</p>
 */
public class GreatSpiderMother extends SpiderMother {
    /** 原版蜘蛛 16 血的 3 倍 */
    public static final double MAX_HEALTH = 48.0D;
    /** 死亡时放出的蛛母数量 */
    public static final int MOTHER_COUNT = 2;
    /** 4.5 点伤害 */
    public static final double ATTACK_DAMAGE = 4.5D;
    /** 4 点护甲（约减伤 16%） */
    public static final double ARMOR = 4.0D;
    /** 死亡时额外放出的小蜘蛛数量 */
    public static final int SMALL_SPIDER_COUNT = 8;
    private static final double MOTHER_SPAWN_RADIUS = 1.8D;
    private static final double SMALL_SPIDER_SPAWN_RADIUS = 2.4D;

    public GreatSpiderMother(EntityType<? extends GreatSpiderMother> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 50;
    }

    @Override
    protected double maxHealth() {
        return MAX_HEALTH;
    }

    @Override
    protected double attackDamage() {
        return ATTACK_DAMAGE;
    }

    @Override
    protected double armorValue() {
        return ARMOR;
    }

    /** 3 倍模型、碰撞箱 4.2 宽，前肢够得到人的距离约 3.4 格 */
    @Override
    protected double maxAttackReach() {
        return 4.2D;
    }

    @Override
    protected void spawnDeathSpawns() {
        for (int i = 0; i < MOTHER_COUNT; i++) {
            SpiderMother mother = ModEntities.SPIDER_MOTHER.create(level());
            if (mother == null) {
                continue;
            }
            double angle = Math.PI * 2.0D / MOTHER_COUNT * i;
            mother.moveTo(
                    getX() + Math.cos(angle) * MOTHER_SPAWN_RADIUS,
                    getY(),
                    getZ() + Math.sin(angle) * MOTHER_SPAWN_RADIUS,
                    getYRot(),
                    0.0F
            );
            mother.setHealth(mother.getMaxHealth());
            level().addFreshEntity(mother);
        }
        // 大蛛母死后立刻再撒出 8 只小蜘蛛
        for (int i = 0; i < SMALL_SPIDER_COUNT; i++) {
            SmallSpider baby = ModEntities.SMALL_SPIDER.create(level());
            if (baby == null) {
                continue;
            }
            double angle = Math.PI * 2.0D / SMALL_SPIDER_COUNT * i;
            baby.moveTo(
                    getX() + Math.cos(angle) * SMALL_SPIDER_SPAWN_RADIUS,
                    getY(),
                    getZ() + Math.sin(angle) * SMALL_SPIDER_SPAWN_RADIUS,
                    getYRot(),
                    0.0F
            );
            baby.setHealth(baby.getMaxHealth());
            level().addFreshEntity(baby);
        }
    }
}
