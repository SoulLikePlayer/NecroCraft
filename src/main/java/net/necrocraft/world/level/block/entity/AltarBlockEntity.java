package net.necrocraft.world.level.block.entity;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.item.crafting.ModRecipes;
import net.necrocraft.world.item.crafting.PedestalRitualRecipe;
import net.necrocraft.world.item.crafting.RitualInput;
import net.necrocraft.world.level.block.ritual.PedestalBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AltarBlockEntity extends ItemHolderBlockEntity {
    public static final int RITUAL_DURATION = 80;
    public static final int RANGE = 4;

    private static final Codec<List<ItemStack>> STACKS_CODEC = ItemStack.OPTIONAL_CODEC.listOf();
    private static final Codec<List<BlockPos>> POSITIONS_CODEC = BlockPos.CODEC.listOf();

    private int ritualTicks = 0;
    private boolean ritualAwakened = false;

    private List<ItemStack> storedOfferings = new ArrayList<>();
    private List<BlockPos> offeringSources = new ArrayList<>();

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
        return new RitualInput(getStack(), offerings, allAwakened(pedestals));
    }

    private Optional<RecipeHolder<PedestalRitualRecipe>> findRecipe(ServerLevel serverLevel, RitualInput input) {
        if (input.center().isEmpty()) return Optional.empty();
        return serverLevel.recipeAccess().getRecipeFor(
                ModRecipes.PEDESTAL_RITUAL_TYPE.get(), input, serverLevel);
    }

    public boolean tryStartRitual(ServerLevel serverLevel) {
        if (isRitualActive()) return false;

        List<PedestalBlockEntity> pedestals = findPedestals();
        if (findRecipe(serverLevel, buildInput(pedestals)).isEmpty()) return false;

        storedOfferings = new ArrayList<>();
        offeringSources = new ArrayList<>();
        ritualAwakened = allAwakened(pedestals);
        for (PedestalBlockEntity p : pedestals) {
            if (p.isEmpty()) continue;
            storedOfferings.add(p.getStack().copy());
            offeringSources.add(p.getBlockPos().immutable());
            p.removeStack();
        }

        ritualTicks = RITUAL_DURATION;
        setChanged();
        sync();
        serverLevel.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        return true;
    }

    public void serverTick(ServerLevel serverLevel) {
        if (ritualTicks <= 0) return;
        ritualTicks--;

        Vec3 center = Vec3.atCenterOf(worldPosition).add(0, 0.7, 0);
        double progress = 1.0D - (double) ritualTicks / RITUAL_DURATION;

        for (BlockPos source : offeringSources) {
            Vec3 from = Vec3.atCenterOf(source).add(0, 0.9, 0);
            Vec3 pos = from.lerp(center, progress);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
        }

        if (ritualTicks % 20 == 0 && ritualTicks > 0) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.5F + (float) progress);
        }

        if (ritualTicks == 0) {
            completeRitual(serverLevel);
        }
    }

    private void completeRitual(ServerLevel serverLevel) {
        RitualInput input = new RitualInput(getStack(), List.copyOf(storedOfferings), ritualAwakened);
        Optional<RecipeHolder<PedestalRitualRecipe>> recipe = findRecipe(serverLevel, input);

        if (recipe.isEmpty()) {
            dropStoredOfferings();
            serverLevel.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            setChanged();
            sync();
            return;
        }

        ItemStack result = recipe.get().value().assemble(input);
        storedOfferings.clear();
        offeringSources.clear();
        setStack(result);

        Vec3 c = Vec3.atCenterOf(worldPosition).add(0, 0.8, 0);
        serverLevel.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 0.3, 0.3, 0.3, 0.05);
        serverLevel.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private void dropStoredOfferings() {
        if (level != null) {
            for (ItemStack s : storedOfferings) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), s);
            }
        }
        storedOfferings.clear();
        offeringSources.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropStoredOfferings();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("RitualTicks", ritualTicks);
        output.store("StoredOfferings", STACKS_CODEC, storedOfferings);
        output.store("OfferingSources", POSITIONS_CODEC, offeringSources);
        output.putBoolean("RitualAwakened", ritualAwakened);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ritualTicks = input.getIntOr("RitualTicks", 0);
        storedOfferings = new ArrayList<>(input.read("StoredOfferings", STACKS_CODEC).orElse(List.of()));
        offeringSources = new ArrayList<>(input.read("OfferingSources", POSITIONS_CODEC).orElse(List.of()));
        ritualAwakened = input.getBooleanOr("RitualAwakened", false);
    }

    private static boolean allAwakened(List<PedestalBlockEntity> pedestals) {
        return pedestals.stream()
                .filter(p -> !p.isEmpty())
                .allMatch(p -> p.getBlockState().getValue(PedestalBlock.AWAKENED));
    }
}