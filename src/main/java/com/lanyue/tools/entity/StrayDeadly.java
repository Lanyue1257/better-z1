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
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 流浪死士：骷髅死士的流浪者版，数值、装备、掉落完全照抄，
 * 只是换成长弓的寒带亲戚——射出的箭自带原版流浪者的迟缓效果。
 */
public class StrayDeadly extends Stray {
    private static final double MAX_HEALTH = 22.0D;
    private static final double MOVEMENT_SPEED = 0.26D;
    private static final float BOW_DROP_CHANCE = 1.0F / 3.0F;

    public StrayDeadly(EntityType<? extends Stray> entityType, Level level) {
        super(entityType, level);
        this.xpReward *= 5;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        applyEnhancedAttributes();
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.MAINHAND, createPowerBow());
        equipRandomHelmet();
        // 让掉落率只由下方的 1/3 掷骰控制，不叠加骷髅原版装备掉落。
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return result;
    }

    private void applyEnhancedAttributes() {
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setAttributeBaseValue(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED);
    }

    private void setAttributeBaseValue(Attribute attribute, double value) {
        if (getAttribute(attribute) != null) {
            getAttribute(attribute).setBaseValue(value);
        }
    }

    private static ItemStack createPowerBow() {
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchantments.POWER_ARROWS, 1);
        return bow;
    }

    /** 百分百戴头盔：皮革帽 / 金盔 / 铁盔 三种等概率 */
    private void equipRandomHelmet() {
        Item helmet;
        float roll = getRandom().nextFloat();
        if (roll < 1.0F / 3.0F) {
            helmet = Items.LEATHER_HELMET;
        } else if (roll < 2.0F / 3.0F) {
            helmet = Items.GOLDEN_HELMET;
        } else {
            helmet = Items.IRON_HELMET;
        }
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        // 头盔不掉落，战利品只保留骨头、箭和那把 1/3 概率的弓
        setDropChance(EquipmentSlot.HEAD, 0.0F);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);
        // 只有被玩家打死才可能掉弓，烧死、摔死、被别的怪打死都不掉
        if (recentlyHit && getRandom().nextFloat() < BOW_DROP_CHANCE) {
            DroppedGear.spawnWorn(this, createPowerBow());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        applyEnhancedAttributes();
        setHealth(Math.min(getHealth(), getMaxHealth()));
    }
}
