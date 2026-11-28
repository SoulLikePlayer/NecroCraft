package net.necrocraft.world.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.necrocraft.world.effect.ModMobEffects;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class LichCrystal extends Entity {
    private static final double EFFECT_RADIUS = 32.0D;

    private static final int EFFECT_INTERVAL = 20;

    private static final int EFFECT_DURATION = EFFECT_INTERVAL * 3;
    private static final int EFFECT_AMPLIFIER = 0;

    private static final EntityDataAccessor<@NotNull Boolean> DATA_SHOW_BOTTOM;
    public int time;

    public LichCrystal(EntityType<? extends @NotNull LichCrystal> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.time = this.random.nextInt(100000);
    }

    public LichCrystal(Level level, double x, double y, double z) {
        this(ModEntity.LICH_CRYSTAL.get(), level);
        this.setPos(x, y, z);
    }

    protected @NotNull MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(DATA_SHOW_BOTTOM, true);
    }

    public void tick() {
        ++this.time;
        this.applyEffectsFromBlocks();
        this.handlePortal();
        if (this.level() instanceof ServerLevel) {
            BlockPos pos = this.blockPosition();
            if (((ServerLevel)this.level()).getDragonFight() != null && this.level().getBlockState(pos).isAir()) {
                this.level().setBlockAndUpdate(pos, BaseFireBlock.getState(this.level(), pos));
            }

            if (this.time % EFFECT_INTERVAL == 0) {
                List<LivingEntity> livingEntity = this.level().getEntitiesOfClass(
                        LivingEntity.class,
                        this.getBoundingBox().inflate(EFFECT_RADIUS)
                );

                for (LivingEntity entity : livingEntity) {
                    if (!entity.is(EntityTypeTags.UNDEAD) && !entity.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)) {
                        entity.addEffect(new MobEffectInstance(ModMobEffects.SHACKLES_SOULS, EFFECT_DURATION, EFFECT_AMPLIFIER));
                        if (entity.hasEffect(ModMobEffects.LIBERATION_SOULLESS)){
                            entity.removeEffect(ModMobEffects.LIBERATION_SOULLESS);
                        }
                    } else {
                        entity.addEffect(new MobEffectInstance(ModMobEffects.LIBERATION_SOULLESS, EFFECT_DURATION, EFFECT_AMPLIFIER));
                        if (entity.hasEffect(ModMobEffects.SHACKLES_SOULS)){
                            entity.removeEffect(ModMobEffects.SHACKLES_SOULS);
                        }
                    }
                }
            }
        }
    }

    protected void addAdditionalSaveData(ValueOutput output) {
        output.putBoolean("ShowBottom", this.showsBottom());
    }

    protected void readAdditionalSaveData(ValueInput input) {
        this.setShowBottom(input.getBooleanOr("ShowBottom", true));
    }

    public boolean isPickable() {
        return true;
    }

    public final boolean hurtClient(@NotNull DamageSource source) {
        return !this.isInvulnerableToBase(source) && !(source.getEntity() instanceof EnderDragon);
    }

    public final boolean hurtServer(@NotNull ServerLevel level,
                                    @NotNull DamageSource source,
                                    float damage) {
        if (this.isInvulnerableToBase(source)) {
            return false;
        } else if (source.getEntity() instanceof EnderDragon) {
            return false;
        } else {
            if (!this.isRemoved()) {
                this.remove(RemovalReason.KILLED);
            }
            return true;
        }
    }

    public void setShowBottom(boolean showBottom) {
        this.getEntityData().set(DATA_SHOW_BOTTOM, showBottom);
    }

    public boolean showsBottom() {
        return this.getEntityData().get(DATA_SHOW_BOTTOM);
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return super.shouldRenderAtSqrDistance(distance);
    }

    public ItemStack getPickResult() {
        return new ItemStack(Items.END_CRYSTAL);
    }

    static {
        DATA_SHOW_BOTTOM = SynchedEntityData.defineId(LichCrystal.class, EntityDataSerializers.BOOLEAN);
    }
}