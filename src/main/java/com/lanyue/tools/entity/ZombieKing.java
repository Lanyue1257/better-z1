package com.lanyue.tools.entity;

import com.lanyue.tools.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import com.lanyue.tools.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Display;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import java.util.EnumSet;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import org.joml.Vector3f;

/**
 * 僵王：竞技场的主人。
 * 血量 200、攻 12、护甲 10、80% 击退抗性，自带墨绿 Boss 血条。
 * 模型走 GeckoLib（geo/zombie_king.geo.json），三格高，动画由模型文件驱动。
 * 只通过祭坛召唤或指令生成，不会自然刷出。
 */
public class ZombieKing extends Zombie implements GeoEntity {

    /**
     * 岩浆里原版只给 2% 的推进力（{@code moveRelative(0.02F)}），莱纳会被流出来的岩浆卡在原地。
     * 免疫火焰的 Boss 不该被岩浆拦住，这里把推进力放大到 12% 并保留上浮，让它能蹚过去。
     */
    @Override
    public void travel(Vec3 travelVector) {
        if (!this.isInLava() || this.level().isClientSide || !this.isEffectiveAi()) {
            super.travel(travelVector);
            return;
        }
        this.moveRelative(0.12F, travelVector);
        this.move(MoverType.SELF, this.getDeltaMovement());
        Vec3 dm = this.getDeltaMovement().scale(0.7D);
        this.setDeltaMovement(dm.x, dm.y + 0.05D, dm.z);
        this.fallDistance = 0.0F;
    }

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    /** 临时：移动状态直接播 run，方便在游戏里直接看到跑姿（突进技能做好后改回 walk） */
    private static final RawAnimation ANIM_RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation ANIM_ATTACK = RawAnimation.begin()
            .then("attack", Animation.LoopType.PLAY_ONCE);

    /** 死亡：力竭跪倒，只播一次，最后一帧保持住直到实体移除 */
    private static final RawAnimation ANIM_DEATH = RawAnimation.begin()
            .then("death", Animation.LoopType.HOLD_ON_LAST_FRAME);
    /** death 动画 4 秒 = 80 tick，死亡后整体保留 82 tick 播完再消失 */
    private static final int DEATH_ANIM_TICKS = 80;
    private static final int DEATH_KEEP_TICKS = DEATH_ANIM_TICKS + 2;
    /** 倒地 1.5 秒（30 tick）之后才启动淡出 */
    private static final int DEATH_FADE_START_TICKS = 30;
    /** 自己的死亡计时，替代原版 deathTime */
    private int deathTicks;
    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    // ---------------- 技能表 ----------------
    /**
     * 一个技能的全部节拍参数。
     *
     * @param anim      animation.json 里的动画名（同时也是技能 id）
     * @param animTicks 这个动画有多长（tick），必须和 animation.json 里的 animation_length 对齐
     * @param hitDelay  出手后第几 tick 结算伤害（对齐剑落到最低点的那一刻）
     * @param cooldown  两次出手之间的最小间隔（tick），必须 ≥ animTicks，否则动画会被下一次打断
     */
    private record SkillSpec(String anim, int animTicks, int hitDelay, int cooldown) {
    }

    private static final Map<String, SkillSpec> SKILLS = new LinkedHashMap<>();
    private static final Map<String, RawAnimation> SKILL_ANIMS = new LinkedHashMap<>();

    static {
        // 普通攻击：动画 0.3 秒，第 2 tick 命中，1 秒一次
        addSkill(new SkillSpec("attack", 6, 2, 20));
        // 跃起下劈：动画 2.2 秒，落地定格 0.5 秒再缓缓举剑，第 16 tick 砸地结算
        addSkill(new SkillSpec("leap_slam", 44, 16, 80));
        // 回旋斩：平 A 三下后放，2 秒持续旋转
        addSkill(new SkillSpec("whirl", 40, 0, 120));
        // 半血狂暴怒吼：3 秒，最后 1 秒缓缓抬头收势
        addSkill(new SkillSpec("enrage", 60, 16, 0));
        // 三连大地裂：一次重劈 2.1 秒 + 0.3 秒缓冲，×3 = 6.9 秒，第 22/70/118 tick 各结算一次
        addSkill(new SkillSpec("slam3", 138, 22, 200));
        // 以后加技能就在这里加一行（动画名要和 Blockbench 导出的animation.json 里一致），例如：
        // addSkill(new SkillSpec("charge_hit", 40, 30, 60));   // 蓄力 2 秒，第 1.5 秒命中
        // addSkill(new SkillSpec("sweep", 20, 12, 30));        // 横扫 1 秒
    }

    private static void addSkill(SkillSpec spec) {
        SKILLS.put(spec.anim(), spec);
        SKILL_ANIMS.put(spec.anim(), RawAnimation.begin()
                .then(spec.anim(), Animation.LoopType.PLAY_ONCE));
    }

