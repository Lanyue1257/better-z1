package com.lanyue.tools.entity;

import com.lanyue.tools.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 士兵僵尸：血眼僵尸的精英款，独立实体与刷怪蛋。
 * 出现时必定身穿全套 Protection I 铁甲、手持锋利 II 铁剑，生命上限 40。
 * 死亡掉落：低概率掉那把钝了的锋利 II 铁剑（受抢夺影响，铁砧可用铁锭修复）+ 1~5 枚染血铁锭（保底 1，上限 5）。
 */
public class SoldierZombie extends Zombie {
    /** 护甲等级（全套附魔铁甲） */
    private static final int ARMOR_PROTECTION_LEVEL = 1;
    /** 剑的附魔等级（锋利 II 或亡灵杀手 II） */
    private static final int SWORD_ENCHANT_LEVEL = 2;
    /** 生命上限 */
    private static final double MAX_HEALTH = 25.0D;

    /** 铁剑掉落基础概率 */
    private static final float SWORD_DROP_CHANCE = 0.08F;
    /** 每级抢夺增加的概率 */
    private static final float SWORD_DROP_CHANCE_PER_LOOTING = 0.02F;
    /** 掉落时剑只剩多少耐久（铁剑满耐久 250，剩 40 够用一阵，也能铁砧修复） */
    private static final int SWORD_REMAINING_DURABILITY = 40;
    /** 染血铁锭掉落上限（1~3） */
    private static final int MAX_INGOT_DROP = 3;
    /** 是否持有亡灵杀手版铁剑（false 则为锋利版），用于决定掉落物的附魔 */
    private boolean smiteSword;

    public SoldierZombie(EntityType<? extends Zombie> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        // 不管是自然刷、刷怪蛋刷还是刷怪笼刷，只要出现就配齐装备
        equipFullIronArmor();
        // 一半概率拿亡灵杀手 II，一半概率拿锋利 II
        this.smiteSword = getRandom().nextBoolean();
        giveSword();
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setHealth(getMaxHealth());
        return result;
    }

    private void equipFullIronArmor() {
        equipArmorPiece(EquipmentSlot.HEAD, Items.IRON_HELMET);
        equipArmorPiece(EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
        equipArmorPiece(EquipmentSlot.LEGS, Items.IRON_LEGGINGS);
        equipArmorPiece(EquipmentSlot.FEET, Items.IRON_BOOTS);
    }

    private void equipArmorPiece(EquipmentSlot slot, Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(Enchantments.ALL_DAMAGE_PROTECTION, ARMOR_PROTECTION_LEVEL);
        setItemSlot(slot, stack);
        setDropChance(slot, 0.01F);
    }

    private void giveSword() {
        ItemStack sword = createSword(this.smiteSword);
        setItemSlot(EquipmentSlot.MAINHAND, sword);
        // 剑的掉落由 dropCustomDeathLoot 单独控制，避免原版装备掉落再掉一把
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private static ItemStack createSword(boolean smite) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(smite ? Enchantments.SMITE : Enchantments.SHARPNESS, SWORD_ENCHANT_LEVEL);
        return sword;
    }

    private void setAttributeBaseValue(Attribute attribute, double value) {
        if (getAttribute(attribute) != null) {
            getAttribute(attribute).setBaseValue(value);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);

        // 1) 那把被磨钝的铁剑：低概率，受抢夺影响，附魔跟着它手里那把走
        float swordChance = SWORD_DROP_CHANCE + SWORD_DROP_CHANCE_PER_LOOTING * lootingLevel;
        if (getRandom().nextFloat() < swordChance) {
            ItemStack sword = createSword(this.smiteSword);
            int maxDamage = sword.getMaxDamage();
            sword.setDamageValue(Math.max(0, maxDamage - SWORD_REMAINING_DURABILITY));
            spawnAtLocation(sword);
        }

        // 2) 染血铁锭 1~3 枚，保底 1，上限就是 3（抢夺不再叠加数量）
        int count = 1 + getRandom().nextInt(MAX_INGOT_DROP);
        spawnAtLocation(new ItemStack(ModItems.BLOODY_IRON_INGOT, count));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.smiteSword = tag.getBoolean("SmiteSword");
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setHealth(Math.min(getHealth(), getMaxHealth()));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SmiteSword", this.smiteSword);
    }
}
