package com.lanyue.tools.entity;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 村庄守卫：村民的守夜人。
 *
 * 骨架是玩家那一套（头 + 帽子 + 身体 + 上臂/前臂 + 大腿/小腿），所以拿剑砍、拉弓射
 * 用的都是原版玩家的手臂动作，不需要另外做动画。
 *
 * 行为：
 * - 只打敌对生物（怪物、史莱姆、幻翼），不打玩家、村民、铁傀儡，也不打同类
 * - 10 格以内会拉开弓，站定拉满 1 秒再射；6 格以内换成铁剑近战砍
 * - 血量 30、伤害 5、护甲 4、移速 0.30，比村民耐揍得多，但打不过领主
 */
public class VillageGuard extends PathfinderMob implements RangedAttackMob {
    /** 生命上限 */
    public static final double MAX_HEALTH = 30.0D;
    /** 近战基础伤害（手上铁剑还会再加 5，锋利 II 再加 1.5，合计约 8.5） */
    public static final double ATTACK_DAMAGE = 2.0D;
    /** 额外护甲（锁链套 3 件 + 这 2 点） */
    public static final double ARMOR = 2.0D;
    /** 移速 */
    public static final double MOVEMENT_SPEED = 0.30D;
    /** 索敌半径（原 32，两倍 64 太多、48 仍会频繁换目标，回到 32） */
    public static final double FOLLOW_RANGE = 32.0D;

    /** 弓的射程（格），超过这个距离不拉弓，先走过去 */
    private static final double BOW_RANGE = 12.0D;

    /** 模拟饱食度上限 */
    private static final int MAX_FOOD = 20;
    /** 一片面包回的血量（2 颗心） */
    private static final float BREAD_HEAL = 4.0F;
    /** 一片面包补的饱食度 */
    private static final int BREAD_FOOD = 6;

    /** 一次劈砍动画持续多少 tick（0.8 秒） */
    public static final int SWING_TICKS = 16;

    /** true = 弓手（一辈子持弓），false = 剑士（一辈子持剑） */
    private boolean archer;
    /** 劈砍动画剩余 tick，同步给客户端渲染用 */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_SWING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(
                    VillageGuard.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    /** 模拟饱食度，0~20 */
    private int foodLevel = MAX_FOOD;    /** 上次受伤的世界时间，用来判断脱战 */
    private long lastHurtTime = -1000L;
    /** 正在吃面包 */
    private boolean eating;

    public VillageGuard(EntityType<? extends VillageGuard> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 20;
        this.setPersistenceRequired();
        // 三重保险：清掉自定义名、关掉可见性、渲染层也不再画标签
        this.setCustomName(null);
        this.setCustomNameVisible(false);
    }

    /** 是不是专职弓手 */
    public boolean isArcher() {
        return this.archer;
    }

    /** 指定角色，出生时调用一次 */
    public void setArcher(boolean archer) {
        this.archer = archer;
    }

    /** 按角色发武器，之后不再切换 */
    public void equipLoadout() {
        if (this.archer) {
            equipBow();
        } else {
            equipSword();
        }
        equipBread();
    }

    // ===== 吃饭 =====

    /** 副手塞一片面包。每次吃完都重新塞满，等于无限面包 */
    public void equipBread() {
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BREAD));
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    /** 饿着或者身上有伤 */
    public boolean isHungryOrHurt() {
        return this.foodLevel <= MAX_FOOD - BREAD_FOOD || this.getHealth() < this.getMaxHealth() * 0.9F;
    }

    /** 距离上次受伤过了多少 tick，用来判断脱战 */
    public long ticksSinceHurt() {
        return this.level().getGameTime() - this.lastHurtTime;
    }

    /** 正在吃 */
    public boolean isEating() {
        return this.eating;
    }

    public void setEating(boolean eating) {
        this.eating = eating;
    }

