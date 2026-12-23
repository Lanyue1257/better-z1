package com.lanyue.tools.entity;

import com.lanyue.tools.ModItems;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 末影重锤：末影人的重型近战变体，B 级（经验 50）。
 *
 * <p>直接继承原版末影人，所以<b>中立</b>、<b>被盯着头才会被激怒</b>、瞬移、怕水这些末影人天性全都保留，
 * 不用重写。只改三件事：</p>
 * <ul>
 *   <li>数值：血 70、攻 20、护甲 6、击退抗性 0.3、移速 0.26（比末影人慢一档，走不动但有分量）</li>
 *   <li>出手间隔拉长到 2 秒（40 tick），一刀顶普通怪好几刀</li>
 *   <li>拆掉搬方块 / 放方块两条 goal——它不该顺手拆你的房子</li>
 * </ul>
 *
 * <p>模型走 GeckoLib（geo/ender_hammer.geo.json），11 根骨骼、肘膝都能弯；动画暂时留空。</p>
 */
public class EnderHammer extends EnderMan implements GeoEntity {

    /** 生命上限 */
    public static final double MAX_HEALTH = 70.0D;
    /**
     * 单次攻击伤害。
     * 参照：B 级士兵僵尸是铁剑 6 + 锋利 II 1.5 ≈ 7.5，B 级大蛛母 4.5，Boss 莱纳布朗 16.2。
     * 末影重锤两秒一刀，比士兵僵尸慢一倍，单刀给 10（DPS 5.0）比它略低，但一刀更疼，符合重锤手感。
     */
    public static final double ATTACK_DAMAGE = 10.0D;
    /** 护甲：取 10（一套钻石甲级别） */
    public static final double ARMOR = 10.0D;
    /** 击退抗性：有点分量，推不太动 */
    public static final double KNOCKBACK_RESISTANCE = 0.3D;
    /** 移速：比末影人的 0.3 慢 */
    public static final double MOVEMENT_SPEED = 0.26D;
    /** 击杀经验：B 级 50 */
    public static final int EXP_REWARD = 50;
    /** 出手间隔：40 tick = 2 秒 */
    public static final int ATTACK_INTERVAL = 40;
    /** 挥手状态保持 25 tick = 1.25 秒，正好等于 attack 动画长度 */
    public static final int SWING_HOLD_TICKS = 25;
    /**
     * 砸中判定的延迟 tick 数。
     * 动画里 0→0.5 秒抬锤到顶、0.5→0.625 秒下砸、0.625 秒砸到底，
     * 13 tick = 0.65 秒，正好是拳头落地那一帧，伤害这时才结算。
     */
    public static final int HIT_DELAY_TICKS = 13;
    /** 挥空率：命中判定放宽到 1.5 倍平方距离（约 1.22 倍实际距离），不然跑位太容易躲 */
    private static final double HIT_REACH_SLACK = 1.5D;

    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    /** 距离上次真正打中过去了多少 tick，满 ATTACK_INTERVAL 才能再出手 */
    private int attackCooldown;
    /**
     * 还要把 swinging 续命多少 tick。
     * 原版挥手只有 6 tick（0.3 秒），不加这个的话 1.25 秒的砸击动画在游戏里刚起手就被切回 idle。
     */
    private int swingHold;
    /** 已经抬手、还没砸下去的那一刀：目标 */
    private LivingEntity pendingTarget;
    /** 距离砸中判定还剩多少 tick，0 表示没有抬手中的攻击 */
    private int pendingHitTicks;
    /** 翻越冷却：贴着玩家走时每 tick 都碰撞，不设冷却就会一路连跳 */
    private int jumpCooldown;

    public EnderHammer(EntityType<? extends EnderHammer> entityType, Level level) {
        super(entityType, level);
        this.xpReward = EXP_REWARD;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.ARMOR, ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    /**
     * 末影人原有的 goal 里，近战那条是 20 tick 一刀的，换成重锤版；
     * 搬方块 / 放方块那两条直接摘掉。
     * 另外「被盯着就僵住」那条也要摘——它会和追击抢控制权，表现就是被盯着时原地打转。
     */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        List<WrappedGoal> doomed = new ArrayList<>();
        for (WrappedGoal wrapped : goalSelector.getAvailableGoals()) {
            String simpleName = wrapped.getGoal().getClass().getSimpleName();
            if (simpleName.contains("MeleeAttackGoal")
                    || simpleName.contains("TakeBlock")
                    || simpleName.contains("LeaveBlock")
                    || simpleName.contains("FreezeWhenLookedAt")) {
                doomed.add(wrapped);
            }
        }
        // 迭代时不能直接删，先收集再移除
        for (WrappedGoal wrapped : doomed) {
            goalSelector.removeGoal(wrapped.getGoal());
        }
        goalSelector.addGoal(2, new HeavyAttackGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        // 抬手倒计时：抬到顶、锤子落下那一帧才真正结算伤害
        if (pendingHitTicks > 0) {
            pendingHitTicks--;
            if (pendingHitTicks == 0) {
                resolveHeavyHit();
            }
        }
        // 挥手动画续命：父类 tick 把 swinging 清掉后，这里再拉回来，直到 1.25 秒播完
        if (swingHold > 0) {
            swingHold--;
            if (!this.swinging) {
                this.swinging = true;
                this.swingTime = 1;
            }
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (jumpCooldown > 0) {
            jumpCooldown--;
        }
    }

    /**
     * 抬手：只播动画和记账，不结算伤害。真正打人在 {@link #resolveHeavyHit()}。
     * 只有服务端调用（goal 在服务端跑），客户端靠实体事件 3 知道在挥手。
     */
    void beginHeavySwing(LivingEntity target) {
        if (attackCooldown > 0) {
            return;
        }
        attackCooldown = ATTACK_INTERVAL;
        pendingTarget = target;
        pendingHitTicks = HIT_DELAY_TICKS;
        swing(InteractionHand.MAIN_HAND);
    }

    /** 锤子落地：这时才判定命中。目标这 0.65 秒里跑出挥击范围就打空 */
    private void resolveHeavyHit() {
        LivingEntity target = pendingTarget;
        pendingTarget = null;
        if (level().isClientSide || target == null || !target.isAlive()) {
            return;
        }
        // 和原版近战判定同一套公式：(自身宽*2)^2 + 目标宽
        double reach = 4.0D + target.getBbWidth();
        if (distanceToSqr(target) <= reach * reach * HIT_REACH_SLACK) {
            doHurtTarget(target);
        }
    }

    /** 服务端这边自己出手也要把挥手撑满，否则只看得到起手那一下 */
    @Override
    public void swing(InteractionHand hand) {
        super.swing(hand);
        this.swingHold = SWING_HOLD_TICKS;
    }

    /** 客户端靠实体事件 3 得知在挥手，同样续到 1.25 秒 */
    @Override
    public void handleEntityEvent(byte id) {
        super.handleEntityEvent(id);
        if (id == 3) {
            this.swingHold = SWING_HOLD_TICKS;
        }
    }

    /** 末影珍珠 0~1（抢夺每级再多一次 0~1）；重锤碎块必掉 1 个，抢夺每级 50% 再多 1 个 */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);
        int pearls = 0;
        for (int i = 0; i <= lootingLevel; i++) {
            if (getRandom().nextFloat() < 0.5F) {
                pearls++;
            }
        }
        if (pearls > 0) {
            spawnAtLocation(new ItemStack(Items.ENDER_PEARL, pearls));
        }
        int shards = 1;
        for (int i = 0; i < lootingLevel; i++) {
            if (getRandom().nextFloat() < 0.5F) {
                shards++;
            }
        }
        spawnAtLocation(new ItemStack(ModItems.HAMMER_SHARD, shards));
    }

