package com.lanyue.tools.mixin;

import com.lanyue.tools.CreeperBlastRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 原版苦力怕（以及所有没自己接管爆炸的苦力怕子类）的爆炸破坏级别按难度走：
 * 简单/普通只用 NONE（不拆方块，伤害照旧），困难保持 MOB（原样炸坑）。
 *
 * <p>原版 {@code Creeper#explodeCreeper()} 里把 MOB 写死了，只能在这里替换。</p>
 */
@Mixin(Creeper.class)
public class CreeperExplosionMixin {

    @Redirect(
            method = "explodeCreeper",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"
            )
    )
    private Explosion betterz1$difficultyExplosion(Level level, Entity source, double x, double y, double z,
                                                   float power, Level.ExplosionInteraction interaction) {
        return level.explode(source, x, y, z, power, CreeperBlastRules.explosionInteraction(level));
    }
}
