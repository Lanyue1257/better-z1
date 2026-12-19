package com.lanyue.tools.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.lanyue.tools.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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

/**
 * 僵王：竞技场的主人。
 * 血量 200、攻 12、护甲 10、80% 击退抗性，自带墨绿 Boss 血条。
 * 模型走 GeckoLib（geo/zombie_king.geo.json），三格高，动画由模型文件驱动。
 * 只通过祭坛召唤或指令生成，不会自然刷出。
 */
public class ZombieKing extends Zombie implements GeoEntity {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    /** 临时：移动状态直接播 run，方便在游戏里直接看到跑姿（突进技能做好后改回 walk） */
    private static final RawAnimation ANIM_RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation ANIM_ATTACK = RawAnimation.begin()
            .then("attack", Animation.LoopType.PLAY_ONCE);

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

    private int skillCooldown = 0;
    private SkillSpec pendingSkill = null;
    private Entity pendingTarget = null;
    private int pendingHitTicks = 0;

    public static final double MAX_HEALTH = 200.0D;
    public static final double ATTACK_DAMAGE = 12.0D;
    public static final double ARMOR = 10.0D;
    public static final double KNOCKBACK_RESISTANCE = 0.8D;
    /** 移动速度：普通僵尸 0.23，跑姿要真跑起来，提到 0.33 */
    public static final double MOVEMENT_SPEED = 0.33D;

    /** 玩家离它超过这个距离（格），它就走回祭坛中心 */
    public static final double HOME_RADIUS = 48.0D;

    /** 多久检查一次"玩家还在不在" */
    private static final int HOME_CHECK_INTERVAL = 20;

    /** 它的"家"：祭坛正上方；为 null 时取出生点 */
    private BlockPos home;

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            Component.translatable("entity.better-z1.zombie_king"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.PROGRESS
    ).setDarkenScreen(false).setCreateWorldFog(false);

    public ZombieKing(EntityType<? extends Zombie> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
        setBaby(false);
        this.xpReward = 500;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        setBaby(false);
        equipKingGear();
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
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (skillCooldown > 0) {
            skillCooldown--;
        }
        int left = this.entityData.get(SKILL_TICKS);
        if (left > 0) {
            this.entityData.set(SKILL_TICKS, left - 1);
            if (left - 1 == 0) {
                pendingSkill = null;   // 技能播完，可以接下一个
            }
        }
        if (pendingHitTicks > 0) {
            pendingHitTicks--;
            if (pendingHitTicks == 0) {
                Entity t = pendingTarget;
                pendingTarget = null;
                // 2 tick 内目标可能跑开，超出近战范围就不再结算
                if (t != null && t.isAlive() && !t.isSpectator() && this.distanceToSqr(t) <= 16.0D) {
                    super.doHurtTarget(t);
                }
            }
        }
        bossEvent.setProgress(getHealth() / getMaxHealth());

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

    /** 火焰、岩浆、火焰箭、营火统统免疫 */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || super.isInvulnerableTo(source);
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

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        bossEvent.removeAllPlayers();
    }

    // ---------------- GeckoLib 动画 ----------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 3 = 状态切换的过渡帧数
        controllers.add(new AnimationController<>(this, "main", 3, this::animate));
    }

    /** 普攻走技能表里的 "attack"：冷却没到就拒绝，施放中（任何技能）也拒绝插入。 */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!castSkill("attack", target)) {
            return false;
        }
        this.swing(InteractionHand.MAIN_HAND, true);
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
        // 正在施放任何技能 / 冷却没走完，都不许再出手
        if (this.entityData.get(SKILL_TICKS) > 0 || this.skillCooldown > 0) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        this.skillCooldown = spec.cooldown();
        this.entityData.set(SKILL_ANIM, spec.anim());
        this.entityData.set(SKILL_TICKS, spec.animTicks());
        this.pendingSkill = spec;
        this.pendingTarget = target;
        this.pendingHitTicks = Math.max(1, spec.hitDelay());
        return true;
    }

    private PlayState animate(AnimationState<ZombieKing> state) {
        // 动画完全跟着服务端下发的"技能名 + 剩余 tick"走，=0 立刻回待机/行走
        if (this.entityData.get(SKILL_TICKS) > 0) {
            RawAnimation raw = SKILL_ANIMS.get(this.entityData.get(SKILL_ANIM));
            if (raw != null) {
                return state.setAndContinue(raw);
            }
        }
        if (state.isMoving()) {
            return state.setAndContinue(ANIM_RUN);   // 临时预览用，突进技能完成后改回 ANIM_WALK
        }
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }
}
