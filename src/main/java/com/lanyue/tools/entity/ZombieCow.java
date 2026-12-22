package com.lanyue.tools.entity;

import com.lanyue.tools.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * 僵尸牛：套原版牛的模型和身体，腐化贴图 + 血红眼睛，会主动追人咬。
 * 定位是前期的小威胁，不做成高级怪，所以血量、伤害都压得很低。
 */
public class ZombieCow extends Cow {
    /** A 级：25 经验 */
    public static final int XP_REWARD = 25;
    public static final double MAX_HEALTH = 12.0D;
    public static final double ATTACK_DAMAGE = 3.0D;
    public static final double MOVEMENT_SPEED = 0.27D;

    public ZombieCow(EntityType<? extends Cow> entityType, Level level) {
        super(entityType, level);
        this.xpReward = XP_REWARD;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // 僵尸牛不该像普通牛那样被打就跑、被小麦勾走、还能繁殖
        this.goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal
                || goal instanceof BreedGoal
                || goal instanceof TemptGoal);
        // 近战追人：优先级压过原版的闲逛
        this.goalSelector.addGoal(0, new MeleeAttackGoal(this, 1.0D, true));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 不能挤奶、不能喂食，右键就是没反应 */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    /**
     * 原版牛挨打会拔腿狂奔，这里把那股劲保留下来，但方向改成"加速追人"。
     * 每次挨打刷新 5 秒的速度加成（Speed II，约 +40%），连打会一直续着。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && !level().isClientSide) {
            this.addEffect(new MobEffectInstance(
                    MobEffects.MOVEMENT_SPEED, 100, 1, false, false, false
            ));
        }
        return result;
    }

    /** 原版牛的战利品表整个不用：僵尸牛自己发东西，不掉生牛肉 */
    @Override
    protected void dropFromLootTable(DamageSource source, boolean attackedRecently) {
    }

    /** 掉僵尸牛肉 1~3（抢夺每级 +0~1），顺带给点皮革 */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        if (level().isClientSide) {
            return;
        }
        int beef = 1 + this.random.nextInt(3);
        if (lootingLevel > 0) {
            beef += this.random.nextInt(1 + lootingLevel);
        }
        this.spawnAtLocation(new ItemStack(ModItems.ZOMBIE_BEEF, beef));

        int leather = this.random.nextInt(3);
        if (leather > 0) {
            this.spawnAtLocation(new ItemStack(Items.LEATHER, leather));
        }
    }
}
