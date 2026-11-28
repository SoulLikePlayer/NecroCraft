package net.necrocraft.world.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.effect.curse.CurseOfTheDrought;
import net.necrocraft.world.effect.curse.CurseOfTheFrost;
import net.necrocraft.world.effect.curse.CurseOfTheSea;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public class ModMobEffects {
    public static final DeferredRegister<@NotNull MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, NecroCraft.MODID);

    public static final Holder<@NotNull MobEffect> SOUL_OF_UNDEAD = MOB_EFFECTS.register("soul_of_undead", () -> new SoulOfUndead(
            MobEffectCategory.NEUTRAL,
            0xADD8E6
    ));

    public static final Holder<@NotNull MobEffect> POWER_OF_NECROMANCER = MOB_EFFECTS.register("power_of_necromancer", () -> new PowerOfNecromancer(
            MobEffectCategory.BENEFICIAL,
            0x4B0082
    ));

    public static final Holder<@NotNull MobEffect> CURSE_OF_THE_SEA = MOB_EFFECTS.register("curse_of_the_sea", () -> new CurseOfTheSea(
            MobEffectCategory.BENEFICIAL,
            0xADD8E6
    ));

    public static final Holder<@NotNull MobEffect> CURSE_OF_THE_FROST = MOB_EFFECTS.register("curse_of_the_frost", () -> new CurseOfTheFrost(
            MobEffectCategory.HARMFUL,
            0x99E6FF
    ));

    public static final Holder<@NotNull MobEffect> CURSE_OF_THE_DROUGHT = MOB_EFFECTS.register("curse_of_the_drought", () -> new CurseOfTheDrought(
            MobEffectCategory.HARMFUL,
            0x5D5543
    ));

    public static final Holder<@NotNull MobEffect> SHACKLES_SOULS = MOB_EFFECTS.register("shackles_souls", () -> new ShacklesSouls(
            MobEffectCategory.HARMFUL,
            0x52ff11)
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, Identifier.fromNamespaceAndPath(NecroCraft.MODID, "effect.shackles_souls.slowness"), -0.5F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                .addAttributeModifier(Attributes.MAX_HEALTH, Identifier.fromNamespaceAndPath(NecroCraft.MODID, "effect.shackles_souls.health_boost"), -16.0F, AttributeModifier.Operation.ADD_VALUE)
    );

    public static final Holder<@NotNull MobEffect> LIBERATION_SOULLESS = MOB_EFFECTS.register("liberation_soulless", () -> new LiberationSoulless(
            MobEffectCategory.BENEFICIAL,
            0x52ff11)
                .addAttributeModifier(Attributes.ATTACK_DAMAGE, Identifier.fromNamespaceAndPath(NecroCraft.MODID, "effect.liberation_soulless.strength"), 2.0F, AttributeModifier.Operation.ADD_VALUE)
                .addAttributeModifier(Attributes.MOVEMENT_SPEED, Identifier.fromNamespaceAndPath(NecroCraft.MODID, "effect.liberation_soulless.mouvement_speed"), 0.1F, AttributeModifier.Operation.ADD_VALUE)
                .addAttributeModifier(Attributes.ATTACK_SPEED, Identifier.fromNamespaceAndPath(NecroCraft.MODID, "effect.liberation_soulless.attack_speed"), 0.2F, AttributeModifier.Operation.ADD_VALUE)
    );
}