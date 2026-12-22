package com.lanyue.tools.entity;

import com.lanyue.tools.DroppedGear;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.LevelAccessor;

/**
 * 王牌狙击手：永久加速 I、缓慢之箭、必带弹射物保护 IV 的钻石头盔。
 *
 * <p>装备设定（和僵尸领主同档的稀有度）：头盔固定钻石头盔 + 弹射物保护 IV；
 * 衣服、裤子、鞋子固定一套保护 III 的铁甲，不刷随机钻石甲。
 * 只有被玩家打死才掉装备，权重 1 再叠 50% 的自然生成筛选，折算约 0.1%。</p>
 */
public class AceSniperSkeleton extends Skeleton {
    private static final double MAX_HEALTH = 25.0D;
    private static final int IRON_PROTECTION_LEVEL = 3;
    /** 狙击手要能在远处开火，跟随范围拉到 24 格 */
    private static final double FOLLOW_RANGE = 24.0D;
    /** 缓慢效果持续 10 秒 */
    private static final int SLOWNESS_ARROW_DURATION = 200;
    /** 自然生成时再额外筛一次，配合权重 1 折算成约 0.1% */
    private static final float NATURAL_SPAWN_CHANCE = 0.5F;
    /** 玩家击杀时每件装备的掉落概率，和原版装备槽默认值一致 */
    private static final float EQUIPMENT_DROP_CHANCE = 0.085F;

    public AceSniperSkeleton(EntityType<? extends Skeleton> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 100;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        applyEnhancedAttributes();
        setHealth(getMaxHealth());
        addPermanentSpeedEffect();
        equipArmor();
        equipSniperBow();
        suppressDefaultEquipmentDrops();
        return result;
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        // 刷怪蛋、刷怪笼不受影响，只有自然生成才额外掷一次骰子
        if (spawnType == MobSpawnType.NATURAL && getRandom().nextFloat() >= NATURAL_SPAWN_CHANCE) {
            return false;
        }
        return super.checkSpawnRules(level, spawnType);
    }

    private void applyEnhancedAttributes() {
        if (getAttribute(Attributes.MAX_HEALTH) != null) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HEALTH);
        }
        if (getAttribute(Attributes.FOLLOW_RANGE) != null) {
            getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(FOLLOW_RANGE);
        }
    }

    private void addPermanentSpeedEffect() {
        MobEffectInstance current = getEffect(MobEffects.MOVEMENT_SPEED);
        if (current == null || !current.isInfiniteDuration() || current.getAmplifier() != 0) {
            addEffect(new MobEffectInstance(
                    MobEffects.MOVEMENT_SPEED,
                    MobEffectInstance.INFINITE_DURATION,
                    0,
                    false,
                    true,
                    true
            ));
        }
    }

    private void equipArmor() {
        // 铁甲固定覆盖衣服、裤子、鞋子（全套保护 III）；头盔永远是弹射物保护 IV 的钻石头盔
        equipPiece(EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, IRON_PROTECTION_LEVEL);
        equipPiece(EquipmentSlot.LEGS, Items.IRON_LEGGINGS, IRON_PROTECTION_LEVEL);
        equipPiece(EquipmentSlot.FEET, Items.IRON_BOOTS, IRON_PROTECTION_LEVEL);
        equipPiece(EquipmentSlot.HEAD, Items.DIAMOND_HELMET, 0);
    }

    /**
     * 给某个槽位穿装备。
     *
     * @param protectionLevel 0 表示这件不附保护（钻石头盔单独附弹射物保护 IV）
     */
    private void equipPiece(EquipmentSlot slot, Item item, int protectionLevel) {
        ItemStack armor = new ItemStack(item);
        if (protectionLevel > 0) {
            armor.enchant(Enchantments.ALL_DAMAGE_PROTECTION, protectionLevel);
        }
        if (slot == EquipmentSlot.HEAD) {
            armor.enchant(Enchantments.PROJECTILE_PROTECTION, 4);
        }
        setItemSlot(slot, armor);
    }

    private void equipSniperBow() {
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchantments.POWER_ARROWS, 3);
        bow.enchant(Enchantments.PUNCH_ARROWS, 2);
        bow.enchant(Enchantments.FLAMING_ARROWS, 1);
        setItemSlot(EquipmentSlot.MAINHAND, bow);
    }

    /** 关掉原版的自动掉落，改由 dropCustomDeathLoot 自己按"玩家击杀"发装备 */
    private void suppressDefaultEquipmentDrops() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    @Override
    protected AbstractArrow getArrow(ItemStack bow, float velocity) {
        AbstractArrow arrow = super.getArrow(bow, velocity);
        if (arrow instanceof Arrow normalArrow) {
            normalArrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_ARROW_DURATION, 0));
        }
        return arrow;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);
        // 只有被玩家打死才掉装备，烧死、摔死、被别的怪打死都不掉
        if (!recentlyHit) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack equipped = getItemBySlot(slot);
            if (!equipped.isEmpty() && getRandom().nextFloat() < EQUIPMENT_DROP_CHANCE) {
                DroppedGear.spawnWorn(this, equipped.copy());
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        applyEnhancedAttributes();
        setHealth(Math.min(getHealth(), getMaxHealth()));
        addPermanentSpeedEffect();
        suppressDefaultEquipmentDrops();
    }
}

