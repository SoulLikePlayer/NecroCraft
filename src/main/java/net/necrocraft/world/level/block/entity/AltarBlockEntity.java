package net.necrocraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.item.crafting.ModRecipes;
import net.necrocraft.world.item.crafting.PedestalRitualRecipe;
import net.necrocraft.world.item.crafting.RitualInput;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AltarBlockEntity extends ItemHolderBlockEntity {
    public static final int RITUAL_DURATION = 80;

    private int ritualTicks = 0;

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALTAR.get(), pos, state);
    }

    @Override
    public double getDisplayHeight() {
        return 1.1D;
    }

    public boolean isRitualActive() {
        return ritualTicks > 0;
    }

    public static final int RANGE = 4;

    public List<PedestalBlockEntity> findPedestals() {
        List<PedestalBlockEntity> list = new ArrayList<>();
        if (level == null) return list;
        for (BlockPos p : BlockPos.betweenClosed(
                worldPosition.offset(-RANGE, -RANGE, -RANGE),
                worldPosition.offset(RANGE, RANGE, RANGE))) {
            if (p.equals(worldPosition)) continue;
            if (level.getBlockEntity(p) instanceof PedestalBlockEntity pedestal) {
                list.add(pedestal);
            }
        }
        return list;
    }

    private RitualInput buildInput(List<PedestalBlockEntity> pedestals) {
        List<ItemStack> offerings = pedestals.stream()
                .map(PedestalBlockEntity::getStack)
                .filter(s -> !s.isEmpty())
                .toList();
        return new RitualInput(getStack(), offerings);
    }

    private Optional<RecipeHolder<PedestalRitualRecipe>> findRecipe(ServerLevel serverLevel, List<PedestalBlockEntity> pedestals) {
        if (getStack().isEmpty()) return Optional.empty();
        return serverLevel.recipeAccess().getRecipeFor(
                ModRecipes.PEDESTAL_RITUAL_TYPE.get(), buildInput(pedestals), serverLevel);
    }

    public boolean tryStartRitual(ServerLevel serverLevel) {
        if (isRitualActive()) return false;
        if (findRecipe(serverLevel, findPedestals()).isEmpty()) return false;

        ritualTicks = RITUAL_DURATION;
        setChanged();
        sync();
        serverLevel.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        return true;
    }

    public void serverTick(ServerLevel serverLevel) {
        if (ritualTicks <= 0) return;
        ritualTicks--;

        List<PedestalBlockEntity> pedestals = findPedestals();
        Vec3 center = Vec3.atCenterOf(worldPosition).add(0, 0.7, 0);
        double progress = 1.0D - (double) ritualTicks / RITUAL_DURATION;

        for (PedestalBlockEntity p : pedestals) {
            if (p.isEmpty()) continue;
            Vec3 from = Vec3.atCenterOf(p.getBlockPos()).add(0, 0.9, 0);
            Vec3 pos = from.lerp(center, progress);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
        }

        if (ritualTicks % 20 == 0 && ritualTicks > 0) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.5F + (float) progress);
        }

        if (ritualTicks == 0) {
            completeRitual(serverLevel, pedestals);
        }
    }

    private void completeRitual(ServerLevel serverLevel, List<PedestalBlockEntity> pedestals) {
        Optional<RecipeHolder<PedestalRitualRecipe>> recipe = findRecipe(serverLevel, pedestals);
        if (recipe.isEmpty()) {
            serverLevel.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            sync();
            return;
        }

        ItemStack result = recipe.get().value().assemble(buildInput(pedestals));
        for (PedestalBlockEntity p : pedestals) {
            if (!p.isEmpty()) p.removeStack();
        }
        setStack(result);

        Vec3 c = Vec3.atCenterOf(worldPosition).add(0, 0.8, 0);
        serverLevel.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 0.3, 0.3, 0.3, 0.05);
        serverLevel.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("RitualTicks", ritualTicks);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ritualTicks = input.getIntOr("RitualTicks", 0);
    }
}