    // ---------------- 声音 ----------------

    /**
     * 音效沿用原版末影人，但整体降调：默认是 1.0 上下浮动，这里压到 0.65 附近，
     * 听起来比普通末影人低一截、更闷更沉。环境音、受伤、死亡都走这个 pitch。
     */
    @Override
    public float getVoicePitch() {
        return (this.random.nextFloat() - this.random.nextFloat()) * 0.12F + 0.65F;
    }

    // ---------------- GeckoLib ----------------
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    /** 砸击：播一次 */
    private static final RawAnimation ANIM_ATTACK = RawAnimation.begin().thenPlay("attack");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 3 = 状态切换的过渡帧数
        controllers.add(new AnimationController<>(this, "main", 3, this::animate));
    }

    private PlayState animate(AnimationState<EnderHammer> state) {
        // 挥手期间播砸击：swing 走的是实体事件 3，客户端和服务端一致
        if (this.swinging) {
            return state.setAndContinue(ANIM_ATTACK);
        }
        if (state.isMoving()) {
            return state.setAndContinue(ANIM_WALK);
        }
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }

    /**
     * 2 秒一刀的近战 goal。
     *
     * <p>不用原版 {@code MeleeAttackGoal}：它每 tick 都 {@code getNavigation().moveTo(target)} 重新寻路，
     * 末影重锤宽 1 格、高 3 格、移速只有 0.26，寻路节点一被目标带偏就绕圈。
     * 这里改成和僵王同一套——用 {@code MoveControl.setWantedPosition} 直接朝玩家推，
     * 每 tick {@code setLookAt} 把朝向焊死在玩家身上，到位就站住。</p>
     */
    private static final class HeavyAttackGoal extends Goal {
        /** 进入这个距离就站定抬手，平方值 ≈ 2.5 格 */
        private static final double ATTACK_DIST_SQR = 6.25D;

        private final EnderHammer hammer;

        HeavyAttackGoal(EnderHammer hammer) {
            this.hammer = hammer;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.hammer.getTarget();
            return target != null && target.isAlive() && !target.isSpectator();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            // 一进来就把旧巡逻路径清掉，之后交给 MoveControl，不用每 tick 再 stop
            this.hammer.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.hammer.getTarget();
            if (target == null) {
                return;
            }
            // 朝向一直朝着玩家，头和身体都由这条驱动
            this.hammer.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.hammer.distanceToSqr(target);
            if (distSqr > ATTACK_DIST_SQR) {
                this.hammer.getMoveControl().setWantedPosition(
                        target.getX(), target.getY(), target.getZ(), 1.0D);
                // 卡住才跳，而且 12 tick 内只跳一次，否则贴着玩家走会一路连跳
                if (this.hammer.horizontalCollision && this.hammer.onGround() && this.hammer.jumpCooldown == 0) {
                    this.hammer.jumpCooldown = 12;
                    this.hammer.setDeltaMovement(
                            this.hammer.getDeltaMovement().x, 0.42D, this.hammer.getDeltaMovement().z);
                    this.hammer.hurtMarked = true;
                }
            } else {
                // 已经够得着：站住别再绕，直接抬手
                this.hammer.getMoveControl().setWantedPosition(
                        this.hammer.getX(), this.hammer.getY(), this.hammer.getZ(), 0.0D);
                if (this.hammer.attackCooldown == 0) {
                    this.hammer.beginHeavySwing(target);
                }
            }
        }

        @Override
        public void stop() {
            this.hammer.getNavigation().stop();
            this.hammer.getMoveControl().setWantedPosition(
                    this.hammer.getX(), this.hammer.getY(), this.hammer.getZ(), 0.0D);
        }
    }
}
