package com.lanyue.tools.entity;

import com.lanyue.tools.DroppedGear;
import com.lanyue.tools.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.ArrayList;
import java.util.List;

/**
 * 血眼溺尸：血眼僵尸的溺尸版，数值、护甲、召唤规则完全照抄，只是种类换成溺尸。
 * 空手（和血眼僵尸、血眼尸壳一样），只是眼睛血红、能在水里打。
 */
public class BloodDrowned extends Drowned {
    /** 自然生成时穿皮甲/金甲的概率（原版随机护甲照旧保留，这层只提高自选甲的出场率） */
    private static final float EXTRA_ARMOR_CHANCE = 0.3F;
    /** 困难难度下额外带一只同伴的概率 */
    private static final float HARD_MODE_COMPANION_CHANCE = 0.2F;

    /** 防止同伴再生成同伴，避免连锁刷怪 */
    private boolean companionSpawned;

    public BloodDrowned(EntityType<? extends Drowned> entityType, Level level) {
        super(entityType, level);
        this.xpReward *= 5;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        // 原版溺尸会随机发三叉戟，血眼这一档是空手杂兵，清掉保持一致
        // （副手的鹦鹉螺壳、钓鱼竿等原版随机装备保留，那是溺尸的特色）
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.SPAWN_EGG) {
            equipRandomArmor(getRandom());
        }
        // 困难难度：小概率多带一只，形成小队，但不再连锁
        if (spawnType == MobSpawnType.NATURAL && !companionSpawned
                && difficulty.getDifficulty() == Difficulty.HARD
                && getRandom().nextFloat() < HARD_MODE_COMPANION_CHANCE) {
            spawnHardModeCompanion(level, difficulty);
        }
        return result;
    }

    private void spawnHardModeCompanion(ServerLevelAccessor level, DifficultyInstance difficulty) {
        companionSpawned = true;
        BloodDrowned mate = ModEntities.BLOOD_DROWNED.create(level.getLevel());
        if (mate == null) {
            return;
        }
        mate.moveTo(
                getX() + (getRandom().nextDouble() - 0.5D) * 3.0D,
                getY(),
                getZ() + (getRandom().nextDouble() - 0.5D) * 3.0D,
                getYRot(),
                0.0F
        );
        mate.companionSpawned = true;
        mate.finalizeSpawn(level, difficulty, MobSpawnType.NATURAL, null, null);
        level.getLevel().addFreshEntity(mate);
    }

    private void equipRandomArmor(RandomSource random) {
        if (random.nextFloat() >= EXTRA_ARMOR_CHANCE) {
            return;
        }
        List<EquipmentSlot> slots = new ArrayList<>(List.of(
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        ));
        // 1~3 件等概率
        int pieceCount = 1 + random.nextInt(3);
        for (int i = 0; i < pieceCount; i++) {
            EquipmentSlot slot = slots.remove(random.nextInt(slots.size()));
            // 穿上时就带磨损，原版 dropChance 掉出来的不会是满耐久
            setItemSlot(slot, DroppedGear.worn(new ItemStack(random.nextBoolean() ? leatherArmor(slot) : goldenArmor(slot)), random));
            setDropChance(slot, 0.085F);
        }
    }

    private Item leatherArmor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Items.LEATHER_HELMET;
            case CHEST -> Items.LEATHER_CHESTPLATE;
            case LEGS -> Items.LEATHER_LEGGINGS;
            case FEET -> Items.LEATHER_BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }

    private Item goldenArmor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Items.GOLDEN_HELMET;
            case CHEST -> Items.GOLDEN_CHESTPLATE;
            case LEGS -> Items.GOLDEN_LEGGINGS;
            case FEET -> Items.GOLDEN_BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }
}
