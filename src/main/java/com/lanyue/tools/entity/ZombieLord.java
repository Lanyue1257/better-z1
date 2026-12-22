package com.lanyue.tools.entity;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import com.lanyue.tools.DroppedGear;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

/** Zombie Lord: a lord-tier zombie that calls Blood Zombies as it is wounded. */
public class ZombieLord extends Zombie {
    private static final double MAX_HEALTH = 30.0D;
    private static final int SWORD_ENCHANTMENT_LEVEL = 5;
    private static final int ARMOR_PROTECTION_LEVEL = 3;
    private static final int ARMOR_UNBREAKING_LEVEL = 3;
    private static final float DAMAGE_PER_SUMMON = 7.0F;
    private static final int MINIONS_PER_SUMMON = 3;
    /** 一场战斗里最多召唤三次（共 9 只） */
    private static final int MAX_SUMMONS_PER_LIFE = 3;
    /** 自然生成时再额外筛一次，配合权重 1 折算成约 0.1% */
    private static final float NATURAL_SPAWN_CHANCE = 0.5F;
    private static final String DAMAGE_PROGRESS_TAG = "ZombieLordDamageProgress";
    private static final String SUMMON_COUNT_TAG = "ZombieLordSummonCount";

    private float damageSinceLastSummon;
    private int summonCount;

    public ZombieLord(EntityType<? extends Zombie> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 100;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData,
                                        CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        equipGoldenArmor();
        equipGoldenSword();
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setHealth(getMaxHealth());
        return result;
    }

    private void equipGoldenArmor() {
        equipArmorPiece(EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
        equipArmorPiece(EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE);
        equipArmorPiece(EquipmentSlot.LEGS, Items.GOLDEN_LEGGINGS);
        equipArmorPiece(EquipmentSlot.FEET, Items.GOLDEN_BOOTS);
    }

    private void equipArmorPiece(EquipmentSlot slot, net.minecraft.world.item.Item item) {
        ItemStack armor = new ItemStack(item);
        armor.enchant(Enchantments.ALL_DAMAGE_PROTECTION, ARMOR_PROTECTION_LEVEL);
        armor.enchant(Enchantments.UNBREAKING, ARMOR_UNBREAKING_LEVEL);
        setItemSlot(slot, armor);
        setDropChance(slot, 0.0F);
    }

    private void equipGoldenSword() {
        ItemStack sword = new ItemStack(Items.GOLDEN_SWORD);
        sword.enchant(Enchantments.SHARPNESS, SWORD_ENCHANTMENT_LEVEL);
        setItemSlot(EquipmentSlot.MAINHAND, sword);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private void setAttributeBaseValue(Attribute attribute, double value) {
        if (getAttribute(attribute) != null) {
            getAttribute(attribute).setBaseValue(value);
        }
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        // 刷怪蛋和刷怪笼不受影响，只有自然生成才额外掷一次骰子
        if (spawnType == MobSpawnType.NATURAL && getRandom().nextFloat() >= NATURAL_SPAWN_CHANCE) {
            return false;
        }
        return super.checkSpawnRules(level, spawnType);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float healthBeforeHit = getHealth();
        boolean accepted = super.hurt(source, amount);
        // 致命一击不再召唤；每次受击最多召一波；终身最多三波
        if (accepted && !level().isClientSide && isAlive() && summonCount < MAX_SUMMONS_PER_LIFE) {
            float actualHealthLost = Math.max(0.0F, healthBeforeHit - getHealth());
            damageSinceLastSummon += actualHealthLost;
            if (damageSinceLastSummon >= DAMAGE_PER_SUMMON) {
                damageSinceLastSummon -= DAMAGE_PER_SUMMON;
                summonCount++;
                summonBloodZombiesFromGround();
            }
        }
        return accepted;
    }

    private void summonBloodZombiesFromGround() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        serverLevel.playSound(null, blockPosition(), SoundEvents.ZOMBIE_AMBIENT,
                SoundSource.HOSTILE, 1.0F, 0.75F);
        float rotationOffset = getRandom().nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < MINIONS_PER_SUMMON; i++) {
            double angle = rotationOffset + (Math.PI * 2.0D * i / MINIONS_PER_SUMMON);
            double x = getX() + Math.cos(angle) * 2.5D;
            double z = getZ() + Math.sin(angle) * 2.5D;
            int blockX = Mth.floor(x);
            int blockZ = Mth.floor(z);
            int y = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
            BlockPos spawnPos = new BlockPos(blockX, y, blockZ);

            var minion = ModEntities.BLOOD_ZOMBIE.create(serverLevel);
            if (minion == null) {
                continue;
            }
            minion.moveTo(x, y, z, getRandom().nextFloat() * 360.0F, 0.0F);
            minion.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos),
                    MobSpawnType.MOB_SUMMONED, null, null);
            serverLevel.addFreshEntity(minion);

            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, serverLevel.getBlockState(spawnPos.below())),
                    x, y + 0.1D, z, 18, 0.35D, 0.12D, 0.35D, 0.08D
            );
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, lootingLevel, recentlyHit);

        ItemStack wornGoldenSword = new ItemStack(Items.GOLDEN_SWORD);
        wornGoldenSword.enchant(Enchantments.SHARPNESS, SWORD_ENCHANTMENT_LEVEL);
        DroppedGear.spawnWorn(this, wornGoldenSword);
        spawnAtLocation(EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(Enchantments.ALL_DAMAGE_PROTECTION, ARMOR_PROTECTION_LEVEL)));
        spawnAtLocation(EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(Enchantments.UNBREAKING, ARMOR_UNBREAKING_LEVEL)));
        spawnAtLocation(new ItemStack(ModItems.LORD_BLOOD));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat(DAMAGE_PROGRESS_TAG, damageSinceLastSummon);
        tag.putInt(SUMMON_COUNT_TAG, summonCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damageSinceLastSummon = tag.getFloat(DAMAGE_PROGRESS_TAG);
        summonCount = tag.getInt(SUMMON_COUNT_TAG);
        setAttributeBaseValue(Attributes.MAX_HEALTH, MAX_HEALTH);
        setHealth(Math.min(getHealth(), getMaxHealth()));
    }
}


