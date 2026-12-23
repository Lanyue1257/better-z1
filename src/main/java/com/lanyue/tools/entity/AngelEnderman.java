package com.lanyue.tools.entity;

import com.lanyue.tools.ModItems;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 天使末影人：领主级末影人，白羽双翼 + 恶魔红角。
 *
 * <p>永远浮空，不走路：无重力 + 完全自定义的飞行控制（直接写 deltaMovement），
 * 不挂 MoveControl、不挂 Navigation、不继承原版末影人，因此没有任何瞬移代码路径。
 * 平时悬停在离地 {@value #HOVER_HEIGHT} 格，发现玩家后直接飞过去俯冲。
 * 动画只有两套：{@code idle}（悬停扇翼）、{@code fly}（前倾疾飞），不提供走路动画。</p>
 *
 * <ul>
 *   <li>生命 100、单次伤害 10、护甲 20（铁甲满档）、击退抗性 0.5</li>
 *   <li>击杀经验 100（C 级领主档，与僵尸领主、王牌狙击手、鬼怕、巨毒蜘蛛同级）</li>
 *   <li>模型 64 像素高（≈4 格），碰撞箱 1.2 × 3.9</li>
 * </ul>
 */
public class AngelEnderman extends Monster implements GeoEntity {

    /** 生命上限：领主档 100 */
    public static final double MAX_HEALTH = 100.0D;
    /** 单次攻击伤害 10 */
    public static final double ATTACK_DAMAGE = 10.0D;
    /** 护甲 20 的三分之二 ≈ 13.3：领主底子还在，但不至于硬到打不动 */
    public static final double ARMOR = 13.3D;
    /** 击退抗性：领主推不动 */
    public static final double KNOCKBACK_RESISTANCE = 0.5D;
    /** 移速：和原版末影人一样 0.3 */
    public static final double MOVEMENT_SPEED = 0.3D;
    /** 飞行速度：0.5（蜜蜂是 0.6），配合 FlyingMoveControl 的 0.7 倍率 */
    public static final double FLYING_SPEED = 0.5D;
    /** 击杀经验：C 级领主 100 */
    public static final int EXP_REWARD = 100;
    /** 悬停高度：脚底离地 2 格 */
    public static final double HOVER_HEIGHT = 2.0D;
    /** 飞行追击速度：0.40 格/tick ≈ 8 m/s，明显快于玩家奔跑 */
    public static final double CHASE_SPEED = 0.40D;
    /** 远程攻击最大距离：10 格以内开炮 */
    public static final double CAST_RANGE = 10.0D;
    /**
     * 施法总时长 68 tick。cast 动画本身 3.0 秒（60 tick），这里多留 8 tick：
     * 客户端收到 DATA_CASTING 总比服务端晚几 tick，卡在 60 会把「推手出手」那一截截掉。
     */
    public static final int CAST_TOTAL = 68;
    /** 第 20 tick（1.0 秒）开始凝聚光球 */
    public static final int CAST_GATHER_TICK = 20;
    /** 第 44 tick（2.2 秒）凝聚成型 */
    public static final int CAST_FORM_TICK = 44;
    /**
     * 第 56 tick（2.8 秒，动画里双手推出去的那一帧）把光球推出去。
     * 原来定 59 tick 贴着动画末尾（60 tick），客户端晚几 tick 同步过来就变成「动作演完了球还没出」。
     */
    public static final int CAST_FIRE_TICK = 56;
    /** 只留 2 tick 的衔接间隙（防动画闪一帧站姿），发射完基本立刻能再蓄力 */
    public static final int CAST_COOLDOWN_TICKS = 2;

    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    /** 施法计时：-1 表示没在施法。按真实时间折算，tps 不稳也不会和动画错开 */
    private int castTicks = -1;
    /** 起手的真实毫秒时间戳 */
    private long castStartMs;
    /** 躲投射物瞬移的冷却（tick） */
    private int dodgeCooldown;
    /** 施法冷却 */
    private int castCooldown;
    /** 本次施法是否已经把光球打出去 */
    private boolean orbFired;
    /** 已经成型、还握在手心的那颗光球实体 */
    private HolyOrb chargingOrb;

    /**
     * 是否处于「疾飞」状态。不用 GeckoLib 的 {@code isMoving()}：
     * 那个值来自陆行摆腿，浮空实体永远为 false，结果就是永远播 idle。
     * 这里改由服务端算好、用同步数据下发给客户端渲染。
     */
    private static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(AngelEnderman.class, EntityDataSerializers.BOOLEAN);
    /** 是否正在施法：客户端据此播 cast 动画 */
    private static final EntityDataAccessor<Boolean> DATA_CASTING =
            SynchedEntityData.defineId(AngelEnderman.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FLYING, false);
        this.entityData.define(DATA_CASTING, false);
    }

    public AngelEnderman(EntityType<? extends AngelEnderman> entityType, Level level) {
        super(entityType, level);
        this.xpReward = EXP_REWARD;
        this.setNoGravity(true);
        // 移动完全由 tick() 里的自定义飞行控制驱动，不用 MoveControl / Navigation，
        // 这样不会出现“控制权互相抢、实体原地不动”的情况。
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.ARMOR, ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                // 飞行控制必读这项，不注册就会崩 "Can't find attribute minecraft:generic.flying_speed"
                .add(Attributes.FLYING_SPEED, FLYING_SPEED)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    /**
     * 只保留三件事：10 格内开炮、飞过去拉近距离、转头。
     * 不注册任何 wander / 寻路 / 瞬移 / 近战 goal。
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new HolyCastGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 48.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---------------- 远程施法 ----------------

    public boolean isCasting() {
        return this.castTicks >= 0;
    }

    /** 没在施法、冷却也好了，才能起手 */
    public boolean canStartCast() {
        return this.castTicks < 0 && this.castCooldown <= 0;
    }

    /** 起手：计时归零，光球标记为未发射 */
    public void beginCast() {
        if (this.chargingOrb != null) {
            this.chargingOrb.discard();
            this.chargingOrb = null;
        }
        this.castStartMs = System.currentTimeMillis();
        this.castTicks = 0;
        this.orbFired = false;
    }

    /**
     * 每 tick 推进施法进度。
     * <p>关键：进度按<b>真实时间</b>折算，不数 tick。GeckoLib 的动画走的是真实时间，
     * 而服务端每秒跑不满 20 tick 时（装了一堆模组很常见），按 tick 数会慢一大截 ——
     * 动画 3 秒就收手了，tick 才走到 30 多，于是「动作演完了球还没出」。
     * 按毫秒算，两边就永远对得上。</p>
     */
    public void advanceCast() {
        if (this.castTicks < 0) {
            return;
        }
        long elapsedMs = System.currentTimeMillis() - this.castStartMs;
        this.castTicks = (int) (elapsedMs / 50L);
        LivingEntity target = this.getTarget();

        // 成型：把球实体塞进手心
        if (this.chargingOrb == null && this.castTicks >= CAST_FORM_TICK) {
            HolyOrb orb = new HolyOrb(this.level(), this);
            double[] palm = palmPos(this.castTicks);
            orb.setPos(palm[0], palm[1], palm[2]);
            orb.setHeld(true);
            this.level().addFreshEntity(orb);
            this.chargingOrb = orb;
        }

        // 脱手：朝目标推出去
        if (!this.orbFired && this.castTicks >= CAST_FIRE_TICK) {
            this.orbFired = true;
            if (target != null && target.isAlive()) {
                this.launchOrb(target);
            }
        }

        if (this.castTicks >= CAST_TOTAL) {
            if (this.chargingOrb != null) {
                this.chargingOrb.discard();
                this.chargingOrb = null;
            }
            this.castTicks = -1;
            this.castCooldown = CAST_COOLDOWN_TICKS;
        }
    }

    /** 手心位置给光球实体用：held 期间每 tick 把球喂到这里 */
    public double[] orbPalmPos() {
        return palmPos(Math.max(0, this.castTicks));
    }

    /** 让已经成型的光球从手心飞出去 */
    private void launchOrb(LivingEntity target) {
        if (this.level().isClientSide) {
            return;
        }
        HolyOrb orb = this.chargingOrb;
        if (orb == null || !orb.isAlive()) {
            // 兜底：球被什么东西清掉了就直接补一颗
            orb = new HolyOrb(this.level(), this);
            double[] palm = palmPos(CAST_FIRE_TICK);
            orb.setPos(palm[0], palm[1], palm[2]);
            this.level().addFreshEntity(orb);
        }
        this.chargingOrb = null;
        orb.setHeld(false);

        double sx = orb.getX();
        double sy = orb.getY();
        double sz = orb.getZ();
        // 出手瞬间在手心炸一圈光屑
        if (this.level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    sx, sy, sz, 18, 0.10D, 0.10D, 0.10D, 0.18D);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                    sx, sy, sz, 12, 0.14D, 0.14D, 0.14D, 0.14D);
        }
        double dx = target.getX() - sx;
        double dy = target.getY() + target.getBbHeight() * 0.5D - sy;
        double dz = target.getZ() - sz;
        orb.shoot(dx, dy, dz, (float) HolyOrb.SPEED, 0.6F);
        this.level().playSound(null, sx, sy, sz,
                com.lanyue.tools.ModSounds.ANGEL_CAST,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.15F);
        com.lanyue.tools.BetterZ1.LOGGER.info(
                "[天使末影人] 出手 tick={} 手心=({}, {}, {}) 目标={}",
                this.castTicks,
                String.format("%.2f", sx), String.format("%.2f", sy), String.format("%.2f", sz),
                target.getName().getString());
    }

    /** 客户端施法计时，用于驱动凝聚粒子 */
    private int clientCastTicks;
    /** 客户端收到施法状态的真实毫秒时间戳 */
    private long clientCastStartMs;

    /**
     * 手心位置。按 cast 动画的实际骨骼算出来的，不是拍脑袋：
     * 2.2 秒那帧（手举到最高）小臂末端在模型空间是 前方 1.45 格 / 脚底 +3.05 格；
     * 之后手往前推，到发射那一 tick 手心已经到 前方 2.25 格 / 高度 2.80 格。
     * 光球和凝聚粒子都跟着这条曲线走，才不会陷在身体或翅膀里。
     */
    private double[] palmPos(int t) {
        float yawRad = (float) Math.toRadians(this.getYRot());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double forward = 1.45D;
        double height = 3.05D;
        if (t > CAST_FORM_TICK) {
            double k = Math.min(1.0D,
                    (double) (t - CAST_FORM_TICK) / (double) (CAST_FIRE_TICK - CAST_FORM_TICK));
            forward += 0.80D * k;
            height -= 0.25D * k;
        }
        return new double[]{
                this.getX() + fx * forward,
                this.getY() + height,
                this.getZ() + fz * forward
        };
    }

    /**
     * 凝聚特效：1.0~2.2 秒粒子从外圈往手心收，半径随时间收拢；2.2 秒后只剩少量闪烁，表示球已成型。
     */
    private void spawnGatherParticles() {
        int t = this.clientCastTicks;
        if (t < CAST_GATHER_TICK || t > CAST_TOTAL) {
            return;
        }
        double[] palm = palmPos(t);
        boolean gathering = t < CAST_FORM_TICK;
        int count = gathering ? 3 : 1;
        for (int i = 0; i < count; i++) {
            double radius = gathering
                    ? 0.12D + 0.70D * (1.0D - (double) (t - CAST_GATHER_TICK) / (CAST_FORM_TICK - CAST_GATHER_TICK))
                    : 0.16D;
            double ox = (this.random.nextDouble() - 0.5D) * 2.0D * radius;
            double oy = (this.random.nextDouble() - 0.5D) * 2.0D * radius;
            double oz = (this.random.nextDouble() - 0.5D) * 2.0D * radius;
            this.level().addParticle(
                    gathering ? net.minecraft.core.particles.ParticleTypes.ENCHANT
                              : net.minecraft.core.particles.ParticleTypes.END_ROD,
                    palm[0] + ox, palm[1] + oy, palm[2] + oz,
                    -ox * 0.20D, -oy * 0.20D, -oz * 0.20D);
        }
        // 成型后加一点电花，显得球在“嗡嗡”转
        if (!gathering && this.random.nextInt(3) == 0) {
            this.level().addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    palm[0], palm[1], palm[2],
                    (this.random.nextDouble() - 0.5D) * 0.05D,
                    (this.random.nextDouble() - 0.5D) * 0.05D,
                    (this.random.nextDouble() - 0.5D) * 0.05D);
        }
    }

    /** 把整个身体平滑扭向目标（没有 MoveControl，转向得自己来） */
    private void faceTarget(LivingEntity target, float maxStep) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        if (dx * dx + dz * dz > 0.0001D) {
            float wantYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            float deltaYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
            float newYaw = this.getYRot() + Mth.clamp(deltaYaw, -maxStep, maxStep);
            this.setYRot(newYaw);
            this.setYHeadRot(newYaw);
            this.yBodyRot = newYaw;
        }
    }

    // ---------------- 浮空 ----------------

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state,
                                   BlockPos pos) {
        // 浮空生物落地不算摔伤
    }

    /**
     * 地面高度（脚底）——取 MOTION_BLOCKING，半砖/楼梯也算地面。
     */
    double groundY() {
        BlockPos ground = this.level().getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());
        return ground.getY();
    }

    /** 悬停目标高度 = 地面 + 2 格，永远不许更高 */
    double hoverTargetY() {
        return groundY() + HOVER_HEIGHT;
    }

    /** 自然生成的额外骰子：主世界、下界各 15%，末地是老家给 60%，不然权重再高也难碰见 */
    private static final float NATURAL_SPAWN_CHANCE = 0.15F;
    private static final float NATURAL_SPAWN_CHANCE_END = 0.60F;

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,
                                   net.minecraft.world.entity.MobSpawnType spawnType) {
        if (spawnType == net.minecraft.world.entity.MobSpawnType.NATURAL) {
            float chance = NATURAL_SPAWN_CHANCE;
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                    && serverLevel.dimension() == net.minecraft.world.level.Level.END) {
                chance = NATURAL_SPAWN_CHANCE_END;
            }
            if (getRandom().nextFloat() >= chance) {
                return false;
            }
        }
        return super.checkSpawnRules(level, spawnType);
    }

    /**
     * 弓箭类投射物打过来不硬吃，而是短距离瞬移闪开，箭直接落空。
     * 闪的方向是「相对来袭方向的侧后方 ±90°」，距离 3~6 格，仍然保持离地 2 格的飞行高度。
     * 冷却 1 秒，避免连射时疯狂闪烁。近战、爆炸、魔法照常生效。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)
                && this.dodgeCooldown <= 0
                && this.teleportDodge(source)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    /** 短距离瞬移躲投射物：成功则返 true */
    private boolean teleportDodge(DamageSource source) {
        if (this.level().isClientSide) {
            return false;
        }
        var rnd = this.getRandom();
        // 远离箭矢来的方向：朝「背对威胁」的一侧，再随机偏 ±90°
        double away = rnd.nextDouble() * Math.PI * 2.0;
        net.minecraft.world.entity.Entity threat = source.getDirectEntity() != null
                ? source.getDirectEntity() : source.getEntity();
        if (threat != null) {
            away = Math.atan2(this.getZ() - threat.getZ(), this.getX() - threat.getX());
        }
        double ox = this.getX();
        double oy = this.getY();
        double oz = this.getZ();

        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = away + (rnd.nextDouble() - 0.5D) * Math.PI;
            double dist = 5.0D + rnd.nextDouble() * 4.0D;   // 5~9 格，闪得更开
            double tx = this.getX() + Math.cos(angle) * dist;
            double tz = this.getZ() + Math.sin(angle) * dist;
            double ty = this.groundYAt(tx, tz) + HOVER_HEIGHT;
            if (!this.level().noCollision(this,
                    this.getBoundingBox().move(tx - this.getX(), ty - this.getY(), tz - this.getZ()))) {
                continue;
            }
            this.teleportFx(ox, oy, oz);
            this.teleportTo(tx, ty, tz);
            this.teleportFx(tx, ty, tz);
            this.dodgeCooldown = 20;
            // 闪走会打断正在搓的球，不然球会留在原地
            if (this.chargingOrb != null) {
                this.chargingOrb.discard();
                this.chargingOrb = null;
            }
            this.castTicks = -1;
            return true;
        }
        return false;
    }

    /** 瞬移的末影粒子 + 传送音 */
    private void teleportFx(double x, double y, double z) {
        if (this.level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                    x, y + 1.2D, z, 36, 0.35D, 0.9D, 0.35D, 0.55D);
        }
        this.level().playSound(null, x, y, z,
                net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.3F);
    }

    /** 指定水平位置的「地面高度」 */
    private double groundYAt(double x, double z) {
        BlockPos ground = this.level().getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(x, this.getY(), z));
        return ground.getY();
    }

    @Override
    public void remove(RemovalReason reason) {
        // 死掉或被清掉时，手里那颗没打出去的球要跟着销毁，不然会留在世界上
        if (this.chargingOrb != null) {
            this.chargingOrb.discard();
            this.chargingOrb = null;
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // 客户端负责凝聚特效：只在这里跑，不占服务端带宽。
            // 同样按真实时间折算，保证粒子和 cast 动画走同一条时间线
            if (this.entityData.get(DATA_CASTING)) {
                if (this.clientCastStartMs == 0L) {
                    this.clientCastStartMs = System.currentTimeMillis();
                }
                this.clientCastTicks =
                        (int) ((System.currentTimeMillis() - this.clientCastStartMs) / 50L);
            } else {
                this.clientCastTicks = 0;
                this.clientCastStartMs = 0L;
            }
            this.spawnGatherParticles();
            return;
        }
        this.fallDistance = 0.0F;

        // 硬顶：离地 2 格就是天花板，多一公分都不给
        double ceilingY = hoverTargetY();
        if (this.getY() > ceilingY) {
            this.setPos(this.getX(), ceilingY, this.getZ());
            Vec3 motion = this.getDeltaMovement();
            if (motion.y > 0.0D) {
                this.setDeltaMovement(motion.x, 0.0D, motion.z);
            }
        }

        if (this.castCooldown > 0) {
            this.castCooldown--;
        }
        if (this.dodgeCooldown > 0) {
            this.dodgeCooldown--;
        }

        LivingEntity target = this.getTarget();
        boolean chasing = target != null && target.isAlive() && !target.isSpectator();
        Vec3 motion = this.getDeltaMovement();

        if (this.isCasting()) {
            // 施法：原地悬停，只保持离地 2 格 + 身体转向目标，不往前冲
            double diff = ceilingY - this.getY();
            this.setDeltaMovement(motion.x * 0.45D,
                    Mth.clamp(diff * 0.09D, -0.14D, 0.18D),
                    motion.z * 0.45D);
            if (chasing) {
                this.faceTarget(target, 24.0F);
            }
        } else if (chasing) {
            // 自己算追击速度：朝目标阻尼逼近，高度压在「地面 + 2 格」以下
            double wantYHeight = Math.min(target.getY() + 1.2D, ceilingY);
            Vec3 diff = new Vec3(target.getX() - this.getX(),
                    wantYHeight - this.getY(),
                    target.getZ() - this.getZ());
            double dist = diff.length();
            if (dist > 1.8D) {
                Vec3 want = diff.scale(CHASE_SPEED / dist);
                this.setDeltaMovement(
                        motion.x + (want.x - motion.x) * 0.22D,
                        motion.y + (want.y - motion.y) * 0.22D,
                        motion.z + (want.z - motion.z) * 0.22D);
            } else {
                this.setDeltaMovement(motion.x * 0.7D, motion.y * 0.7D, motion.z * 0.7D);
            }
            // 没有 MoveControl 就不会自动转身，这里把整个身体扭向目标（不只是头）
            this.faceTarget(target, 18.0F);
        } else {
            // 没有目标：归位到 2 格，稳定悬停 + 极轻微呼吸浮动
            double diff = ceilingY - this.getY();
            double bob = Mth.sin((this.tickCount + this.getId() * 7) * 0.07F) * 0.010D;
            this.setDeltaMovement(motion.x * 0.86D,
                    Mth.clamp(diff * 0.09D, -0.14D, 0.18D) + bob,
                    motion.z * 0.86D);
        }

        // 疾飞判定：真的有速度，或者离目标还远。同步给客户端决定播 fly 还是 idle
        boolean flyingNow = chasing && !this.isCasting()
                && (this.getDeltaMovement().horizontalDistanceSqr() > 0.0025D
                        || this.distanceToSqr(target.getX(), target.getY(), target.getZ()) > 9.0D);
        if (this.entityData.get(DATA_FLYING) != flyingNow) {
            this.entityData.set(DATA_FLYING, flyingNow);
        }
        boolean castingNow = this.isCasting();
        if (this.entityData.get(DATA_CASTING) != castingNow) {
            this.entityData.set(DATA_CASTING, castingNow);
        }
    }

    @Override
    public void travel(Vec3 travelVec) {
        if (this.isNoGravity() && !this.isInWater() && !this.isInLava()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(
                    Mth.clamp(motion.x, -0.5D, 0.5D),
                    Mth.clamp(motion.y, -0.35D, 0.35D),
                    Mth.clamp(motion.z, -0.5D, 0.5D));
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.98D));
            this.fallDistance = 0.0F;
        } else {
            super.travel(travelVec);
        }
    }

    /** 10 格内起手搓光球：全程原地悬停、身体转向目标，3 秒后收手进冷却 */
    private static final class HolyCastGoal extends Goal {
        private final AngelEnderman mob;

        HolyCastGoal(AngelEnderman mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.mob.getTarget();
            return target != null && target.isAlive() && !target.isSpectator()
                    && this.mob.canStartCast()
                    && this.mob.distanceToSqr(target) <= CAST_RANGE * CAST_RANGE;
        }

        @Override
        public void start() {
            this.mob.beginCast();
        }

        @Override
        public void tick() {
            this.mob.advanceCast();
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }

        @Override
        public boolean canContinueToUse() {
            // 起手后不中途取消，一定把 3 秒走完（避免动画卡在半截）
            return this.mob.isCasting();
        }

        @Override
        public void stop() {
        }
    }

    /** 末影珍珠 2~4 颗（抢夺每级再 0~2 颗）；恶魔之羽固定 1 根；恶魔珍珠固定 1 颗 */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);
        int pearls = 2 + getRandom().nextInt(3) + getRandom().nextInt(1 + lootingLevel * 2);
        spawnAtLocation(new ItemStack(Items.ENDER_PEARL, pearls));
        spawnAtLocation(new ItemStack(ModItems.DEMON_FEATHER, 1));
        spawnAtLocation(new ItemStack(ModItems.DEMON_PEARL, 1));
    }

    // ---------------- GeckoLib ----------------
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_FLY = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ANIM_CAST = RawAnimation.begin().thenPlay("cast");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, this::animate));
    }

    private PlayState animate(AnimationState<AngelEnderman> state) {
        // cast 是 thenPlay（只播一次）。服务端施法状态会多挂几 tick 等客户端追平，
        // 但动画 60 tick 就播完了，播完还继续 setAndContinue 会让它从头重播 ——
        // 那样手会突然抽回起手姿势。所以客户端过了 62 tick 就自己切走。
        if (this.entityData.get(DATA_CASTING) && this.clientCastTicks < 62) {
            return state.setAndContinue(ANIM_CAST);
        }
        if (this.entityData.get(DATA_FLYING)) {
            return state.setAndContinue(ANIM_FLY);
        }
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }
}
