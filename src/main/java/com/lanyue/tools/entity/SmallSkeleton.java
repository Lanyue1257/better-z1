package com.lanyue.tools.entity;

import com.lanyue.tools.DroppedGear;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Small skeleton variant with baby-zombie scale and speed. */
public class SmallSkeleton extends Skeleton {
    private static final double MAX_HEALTH = 15.0D;
    // Vanilla baby zombie speed: 0.23 base × (1 + 0.5 modifier) = 0.345.
    private static final double BABY_ZOMBIE_MOVEMENT_SPEED = 0.345D;
    private static final float CHESTPLATE_EQUIP_CHANCE = 1.0F / 3.0F;
    private static final float HELMET_DROP_CHANCE = 0.085F;
    private static final float CHESTPLATE_DROP_CHANCE = 0.1F;
    private static final float BOW_DROP_CHANCE = 0.1F;

    public SmallSkeleton(EntityType<? extends Skeleton> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 50;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        applyEnhancedAttributes();
        setHealth(getMaxHealth());
        equipHelmet();
        equipChestplateIfLucky();
        equipEnchantedBow();
        // Guaranteed/low-chance drops are handled below, not by vanilla equipment-drop rolls.
        setDropChance(EquipmentSlot.HEAD, 0.0F);
        setDropChance(EquipmentSlot.CHEST, 0.0F);
        setDropChance(EquipmentSlot.LEGS, 0.0F);
        setDropChance(EquipmentSlot.FEET, 0.0F);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return result;
    }

    private void applyEnhancedAttributes() {
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setAttributeBaseValue(Attributes.MOVEMENT_SPEED, BABY_ZOMBIE_MOVEMENT_SPEED);
    }

    private void setAttributeBaseValue(Attribute attribute, double value) {
        if (getAttribute(attribute) != null) {
            getAttribute(attribute).setBaseValue(value);
        }
    }

    private void equipHelmet() {
        Item helmet = switch (getRandom().nextInt(3)) {
            case 0 -> Items.IRON_HELMET;
            case 1 -> Items.GOLDEN_HELMET;
            default -> Items.LEATHER_HELMET;
        };
        ItemStack stack = new ItemStack(helmet);
        stack.enchant(Enchantments.PROJECTILE_PROTECTION, 4);
        setItemSlot(EquipmentSlot.HEAD, stack);
    }

    private void equipChestplateIfLucky() {
        if (getRandom().nextFloat() >= CHESTPLATE_EQUIP_CHANCE) {
            setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            return;
        }
        Item chestplate = switch (getRandom().nextInt(3)) {
            case 0 -> Items.IRON_CHESTPLATE;
            case 1 -> Items.GOLDEN_CHESTPLATE;
            default -> Items.LEATHER_CHESTPLATE;
        };
        ItemStack stack = new ItemStack(chestplate);
        stack.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 2);
        setItemSlot(EquipmentSlot.CHEST, stack);
    }

    private void equipEnchantedBow() {
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchantments.POWER_ARROWS, 2);
        bow.enchant(Enchantments.PUNCH_ARROWS, 1);
        bow.enchant(Enchantments.FLAMING_ARROWS, 1);
        setItemSlot(EquipmentSlot.MAINHAND, bow);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);
        // 只有被玩家打死才可能掉装备，烧死、摔死、掉岩浆都不掉
        if (!recentlyHit) {
            return;
        }

        ItemStack helmet = getItemBySlot(EquipmentSlot.HEAD);
        if (!helmet.isEmpty() && getRandom().nextFloat() < HELMET_DROP_CHANCE) {
            DroppedGear.spawnWorn(this, helmet.copy());
        }

        ItemStack chestplate = getItemBySlot(EquipmentSlot.CHEST);
        if (!chestplate.isEmpty() && getRandom().nextFloat() < CHESTPLATE_DROP_CHANCE) {
            DroppedGear.spawnWorn(this, chestplate.copy());
        }

        ItemStack bow = getItemBySlot(EquipmentSlot.MAINHAND);
        if (!bow.isEmpty() && getRandom().nextFloat() < BOW_DROP_CHANCE) {
            DroppedGear.spawnWorn(this, bow.copy());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        applyEnhancedAttributes();
        setHealth(Math.min(getHealth(), getMaxHealth()));
    }
}

