package net.necrocraft.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.monster.skeleton.Parched;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.item.ModItems;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class MobEquipementEvent {

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event){
        if(event.getLevel().isClientSide() || event.loadedFromDisk()){
            return;
        }

        ItemStack held;

        switch (event.getEntity()){
            case Parched parched -> {
                held = parched.getItemBySlot(EquipmentSlot.MAINHAND);
                if (held.is(Items.BOW)) {
                    parched.setItemSlot(EquipmentSlot.MAINHAND,
                            held.transmuteCopy(ModItems.SAND_BOW_ITEM.get()));
                }
            }
            case Stray stray -> {
                held = stray.getItemBySlot(EquipmentSlot.MAINHAND);
                if (held.is(Items.BOW)) {
                    stray.setItemSlot(EquipmentSlot.MAINHAND,
                            held.transmuteCopy(ModItems.ICE_BOW_ITEM.get()));
                }
            }
            case Bogged bogged -> {
                held = bogged.getItemBySlot(EquipmentSlot.MAINHAND);
                if (held.is(Items.BOW)) {
                    bogged.setItemSlot(EquipmentSlot.MAINHAND,
                            held.transmuteCopy(ModItems.POISONNED_BOW_ITEM.get()));
                }
            }
            default -> {
                return;
            }
        }
    }
}