    /** 吃掉一片面包：回血、补饱食度、出声、掉面包屑 */
    public void eatBread() {
        this.heal(BREAD_HEAL);
        this.foodLevel = Math.min(MAX_FOOD, this.foodLevel + BREAD_FOOD);
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BREAD)),
                    this.getX(), this.getY() + 1.4D, this.getZ(),
                    6, 0.2D, 0.2D, 0.2D, 0.02D);
        }
        // 面包是无限的，吃掉立刻补满
        equipBread();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.ARMOR, ARMOR)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, FOLLOW_RANGE)
                // 攻速 1.0：MeleeAttackGoal 的攻击间隔会按 20/攻速 算，落在 20 tick（1 秒一刀）。
                // 默认 4.0 时 5 tick 一刀连砍，太快了。挥砍动画本身另有 getCurrentSwingDuration 控制。
                .add(Attributes.ATTACK_SPEED, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));

        // 近战：只有剑士用，主动追上去砍（第三个参数 true = 看不见也继续追，别走到半路站住）
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, true) {
            @Override
            public boolean canUse() {
                return !VillageGuard.this.isArcher()
                        && VillageGuard.this.getTarget() != null
                        && super.canUse();
            }

            @Override
            public void start() {
                VillageGuard.this.setAggressive(true);
                super.start();
            }

            @Override
            public void stop() {
                VillageGuard.this.setAggressive(false);
                super.stop();
            }
        });

        // 远程：只有弓手用。近身也照射，绝不换剑
        this.goalSelector.addGoal(3, new GuardBowAttackGoal<VillageGuard>(this, 1.0D, BOW_RANGE, 2.0D) {
            @Override
            public boolean canUse() {
                return VillageGuard.this.isArcher() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return VillageGuard.this.isArcher() && super.canContinueToUse();
            }
        });

        // 脱战后饿了/受伤了，蹲下来吃面包
        this.goalSelector.addGoal(4, new GuardEatGoal(this));

        // 巡逻村庄：以床为锚点在村里来回走，不打架的时候才生效
        this.goalSelector.addGoal(5, new GuardPatrolGoal(this, 0.6D));

        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        // 被谁打了就还手（玩家打它也会还手，这是原版受击规则，属于被打了才反击）
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 主动索敌：只认敌对生物。一旦有活着的目标就锁住，不每 10 tick 重新挑最近的，
        // 否则两只怪距离差不多时会来回改主意，两个攻击 Goal 反复重启，看起来就是原地发呆。
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Mob.class, 10, true, false, VillageGuard::isHostileTarget) {

            @Override
            public boolean canUse() {
                LivingEntity current = VillageGuard.this.getTarget();
                if (current != null && current.isAlive()
                        && VillageGuard.this.distanceToSqr(current) <= FOLLOW_RANGE * FOLLOW_RANGE) {
                    return false; // 手里已经有目标，不重新挑
                }
                return super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                LivingEntity current = VillageGuard.this.getTarget();
                return current != null && current.isAlive()
                        && VillageGuard.this.distanceToSqr(current) <= FOLLOW_RANGE * FOLLOW_RANGE;
            }
        });
    }

    /**
     * 只把这些当敌人。用 Enemy 这个接口而不是 Monster 抽象类，
     * 因为史莱姆、岩浆怪、幻翼这些不一定走 Monster，但它们都实现了 Enemy。
     * 玩家、村民、铁傀儡、守卫自己都不在名单里。
     */
    private static boolean isHostileTarget(@Nullable LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive()) {
            return false;
        }
        return candidate instanceof Enemy;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnData,
                                        @Nullable net.minecraft.nbt.CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        // 角色一半一半，出生定死
        if (spawnData == null) {
            this.setArcher(this.getRandom().nextFloat() < 0.5F);
        }
        equipArmor();
        equipLoadout();
        setHealth(getMaxHealth());
        return result;
    }

    /** 角色要跟着存档走，不然重进世界就变成剑士 */
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IsArcher", this.archer);
        tag.putInt("FoodLevel", this.foodLevel);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.archer = tag.getBoolean("IsArcher");
        this.foodLevel = tag.contains("FoodLevel") ? tag.getInt("FoodLevel") : MAX_FOOD;
        equipArmor();
        equipLoadout();
    }

    // ===== 装备 =====

    /** 锁链甲三件（不戴头盔：头盔用玩家 8×8 的模型套村民 8×10 的头会露额头） */
    public void equipArmor() {
        // 明确清空头盔槽：旧存档里已经戴着锁链头盔的守卫，重新生成时也要摘掉
        this.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        armorSlot(EquipmentSlot.CHEST, Items.CHAINMAIL_CHESTPLATE);
        armorSlot(EquipmentSlot.LEGS, Items.CHAINMAIL_LEGGINGS);
        armorSlot(EquipmentSlot.FEET, Items.CHAINMAIL_BOOTS);
    }

    private void armorSlot(EquipmentSlot slot, net.minecraft.world.item.Item item) {
        if (this.getItemBySlot(slot).is(item)) {
            return;
        }
        this.setItemSlot(slot, new ItemStack(item));
        this.setDropChance(slot, 0.0F);
    }

    /** 换成锋利 II 铁剑（守卫的默认武器） */
    public void equipSword() {
        if (this.getMainHandItem().is(Items.IRON_SWORD)) {
            return;
        }
        stopUsingItem();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 2);
        this.setItemSlot(EquipmentSlot.MAINHAND, sword);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    /** 换成带无限附魔的弓（箭永远射不完） */
    public void equipBow() {
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchantments.INFINITY_ARROWS, 1);
        this.setItemSlot(EquipmentSlot.MAINHAND, bow);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    /** 手上是不是弓 */
    public boolean holdingBow() {
        return this.getMainHandItem().is(Items.BOW);
    }

    // ===== 攻击 =====

    /** 近战砍人时挥手，原版玩家的挥剑动作就靠这个 */
    @Override
    public boolean doHurtTarget(Entity target) {
        this.swing(InteractionHand.MAIN_HAND, true);
        // 自己的劈砍计时器（会同步给客户端），原版那套挥臂只有 6 tick，看不出来
        this.entityData.set(DATA_SWING, SWING_TICKS);
        return super.doHurtTarget(target);
    }

    /** 拉满弓后放箭：箭速 1.6，基础伤害 3（加上箭速本身的伤害大概 5 点） */
    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        GuardArrow arrow = new GuardArrow(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333333333333333D) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        arrow.setPos(this.getX(), this.getEyeY() - 0.1D, this.getZ());
        arrow.shoot(dx, dy + horizontal * 0.2D, dz, 1.6F, 4.0F);
        arrow.setBaseDamage(3.0D);

        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F,
                1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(arrow);
    }

    // ===== 杂项 =====

    /**
     * 每 20 tick 检查一次头部槽位，有东西就丢掉。
     *
     * 光在 equipArmor 里不戴头盔不够：旧存档里的守卫身上已经存了锁链头盔的 NBT，
     * 重新加载世界不会重置装备，所以这里持续把头部槽清空，等于"永远不戴头盔"。
     */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        // 头部槽位永远空着：老存档里的锁链头盔也在这里被摘掉
        if (this.tickCount % 20 == 0) {
            if (!this.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                this.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
        }
        // 饱食度随时间掉，打架时掉得快，所以一脱战就会想找面包吃
        int hungerInterval = this.getTarget() != null ? 120 : 400;
        if (this.tickCount % hungerInterval == 0 && this.foodLevel > 0) {
            --this.foodLevel;
        }
        // 劈砍动画倒计时
        int swingLeft = this.entityData.get(DATA_SWING);
        if (swingLeft > 0) {
            this.entityData.set(DATA_SWING, swingLeft - 1);
        }
    }

    /** 记下挨打的时间，用于脱战判定 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            this.lastHurtTime = this.level().getGameTime();
        }
        return hurt;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SWING, 0);
    }

    /** 还剩多少 tick 的劈砍动画，渲染器读这个 */
    public int swingProgress() {
        return this.entityData.get(DATA_SWING);
    }

    /**
     * 不睡觉。
     *
     * 村民晚上会找床躺下，而这个类是 PathfinderMob、不挂 SleepGoal，所以夜里照常站岗巡逻；
     * 这里再明确挡一下"是否想睡"的判断，避免以后加 Goal 时被误判成可睡状态。
     */
    @Override
    public boolean isSleeping() {
        return false;
    }

    /** 头顶不显示任何名字标签 */
    @Override
    public boolean shouldShowName() {
        return false;
    }

    // ===== 声音：全套用原版村民 =====

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    /** 守卫永远不消失，村子里的常驻 NPC */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /**
     * 村民士兵之间互相同盟。
     *
     * HurtByTargetGoal 判断要不要还手时会先问 isAlliedTo，同盟就直接跳过，
     * 所以哪怕箭或挥砍真打到自己人身上，也不会出现两个守卫互相追着打。
     */
    @Override
    public boolean isAlliedTo(Entity entity) {
        return entity instanceof VillageGuard || super.isAlliedTo(entity);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }
}