    /** 服务端写给客户端的：当前正在播的技能名 + 还剩几 tick。客户端只读 */
    private static final EntityDataAccessor<String> SKILL_ANIM =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SKILL_TICKS =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.INT);
    /** 是否在追人：客户端拿不到 Mob 的 target，靠这个同步下去决定跑姿/走姿 */
    private static final EntityDataAccessor<Boolean> CHASING =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.BOOLEAN);
    /** 是否冲刺（4 格外）：true 播 run 并加速，false 播 walk */
    private static final EntityDataAccessor<Boolean> RUSHING =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.BOOLEAN);
    /** 半血狂暴：眼睛转深红，客户端据此换发光贴图 */
    private static final EntityDataAccessor<Boolean> ENRAGED =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.BOOLEAN);
    /** 正在死亡：客户端血量不同步，靠这个标记通知客户端切到 death 动画 */
    private static final EntityDataAccessor<Boolean> DYING =
            SynchedEntityData.defineId(ZombieKing.class, EntityDataSerializers.BOOLEAN);

    private int skillCooldown = 0;
    /** 平 A 连击计数，满 3 接回旋斩 */
    private int attackChain = 0;
    /** 攒满了，等冷却/动画结束就放回旋斩 */
    private boolean pendingWhirl = false;
    /** 回旋斩收尾，紧接着补一发跳劈 */
    private boolean pendingLeap = false;
    /** 怒吼完接三连大地裂 */
    private boolean pendingSlam3 = false;
    /** 半血大招是否已经放过了 */
    private boolean enrageUsed = false;
    /** 出场怒吼的剩余 tick（期间无敌、不动、不打人） */
    private int introTicks = 0;
    /** 地裂波浪的排队状态 */
    private int crackTicks = 0;
    private float crackYaw = 0.0F;
    private double crackX = 0.0D;
    private double crackY = 0.0D;
    private double crackZ = 0.0D;
    /** 还没轮到的格子（从近到远排） */
    private final List<BlockPos> wavePending = new ArrayList<>();
    /** 已经弹起来、正等着落回的格子 */
    private final List<Lifted> waveAir = new ArrayList<>();
    private int waveTimer = 0;

    /** 一块被顶起来的地表方块（用悬浮的落沙实体做抛物线，方块本体暂时清空） */
    private static final class Lifted {
        final BlockPos pos;
        final BlockState state;
        final BlockState above;
        final Display.BlockDisplay block;
        float progress;

        Lifted(BlockPos pos, BlockState state, BlockState above, Display.BlockDisplay block) {
            this.pos = pos;
            this.state = state;
            this.above = above;
            this.block = block;
            this.progress = 0.0F;
        }
    }
    /** 跳劈落地定格期间锁死朝向 */
    private boolean yawLocked = false;
    private float lockedYaw = 0.0F;
    /** 移动状态滞回：速度瞬间掉到 0（撞上玩家/攻击停顿）时别立刻切 idle，否则跑姿会疯狂抽搐 */
    private int movingGrace = 0;
    private SkillSpec pendingSkill = null;
    private Entity pendingTarget = null;
    private int pendingHitTicks = 0;
    /** 连续多少 tick 没打中过目标（用来治玩家控距风筝） */
    private int noHitTicks = 0;
    /** 狂暴攻击力加成的 modifier id */
    private static final java.util.UUID ENRAGE_ATK_ID = java.util.UUID.fromString("6f1b2c3d-4e5f-4a6b-9c7d-8e9f0a1b2c3d");

    /** 技能伤害统一出口：狂暴状态整体乘 1.15，和属性那 +3 正好一个档 */
    private float scaled(double mult) {
        double dmg = ATTACK_DAMAGE * mult;
        if (this.entityData.get(ENRAGED)) {
            dmg *= 1.15D;
        }
        return (float) dmg;
    }
    /** 平 A 命中次数，攒够 6 下换一发跳劈（独立于 3 下接回旋斩的那套计数） */
    private int hitStreak = 0;

    public static final double MAX_HEALTH = 300.0D;
    public static final double ATTACK_DAMAGE = 16.2D;
    public static final double ARMOR = 10.0D;
    public static final double KNOCKBACK_RESISTANCE = 1.0D;
    /** 移动速度：普通僵尸 0.23，跑姿要真跑起来，提到 0.33 */
    public static final double MOVEMENT_SPEED = 0.33D;

    /** 玩家离它超过这个距离（格），它就走回祭坛中心 */
    public static final double HOME_RADIUS = 48.0D;

    /** 多久检查一次"玩家还在不在" */
    private static final int HOME_CHECK_INTERVAL = 20;

    /** 它的"家"：祭坛正上方；为 null 时取出生点 */
    private BlockPos home;

    public ZombieKing(EntityType<? extends Zombie> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
        setBaby(false);
        this.xpReward = 2500;
        // 大个子容易卡节点，给寻路多留搜索余量
        this.getNavigation().setMaxVisitedNodesMultiplier(4.0F);
        // 走路直接跨上 1 格方块，不用跳
        this.setMaxUpStep(1.05F);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        setBaby(false);
        equipKingGear();
        // 现身先吼一嗓子
        this.level().playSound(null, getX(), getY(), getZ(),
                ModSounds.ZOMBIE_KING_ROAR, SoundSource.HOSTILE, 2.2F, 0.8F);
        // 出场演出：怒吼动画 3 秒，全程无敌、原地不动、不打人
        this.introTicks = 60;
        this.setInvulnerable(true);
        this.entityData.set(SKILL_ANIM, "enrage");
        this.entityData.set(SKILL_TICKS, 60);
        this.skillCooldown = 60;
        return result;
    }

    private void equipKingGear() {
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
        setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        // 空手：他的剑是战利品，由 loot_tables 掉出
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        setDropChance(EquipmentSlot.CHEST, 0.0F);
        setDropChance(EquipmentSlot.LEGS, 0.0F);
        setDropChance(EquipmentSlot.FEET, 0.0F);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    /** 别变成溺尸 */
    @Override
    protected boolean convertsInWater() {
        return false;
    }

    /** 受击音效：换成低沉的低吼，而不是原版僵尸那种短促的“呃” */
    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.ZOMBIE_KING_HURT;
    }

    /** 待机音效：平时自己哼哼的低吟 */
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.ZOMBIE_KING_AMBIENT;
    }

    /** 死亡音效：倒下时的长吼 */
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ZOMBIE_KING_DEATH;
    }

    /** 只吼一声就够了，不要被打一次连叫两下 */
    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }

    /** 两次受击叫声之间至少间隔多少 tick（20 tick = 1 秒） */
    private static final long HURT_SOUND_COOLDOWN = 30L;

    private long lastHurtSoundAt = Long.MIN_VALUE / 2;

    /**
     * 连着挨两剑只吼一声。
     * 冷却窗口内再被打就直接静音，等音效放完（约 1.5 秒）才允许下一次。
     */
    @Override
    protected void playHurtSound(DamageSource damageSource) {
        long now = this.level().getGameTime();
        if (now - this.lastHurtSoundAt < HURT_SOUND_COOLDOWN) {
            return;
        }
        this.lastHurtSoundAt = now;
        super.playHurtSound(damageSource);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKILL_ANIM, "");
        this.entityData.define(SKILL_TICKS, 0);
        this.entityData.define(CHASING, false);
        this.entityData.define(RUSHING, false);
        this.entityData.define(ENRAGED, false);
        this.entityData.define(DYING, false);
    }

    @Override
    public void tick() {
        super.tick();
        boolean movingNow = getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D;
        if (movingNow) {
            movingGrace = 8;
        } else if (movingGrace > 0) {
            movingGrace--;
        }
        if (level().isClientSide) {
            return;
        }
        // 死亡后只负责把倒下的动画走完，其余 AI 全部停手
        if (this.isDeadOrDying() || this.entityData.get(DYING)) {
            int deathLeft = this.entityData.get(SKILL_TICKS);
            if (deathLeft > 0) {
                this.entityData.set(SKILL_TICKS, deathLeft - 1);
            }
            return;
        }
        if (skillCooldown > 0) {
            skillCooldown--;
        }
        // 出场怒吼：原地立正吼完再动手
        if (introTicks > 0) {
            introTicks--;
            getNavigation().stop();
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            setTarget(null);
            Player watcher = level().getNearestPlayer(this, 24.0D);
            if (watcher != null) {
                getLookControl().setLookAt(watcher, 30.0F, 30.0F);
            }
            if (introTicks == 44) {
                // 与半血怒吼同一帧爆发：动画第 16 tick 打出范围冲击
                roarShock();
            }
            if (introTicks <= 0) {
                setInvulnerable(false);
                this.entityData.set(SKILL_TICKS, 0);
            } else {
                this.entityData.set(SKILL_TICKS, introTicks);
                return;
            }
        }
        if (tickCount % 20 == 0) {
            LivingEntity cur = getTarget();
            if (cur == null || !cur.isAlive()) {
                Player nearest = level().getNearestPlayer(this, 48.0D);
                if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                    setTarget(nearest);
                }
            }
        }
        LivingEntity chaseCheck = getTarget();
        boolean chasing = chaseCheck != null && chaseCheck.isAlive();
        this.entityData.set(CHASING, chasing);
        // 4 格外切奔跑，3.5 格内退回走路（留 0.5 格滞回，免得边界上来回抖）
        boolean rushing = this.entityData.get(RUSHING);
        if (chasing) {
            double d2 = distanceToSqr(chaseCheck);
            if (rushing && d2 < 12.25D) {
                rushing = false;
            } else if (!rushing && d2 > 16.0D) {
                rushing = true;
            }
        } else {
            rushing = false;
        }
        this.entityData.set(RUSHING, rushing);
        boolean enraged = this.entityData.get(ENRAGED);
        AttributeInstance speedAttr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            // 红眼狂暴：脚步稍微快一点，别离谱
            double want = rushing ? (enraged ? 0.52D : 0.45D) : (enraged ? 0.37D : 0.33D);
            if (Math.abs(speedAttr.getBaseValue() - want) > 1.0E-4D) {
                speedAttr.setBaseValue(want);
            }
        }
        // 半血狂暴：全场只放一次，先怒吼再连劈
        if (!this.enrageUsed && getHealth() <= MAX_HEALTH * 0.5D
                && pendingSkill == null && skillCooldown == 0) {
            this.enrageUsed = true;
            this.entityData.set(ENRAGED, true);
            // 狂暴后属性攻击力 +3（平 A 走属性结算，技能伤害在 scaled() 里同步放大）
            AttributeInstance atkAttr = getAttribute(Attributes.ATTACK_DAMAGE);
            if (atkAttr != null) {
                atkAttr.removeModifier(ENRAGE_ATK_ID);
                atkAttr.addTransientModifier(new AttributeModifier(ENRAGE_ATK_ID,
                        "zombie_king_enrage", 2.4D, AttributeModifier.Operation.ADDITION));
            }
            this.pendingSlam3 = true;
            castSkill("enrage", getTarget());
        }
        int left = this.entityData.get(SKILL_TICKS);
        SkillSpec active = pendingSkill;
        if (left > 0) {
            // 跃起段持续朝目标推，不然冲量被地面摩擦吃掉就成了"原地起跳"
            if (active != null && "leap_slam".equals(active.anim())
                    && pendingTarget != null && pendingTarget.isAlive()) {
                int elapsed = active.animTicks() - left;
                if (elapsed >= 1 && elapsed <= 13) {
                    Vec3 to = pendingTarget.position().subtract(this.position());
                    if (to.lengthSqr() > 0.04D) {
                        Vec3 dir = to.normalize();
                        setDeltaMovement(dir.x * 0.58D, getDeltaMovement().y, dir.z * 0.58D);
                        hurtMarked = true;
                    }
                }
            }
            // 落地定格那 0.5 秒：朝向锁死在砸下去那一刻，直到起身才重新看玩家
            if (active != null && "leap_slam".equals(active.anim())) {
                int elapsed = active.animTicks() - left;
                boolean freeze = elapsed >= 17 && elapsed <= 38;
                if (freeze && !this.yawLocked) {
                    this.lockedYaw = getYRot();
                    this.yawLocked = true;
                } else if (!freeze && this.yawLocked) {
                    this.yawLocked = false;
                }
                if (freeze) {
                    // 直接绕过自己的拦截器，把朝向按回砸下去那一刻
                    super.setYRot(this.lockedYaw);
                    super.setYHeadRot(this.lockedYaw);
                    super.setYBodyRot(this.lockedYaw);
                    this.yBodyRotO = this.lockedYaw;
                }
            }
            // 三连大地裂：全程抗性 3，三次落点各劈一道 20 格地裂
            if (active != null && "slam3".equals(active.anim())) {
                int elapsed = active.animTicks() - left;
                this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 2, false, false, false));
                if (elapsed == 22 || elapsed == 70 || elapsed == 118) {
                    crackSlam();
                }
            }
            // 回旋斩：可以边走边转，模型由客户端隐藏，视觉上是一道龙卷风
            if (active != null && "whirl".equals(active.anim())) {
                int elapsed = active.animTicks() - left;
                if (elapsed > 0 && elapsed <= 35 && elapsed % 5 == 0) {
                    whirlHit();
                }
                if (this.level() instanceof ServerLevel sl) {
                    // 下窄上宽的螺旋风柱：内层金、外层淡黄，层层扭转
                    for (int layer = 0; layer < 9; layer++) {
                        double hf = layer / 8.0D;
                        double radius = 1.5D + hf * 2.9D;
                        double a = elapsed * 1.8D + hf * 2.5D;
                        double py = getY() + 0.15D + hf * 4.4D;
                        for (int k = 0; k < 2; k++) {
                            double aa = a + k * Math.PI;
                            sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.80F, 0.12F), 2.2F),
                                    getX() + Math.cos(aa) * radius, py, getZ() + Math.sin(aa) * radius,
                                    1, 0, 0, 0, 0);
                        }
                        // 白色内芯：每一层都有，越往上越高
                        sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.97F, 0.80F), 1.3F),
                                getX() + Math.cos(a + 0.8D) * radius * 0.5D, py,
                                getZ() + Math.sin(a + 0.8D) * radius * 0.5D, 1, 0, 0, 0, 0);
                    }
                    // 白风再往上收一段，比黄色部分更高
                    for (int layer = 9; layer < 13; layer++) {
                        double hf = layer / 12.0D;
                        double radius = 1.5D + hf * 2.9D;
                        double a = elapsed * 1.8D + hf * 2.5D;
                        double py = getY() + 0.15D + hf * 5.6D;
                        sl.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.97F, 0.82F), 1.0F),
                                getX() + Math.cos(a) * radius * 0.8D, py,
                                getZ() + Math.sin(a) * radius * 0.8D, 1, 0, 0, 0, 0);
                    }
                    // 底部扬尘
                    sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2D, getZ(), 4, 2.2D, 0.15D, 2.2D, 0.01D);
                }
            }
            this.getNavigation().stop();   // 施法中锁住寻路，落地定格时才会真站着不动
            this.entityData.set(SKILL_TICKS, left - 1);
            if (left - 1 == 0) {
                // 回旋斩一收尾立刻接跳劈，别留空档
                if (active != null && "whirl".equals(active.anim())) {
                    this.pendingLeap = true;
                }
                // 三连劈打完，抗性撤销
                if (active != null && "slam3".equals(active.anim())) {
                    this.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                }
                pendingSkill = null;   // 技能播完，可以接下一个
            }
        }

        // 怒吼完接三连大地裂
        if (this.pendingSlam3 && pendingSkill == null) {
            LivingEntity slamTarget = getTarget();
            if (slamTarget == null || !slamTarget.isAlive()) {
                slamTarget = level().getNearestPlayer(this, 32.0D);
            }
            this.skillCooldown = 0;
            if (castSkill("slam3", slamTarget)) {
                this.pendingSlam3 = false;
            }
        }

        // 地裂波浪：一格一格往外推，先弹起的先落回
        if (this.level() instanceof ServerLevel waveLevel) {
            for (Iterator<Lifted> it = this.waveAir.iterator(); it.hasNext(); ) {
                Lifted l = it.next();
                l.progress += 0.05F;   // 20 tick 走完一次弹起-落回
                if (l.progress >= 1.0F) {
                    l.block.discard();
                    waveLevel.setBlock(l.pos.above(), l.above, 3);
                    waveLevel.setBlock(l.pos, l.state, 3);
                    it.remove();
                } else {
                    // 正弦弧线：平滑升到一格高，再平滑落回
                    double h = Math.sin(l.progress * Math.PI) * 1.0D;
                    l.block.setPos(l.pos.getX() + 0.5D, l.pos.getY() + h, l.pos.getZ() + 0.5D);
                }
            }
            if (!this.wavePending.isEmpty()) {
                if (this.waveTimer > 0) {
                    this.waveTimer--;
                } else {
                    liftBlock(waveLevel, this.wavePending.remove(0));
                    this.waveTimer = 0;   // 每 tick 往外推一格，浪跑得快
                }
            }
        }

        // 三下平 A 攒满 → 回旋斩（等当前动作和冷却结束）
        if (this.pendingWhirl && pendingSkill == null && skillCooldown == 0) {
            LivingEntity whirlTarget = getTarget();
            if (whirlTarget == null || !whirlTarget.isAlive()) {
                this.pendingWhirl = false;
            } else if (castSkill("whirl", whirlTarget)) {
                this.pendingWhirl = false;
            }
        }

        // 回旋斩收尾 → 立刻跳劈（无视距离和冷却，combo 不能断）
        if (this.pendingLeap && pendingSkill == null) {
            LivingEntity leapTarget = getTarget();
            if (leapTarget == null || !leapTarget.isAlive()) {
                this.pendingLeap = false;
            } else {
                this.skillCooldown = 0;
                if (castSkill("leap_slam", leapTarget)) {
                    this.pendingLeap = false;
                }
            }
        }

        // 奔跑到 4~9 格外就跃起下劈扑过去
        if (pendingSkill == null && skillCooldown == 0 && tickCount % 5 == 0) {
            LivingEntity target = getTarget();
            if (target != null && target.isAlive() && !target.isSpectator()) {
                double d2 = distanceToSqr(target);
                if (d2 >= 25.0D && d2 <= 81.0D && castSkill("leap_slam", target)) {
                    Vec3 dir = new Vec3(target.getX() - getX(), 0.0D, target.getZ() - getZ()).normalize();
                    setDeltaMovement(dir.x * 0.58D, 0.45D, dir.z * 0.58D);
                    hurtMarked = true;
                }
            }
        }

        // 治控距：连续 5 秒一次都没打中，就直接起跳劈过去
        LivingEntity antiKite = getTarget();
        if (antiKite == null || !antiKite.isAlive()) {
            this.noHitTicks = 0;
        } else {
            this.noHitTicks++;
            double ad = distanceToSqr(antiKite);
            if (this.noHitTicks >= 100 && pendingSkill == null && ad >= 4.0D && ad <= 196.0D) {
                this.noHitTicks = 0;
                this.skillCooldown = 0;
                if (castSkill("leap_slam", antiKite)) {
                    Vec3 dir = new Vec3(antiKite.getX() - getX(), 0.0D, antiKite.getZ() - getZ()).normalize();
                    setDeltaMovement(dir.x * 0.66D, 0.5D, dir.z * 0.66D);
                    hurtMarked = true;
                }
            }
        }

        if (pendingHitTicks > 0) {
            pendingHitTicks--;
            if (pendingHitTicks == 0) {
                Entity t = pendingTarget;
                SkillSpec spec = pendingSkill;
                pendingTarget = null;
                if (spec != null && "leap_slam".equals(spec.anim())) {
                    slamHit();
                } else if (spec != null && "enrage".equals(spec.anim())) {
                    roarShock();
                } else if (t != null && t.isAlive() && !t.isSpectator() && this.inMeleeRange(t, 0.6D)) {
                    // 2 tick 内目标可能跑开，超出近战范围就不再结算（多给 0.6 格余量）
                    if (super.doHurtTarget(t)) {
                        this.noHitTicks = 0;
                        this.hitStreak++;
                        if (this.hitStreak >= 6) {
                            // 六下平 A 攒满，换一发跳劈（和三下接回旋斩的计数互不干扰）
                            this.hitStreak = 0;
                            this.pendingLeap = true;
                        }
                    }
                }
            }
        }

        if (home == null) {
            home = blockPosition().immutable();
        }
        if (tickCount % HOME_CHECK_INTERVAL == 0) {
            checkGoHome();
        }
    }

    /**
     * 周围 {@link #HOME_RADIUS} 格内没有活着的玩家时，回到祭坛正中心。
     * 传送时顺手清掉仇恨与寻路，免得它一路小跑回来。
     */
    private void checkGoHome() {
        if (home == null) {
            return;
        }
        Player nearest = null;
        double best = HOME_RADIUS * HOME_RADIUS;
        for (Player p : level().players()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            double d = p.distanceToSqr(this);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        if (nearest != null) {
            return;
        }

        double x = home.getX() + 0.5D;
        double y = home.getY();
        double z = home.getZ() + 0.5D;
        if (distanceToSqr(x, y, z) < 4.0D) {
            return;   // 已经在家门口，不用来回闪
        }
        // 家里被方块堵住就别硬塞，站着等
        if (!level().getBlockState(home).canBeReplaced()
                || !level().getBlockState(home.above()).canBeReplaced()) {
            return;
        }

        getNavigation().stop();
        setTarget(null);
        teleportTo(x, y, z);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0.0F;

        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, x, y + 1.2D, z, 50, 0.5D, 1.0D, 0.5D, 0.15D);
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.8D, z, 20, 0.4D, 0.8D, 0.4D, 0.02D);
            server.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F, 0.7F);
        }
    }

    /** 由祭坛召唤时写入 */
    public void setHome(BlockPos pos) {
        this.home = pos == null ? null : pos.immutable();
    }

    // ---------------- 常驻：不消失、不怕火与岩浆 ----------------

    /** 不走原版的距离清除，召唤出来的 boss 必须一直待着 */
    @Override
    public void checkDespawn() {
        // 什么都不做
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /** 彻底免疫击退：属性拉满 + 连外力推移都吃掉 */
    @Override
    public void knockback(double strength, double x, double z) {
        // 不动
    }

    @Override
    public void push(double x, double y, double z) {
        // 爆炸、活塞、水流推不动
    }

    /** 回旋斩全程霸体：任何伤害都吃不到，打完才恢复可选中 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isWhirling() || isEnraging()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    /** 死亡：先锁死死亡动画，让倒下的过程能完整播出来 */
    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide) {
            this.pendingSkill = null;
            this.pendingTarget = null;
            this.skillCooldown = 0;
            this.yawLocked = false;
            this.entityData.set(SKILL_ANIM, "death");
            this.entityData.set(SKILL_TICKS, DEATH_ANIM_TICKS);
            this.entityData.set(CHASING, false);
            this.entityData.set(RUSHING, false);
            this.entityData.set(DYING, true);
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        }
        super.die(source);
    }

    /** 原版 20 tick 就移除；这里用自建计时，并把 deathTime 一直压成 0，杜绝原版那套侧身倒地 */
    @Override
    protected void tickDeath() {
        this.deathTime = 0;
        ++this.deathTicks;
        if (this.deathTicks >= DEATH_KEEP_TICKS && !this.level().isClientSide) {
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    /**
     * 尸体消散进度：0 = 完全实体，1 = 完全透明。
     * 前一半（倒地过程）保持不透明，后一半慢慢淡出。
     */
    public float deathFadeProgress(float partialTick) {
        if (!this.entityData.get(DYING) && !this.isDeadOrDying()) {
            return 0.0F;
        }
        float elapsed = (DEATH_ANIM_TICKS - this.entityData.get(SKILL_TICKS)) + partialTick;
        float start = DEATH_FADE_START_TICKS;
        if (elapsed <= start) {
            return 0.0F;
        }
        float t = (elapsed - start) / (DEATH_ANIM_TICKS - start);
        return Math.max(0.0F, Math.min(1.0F, t));
    }

    /** 定格期间任何转向请求都拦掉 */
    @Override
    public void setYRot(float yaw) {
        if (this.yawLocked) {
            return;
        }
        super.setYRot(yaw);
    }

    @Override
    public void setYHeadRot(float yaw) {
        if (this.yawLocked) {
            return;
        }
        super.setYHeadRot(yaw);
    }

    @Override
    public void setYBodyRot(float yaw) {
        if (this.yawLocked) {
            return;
        }
        super.setYBodyRot(yaw);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isWhirling() || isEnraging() || source.is(DamageTypeTags.IS_FIRE) || super.isInvulnerableTo(source);
    }

    // ---------------- 存档 ----------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putBoolean("HasKingHome", true);
            tag.putLong("KingHome", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("HasKingHome")) {
            home = BlockPos.of(tag.getLong("KingHome"));
        }
    }

    // ---------------- AI：不用僵尸那套寻路，直接朝玩家直线推进 ----------------

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new KingChaseGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // 目标优先级：玩家 > 打它的 > 铁傀儡 > 村民/流浪商人
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false, e -> true));
    }

    /** 想打谁打谁：村民、流浪商人、铁傀儡、其他怪都算，只是不打自己同类 */
    @Override
    public boolean canAttack(LivingEntity target) {
        if (target == this || target instanceof ZombieKing) {
            return false;
        }
        return super.canAttack(target);
    }

    /** 正在放技能（这段时间不接受移动指令） */
    public boolean isCasting() {
        return this.entityData.get(SKILL_TICKS) > 0;
    }

    /** 客户端读：剩余技能 tick */
    public int getSkillTicks() {
        return this.entityData.get(SKILL_TICKS);
    }

    /** 客户端读：当前技能名 */
    public String getSkillAnim() {
        return this.entityData.get(SKILL_ANIM);
    }

    /**
     * 是否还锁着走位和出手。
     * 跳劈的动画是 2.2 秒，但动作在 1.35 秒就完事了，后面只是收剑 ——
     * 那段时间不能傻站着挨打，所以只锁到定格结束为止。
     */
    public boolean isCombatLocked() {
        SkillSpec s = this.pendingSkill;
        int left = this.entityData.get(SKILL_TICKS);
        if (s == null || left <= 0) {
            return false;
        }
        if ("whirl".equals(s.anim())) {
            return false;   // 旋风边转边追
        }
        if ("enrage".equals(s.anim()) || "slam3".equals(s.anim())) {
            return true;    // 怒吼和三连劈全程站桩
        }
        if ("leap_slam".equals(s.anim())) {
            return s.animTicks() - left < 27;
        }
        return true;
    }

    /** 正在怒吼（这段无敌） */
    public boolean isEnraging() {
        return "enrage".equals(this.entityData.get(SKILL_ANIM)) && this.entityData.get(SKILL_TICKS) > 0;
    }

    /** 半血狂暴中（眼睛是深红的） */
    public boolean isEnraged() {
        return this.entityData.get(ENRAGED);
    }

    /** 正在放回旋斩（客户端据此隐藏模型、只留旋风） */
    public boolean isWhirling() {
        return "whirl".equals(this.entityData.get(SKILL_ANIM)) && this.entityData.get(SKILL_TICKS) > 0;
    }

    /**
     * 近战够得着的水平余量：自身箱子水平外扩这么多再和目标箱子比。
     *
     * <p>1.3 是照"对玩家保持原样"定的：莱纳半宽 0.4 + 1.3 + 玩家半宽 0.3 = 2.0 格，
     * 和原来那条"中心距 ≤ 2 格"完全等价，所以打玩家的手感、搭高台的打法都不变。</p>
     *
     * <p>换来的好处是对大型 boss 也成立——原来用中心点比距离，4 格宽的 boss 箱体相贴时
     * 中心距最少也有 2.4 格（d²=5.76 > 4），门槛永远到不了，普攻一次都打不出来。
     * 改成箱体判据后，箱体之间留 1.3 格就能砍，体格越大越不吃亏。</p>
     */
    private static final double MELEE_PAD = 1.3D;

    /** 竖直方向不外扩，避免它凭空打到高台上的玩家。 */
    boolean inMeleeRange(Entity target) {
        return inMeleeRange(target, 0.0D);
    }

    boolean inMeleeRange(Entity target, double extraPad) {
        if (target == null) {
            return false;
        }
        AABB box = this.getBoundingBox().inflate(MELEE_PAD + extraPad, 0.0D, MELEE_PAD + extraPad);
        return box.intersects(target.getBoundingBox());
    }

    /**
     * 直线推进：不走 NavGraph，直接让 MoveControl 朝目标点走，
     * 撞到东西就跳一下。这样不会出现寻路反复重算导致的左右摇摆。
     */
    static class KingChaseGoal extends Goal {
        private final ZombieKing king;
        private int attackCooldown = 0;

        KingChaseGoal(ZombieKing king) {
            this.king = king;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = this.king.getTarget();
            return t != null && t.isAlive() && !t.isSpectator();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            LivingEntity t = this.king.getTarget();
            if (t == null) {
                return;
            }
            if (this.attackCooldown > 0) {
                this.attackCooldown--;
            }
            this.king.getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (this.king.isCombatLocked()) {
                return;   // 只有跃起下劈的前段锁动作，收剑那截已经可以追打了
            }
            if (!this.king.inMeleeRange(t)) {
                this.king.getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), 1.0D);
                // 卡住了就跳，跳得比普通怪高，能上 2 格
                if (this.king.horizontalCollision && this.king.onGround()) {
                    this.king.setDeltaMovement(this.king.getDeltaMovement().x, 0.62D, this.king.getDeltaMovement().z);
                    this.king.hurtMarked = true;
                }
            } else {
                this.king.getMoveControl().setWantedPosition(this.king.getX(), this.king.getY(), this.king.getZ(), 0.0D);
                if (this.attackCooldown == 0) {
                    this.attackCooldown = 12;
                    this.king.doHurtTarget(t);
                }
            }
        }

        @Override
        public void stop() {
            this.king.getMoveControl().setWantedPosition(this.king.getX(), this.king.getY(), this.king.getZ(), 0.0D);
        }
    }

    // ---------------- 跃起下劈 ----------------

    /** 死亡掉落：染血的下界合金剑（无法破坏 + 无附魔惩罚）与剧情书《未被寄出的信》 */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        ItemStack blade = new ItemStack(com.lanyue.tools.ModItems.BLOODY_NETHERITE_SWORD);
        blade.getOrCreateTag().putBoolean("Unbreakable", true);
        blade.getOrCreateTag().putInt("RepairCost", 0);
        this.spawnAtLocation(blade);
        this.spawnAtLocation(storyLetter());
    }

    private static String pageJson(String text) {
        return net.minecraft.network.chat.Component.Serializer.toJson(
                net.minecraft.network.chat.Component.literal(text));
    }

    /** 剧情道具：四页的《未被寄出的信》 */
    public static ItemStack storyLetter() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "未被寄出的信");
        tag.putString("author", "无名的战友");
        tag.putByte("resolved", (byte) 1);
        net.minecraft.nbt.ListTag pages = new net.minecraft.nbt.ListTag();
        pages.add(net.minecraft.nbt.StringTag.valueOf(pageJson(
                "莱纳，好久不见。还记得当年我们遇到的那群诡异的僵尸吗？其中一个大家伙平地作战厉害得吓人，"
                        + "我们的盔甲和盾牌耐久所剩无几，金苹果、末影珍珠都快用尽了。")));
        pages.add(net.minecraft.nbt.StringTag.valueOf(pageJson(
                "你的剑甚至差点就爆了。还好你小子聪明，给他挖了一个四格高的坑，他才没能继续攻击我们。"
                        + "再后来呢，我又遇到了一个大家伙，然后我搭高了六格，")));
        pages.add(net.minecraft.nbt.StringTag.valueOf(pageJson(
                "他一样打不到我。这方面我还是没输给你，莱纳！当年的我们才二十岁，完全没有想到，"
                        + "这群诡异的僵尸居然会泛滥成灾。听说都往城堡那里去了，那里还安全吗？")));
        pages.add(net.minecraft.nbt.StringTag.valueOf(pageJson(
                "我很想去帮你！Brother，我过不去，我真的过不去。天桥已经被一只冰蓝色的……\n\n（以下内容已被焚烧）")));
        tag.put("pages", pages);
        return book;
    }

    /** 怒吼冲击：以自身为中心 4.5 格内的生物吃一次低伤害并被轻微推开 */
    private void roarShock() {
        AABB box = this.getBoundingBox().inflate(4.5D, 3.0D, 4.5D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || e instanceof ZombieKing) {
                continue;
            }
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            if (!e.hurt(this.damageSources().mobAttack(this), scaled(0.8D))) {
                continue;
            }
            this.noHitTicks = 0;
            Vec3 push = e.position().subtract(this.position());
            if (push.lengthSqr() < 0.01D) {
                push = Vec3.ZERO;
            } else {
                push = push.normalize().scale(0.55D);
            }
            e.push(push.x, 0.25D, push.z);
            e.hurtMarked = true;
        }
        if (this.level() instanceof ServerLevel sl) {
            // 白色冲击环：一圈上浮的白尘，贴合骨白配色，不再用原版蓝绿的音波
            DustParticleOptions white = new DustParticleOptions(
                    new org.joml.Vector3f(1.0F, 1.0F, 1.0F), 1.6F);
            for (int i = 0; i < 44; i++) {
                double a = i * Math.PI * 2.0D / 44.0D;
                double r = 4.2D + (i % 2) * 0.5D;
                sl.sendParticles(white,
                        getX() + Math.cos(a) * r,
                        getY() + 0.35D + (i % 3) * 1.05D,
                        getZ() + Math.sin(a) * r,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            sl.sendParticles(ParticleTypes.CLOUD,
                    getX(), getY() + 2.4D, getZ(), 14, 1.5D, 0.6D, 1.5D, 0.03D);
        }
    }

    /** 落地砸地：周围 3.4 格内的生物一起挨 1.1 倍攻击力，并被向外击飞。 */
    private void slamHit() {
        AABB box = this.getBoundingBox().inflate(3.4D, 2.5D, 3.4D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || e instanceof ZombieKing) {
                continue;
            }
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            if (!e.hurt(this.damageSources().mobAttack(this), scaled(1.1D))) {
                continue;
            }
            this.noHitTicks = 0;
            Vec3 push = e.position().subtract(this.position());
            if (push.lengthSqr() < 0.01D) {
                push = Vec3.ZERO;
            } else {
                push = push.normalize().scale(0.7D);
            }
            e.push(push.x, 0.45D, push.z);
            e.hurtMarked = true;
        }
        if (this.level() instanceof ServerLevel sl) {
            double x = getX();
            double y = getY();
            double z = getZ();
            // 中心大爆炸烟团
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.3D, z, 1, 0, 0, 0, 0);
            // 血雾冲击环：三圈往外扩
            for (int ring = 1; ring <= 3; ring++) {
                double r = ring * 0.85D;
                int n = 16 + ring * 8;
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2.0D * i / n;
                    sl.sendParticles(
                            new DustParticleOptions(new Vector3f(0.55F, 0.03F, 0.06F), 1.4F),
                            x + Math.cos(a) * r, y + 0.15D, z + Math.sin(a) * r,
                            1, 0, 0, 0, 0);
                }
            }
            // 地面被砸起来的方块碎屑
            BlockState ground = level().getBlockState(blockPosition().below());
            if (!ground.isAir()) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        x, y + 0.1D, z, 50, 1.6D, 0.15D, 1.6D, 0.35D);
            }
            sl.sendParticles(ParticleTypes.SMOKE, x, y + 0.2D, z, 30, 1.8D, 0.3D, 1.8D, 0.05D);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.2D, z, 18, 1.4D, 0.2D, 1.4D, 0.03D);
            sl.sendParticles(ParticleTypes.CRIT, x, y + 0.5D, z, 40, 2.0D, 0.4D, 2.0D, 0.3D);
            // 贴地冲击波环
            sl.sendParticles(ModParticles.SHOCKWAVE, x, y + 0.02D, z, 4, 0.08D, 0.0D, 0.08D, 0.0D);
            // 低频闷响 + 金属砸地
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.6F, 0.55F);
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2F, 0.6F);
        }
    }

    /** 大地裂：沿朝向劈一道 20 格长、身宽内的直线伤害，并留下 3 秒的裂缝 */
    private void crackSlam() {
        // 有目标就朝目标劈，别被残留的朝向锁带偏
        Vec3 dir;
        LivingEntity tgt = getTarget();
        if (tgt != null && tgt.isAlive()) {
            Vec3 to = tgt.position().subtract(this.position());
            dir = new Vec3(to.x, 0.0D, to.z);
            if (dir.lengthSqr() < 0.01D) {
                dir = new Vec3(-Mth.sin(getYRot() * Mth.DEG_TO_RAD), 0.0D, Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            } else {
                dir = dir.normalize();
            }
        } else {
            dir = new Vec3(-Mth.sin(getYRot() * Mth.DEG_TO_RAD), 0.0D, Mth.cos(getYRot() * Mth.DEG_TO_RAD));
        }
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 1; i <= 20; i++) {
            Vec3 p = position().add(dir.scale(i));
            AABB box = new AABB(p.x - 0.9D, getY() - 1.5D, p.z - 0.9D,
                    p.x + 0.9D, getY() + 4.0D, p.z + 0.9D);
            for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (e == this || e instanceof ZombieKing || hit.contains(e)) {
                    continue;
                }
                if (e instanceof Player p2 && (p2.isCreative() || p2.isSpectator())) {
                    continue;
                }
                hit.add(e);
                if (!e.hurt(this.damageSources().mobAttack(this), scaled(0.9D))) {
                    continue;
                }
                e.push(dir.x * 0.9D, 0.55D, dir.z * 0.9D);
                e.hurtMarked = true;
            }
        }
        this.crackX = getX();
        this.crackY = getY();
        this.crackZ = getZ();
        this.crackYaw = getYRot();
        splitTerrain(dir);
        this.crackTicks = 6;   // 0.3 秒就落回去，不要长时间悬着
        if (this.level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 0.4F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.1F, 0.6F);
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.6F, 0.5F);
        }
    }

    /**
     * 真把地面撕开：沿线每一格的地表方块整体抬到上面一格，原地留空气 ——
     * 于是地面出现一道 1 格深、20 格长的裂缝，两侧的土层翘起来一格。
     * 抬起是排队的：每 2 tick 往外推一格，形成一道往外跑的波浪，
     * 每块只悬空 0.3 秒就落回，最先弹起的那块回去了，浪还在往前跑。
     */
    private void splitTerrain(Vec3 dir) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        restoreCrack();   // 先还原上一道，免得越挖越深
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        Set<BlockPos> visited = new HashSet<>();
        for (int i = 1; i <= 20; i++) {
            Vec3 p = position().add(dir.scale(i));
            for (int s = -1; s <= 1; s += 2) {
                Vec3 q = p.add(side.scale(s));
                BlockPos ground = findGround(sl, q);
                if (ground == null || !visited.add(ground)) {
                    continue;
                }
                BlockState st = sl.getBlockState(ground);
                if (!canLift(st)) {
                    continue;
                }
                if (!sl.getBlockState(ground.above()).isAir()) {
                    continue;   // 上面有东西就不硬塞
                }
                this.wavePending.add(ground);
            }
        }
        this.waveTimer = 0;
    }

    /** 抬起一格：真方块变空气，拿一个悬浮的落沙实体沿着弧线升上去再落回来 */
    private void liftBlock(ServerLevel sl, BlockPos ground) {
        BlockState st = sl.getBlockState(ground);
        if (!canLift(st)) {
            return;
        }
        BlockPos up = ground.above();
        BlockState above = sl.getBlockState(up);
        if (!above.isAir()) {
            return;
        }
        Display.BlockDisplay disp = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, sl);
        CompoundTag tag = new CompoundTag();
        tag.put(Display.BlockDisplay.TAG_BLOCK_STATE, NbtUtils.writeBlockState(st));
        disp.load(tag);
        disp.setPos(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D);
        sl.addFreshEntity(disp);
        sl.setBlock(ground, Blocks.AIR.defaultBlockState(), 2);
        this.waveAir.add(new Lifted(ground, st, above, disp));
    }

    /** 从脚下一路往下找 6 格内第一个实心方块 */
    private BlockPos findGround(ServerLevel sl, Vec3 p) {
        BlockPos start = BlockPos.containing(p.x, this.getY() + 0.5D, p.z);
        for (int dy = 0; dy >= -6; dy--) {
            BlockPos bp = start.offset(0, dy, 0);
            if (!sl.getBlockState(bp).isAir()) {
                return bp;
            }
        }
        return null;
    }

    /** 能挪的方块：排除空气、流体、带方块实体（箱子/告示牌等）、受重力的、基岩 */
    private boolean canLift(BlockState st) {
        if (st.isAir()) {
            return false;
        }
        if (!st.getFluidState().isEmpty()) {
            return false;
        }
        if (st.hasBlockEntity()) {
            return false;
        }
        if (st.getBlock() instanceof FallingBlock) {
            return false;
        }
        return !st.is(Blocks.BEDROCK);
    }

    /** 把抬起来的方块原样落回，坑也填回去 */
    private void restoreCrack() {
        this.wavePending.clear();
        this.waveTimer = 0;
        if (this.waveAir.isEmpty()) {
            return;
        }
        if (!(this.level() instanceof ServerLevel sl)) {
            this.waveAir.clear();
            return;
        }
        for (Lifted l : this.waveAir) {
            // 站在坑里的人先托上来，别埋住
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(l.pos))) {
                e.teleportTo(e.getX(), l.pos.getY() + 1.05D, e.getZ());
            }
            l.block.discard();
            sl.setBlock(l.pos.above(), l.above, 3);
            sl.setBlock(l.pos, l.state, 3);
        }
        this.waveAir.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            restoreCrack();
        }
        super.remove(reason);
    }

    /** 回旋斩每一下：3.5 格内全体吃半刀伤害并向外推 */
    private void whirlHit() {
        AABB box = this.getBoundingBox().inflate(3.5D, 2.0D, 3.5D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || e instanceof ZombieKing) {
                continue;
            }
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            if (!e.hurt(this.damageSources().mobAttack(this), scaled(0.4D))) {
                continue;
            }
            Vec3 push = e.position().subtract(this.position());
            if (push.lengthSqr() > 0.01D) {
                push = push.normalize().scale(0.35D);
                e.push(push.x, 0.2D, push.z);
                e.hurtMarked = true;
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.1D, getZ(), 2, 1.0D, 0.1D, 1.0D, 0.0D);
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.7F);
        }
    }

    // ---------------- GeckoLib 动画 ----------------
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 3 = 状态切换的过渡帧数
        controllers.add(new AnimationController<>(this, "main", 3, this::animate));
    }

    /** 普攻。 */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!castSkill("attack", target)) {
            // 跳劈起手~定格这段不还手，但收剑那截只剩动画，直接切成普攻
            SkillSpec s = this.pendingSkill;
            int remain = this.entityData.get(SKILL_TICKS);
            if (s != null && "leap_slam".equals(s.anim()) && s.animTicks() - remain >= 27) {
                this.entityData.set(SKILL_TICKS, 0);
                this.pendingSkill = null;
                this.skillCooldown = 0;
                this.yawLocked = false;
                if (!castSkill("attack", target)) {
                    return false;
                }
            } else {
                return false;
            }
        }
        this.swing(InteractionHand.MAIN_HAND, true);
        // 平 A 三下攒满，接回旋斩
        if (++this.attackChain >= 3) {
            this.attackChain = 0;
            this.pendingWhirl = true;
        }
        return true;
    }

    /**
     * 统一施放入口：以后的蓄力、横扫等技能都从这儿进。
     * 会检查冷却、检查是否正在施放，命中则把动画和"待结算的伤害"一起排进队列。
     */
    private boolean castSkill(String anim, Entity target) {
        SkillSpec spec = SKILLS.get(anim);
        if (spec == null) {
            return false;
        }
        // 正在施放技能就不许再出手；三条普攻只受自己的出手间隔管，不吃技能冷却
        if (this.entityData.get(SKILL_TICKS) > 0) {
            return false;
        }
        if (!anim.startsWith("attack") && this.skillCooldown > 0) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        this.skillCooldown = spec.cooldown();
        this.yawLocked = false;   // 换技能时一定要解锁朝向，否则后一个技能会继承上一段的锁
        this.entityData.set(SKILL_ANIM, spec.anim());
        this.entityData.set(SKILL_TICKS, spec.animTicks());
        this.pendingSkill = spec;
        this.pendingTarget = target;
        this.pendingHitTicks = Math.max(1, spec.hitDelay());
        if ("enrage".equals(anim)) {
            // 怒吼起手就来一嗓子，音调压到 0.8 听感更沉
            this.level().playSound(null, getX(), getY(), getZ(),
                    ModSounds.ZOMBIE_KING_ROAR, SoundSource.HOSTILE, 2.6F, 0.85F);
        }
        return true;
    }

    private PlayState animate(AnimationState<ZombieKing> state) {
        // 死了就只播倒下，不再回待机（客户端血量不同步，用 DYING 标记判断）
        if (this.entityData.get(DYING) || this.isDeadOrDying() || this.deathTime > 0) {
            return state.setAndContinue(ANIM_DEATH);
        }
        // 动画完全跟着服务端下发的"技能名 + 剩余 tick"走，=0 立刻回待机/行走
        if (this.entityData.get(SKILL_TICKS) > 0) {
            RawAnimation raw = SKILL_ANIMS.get(this.entityData.get(SKILL_ANIM));
            if (raw != null) {
                return state.setAndContinue(raw);
            }
        }
        if (state.isMoving() || movingGrace > 0) {
            if (!this.entityData.get(CHASING)) {
                return state.setAndContinue(ANIM_WALK);      // 闲逛
            }
            // 4 格内走，4 格外跑
            return state.setAndContinue(this.entityData.get(RUSHING) ? ANIM_RUN : ANIM_WALK);
        }
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }
}






