/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package com.helixcraft.autocoordslogger.mixin;

import com.helixcraft.autocoordslogger.CoordsLogger;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={Player.class})
public class MixinPlayerEntity {
    private static Set<Item> RARE_ITEMS = null;

    private static Set<Item> getRareItems() {
        if (RARE_ITEMS == null) {
            RARE_ITEMS = new HashSet<Item>();
            RARE_ITEMS.add(Items.DIAMOND);
            RARE_ITEMS.add(Items.EMERALD);
            RARE_ITEMS.add(Items.NETHERITE_INGOT);
            RARE_ITEMS.add(Items.ANCIENT_DEBRIS);
            RARE_ITEMS.add(Items.TOTEM_OF_UNDYING);
            RARE_ITEMS.add(Items.ELYTRA);
            RARE_ITEMS.add(Items.ENCHANTED_GOLDEN_APPLE);
            RARE_ITEMS.add(Items.NETHER_STAR);
            RARE_ITEMS.add(Items.TRIDENT);
            RARE_ITEMS.add(Items.NETHERITE_SWORD);
            RARE_ITEMS.add(Items.NETHERITE_PICKAXE);
            RARE_ITEMS.add(Items.NETHERITE_AXE);
            RARE_ITEMS.add(Items.NETHERITE_SHOVEL);
            RARE_ITEMS.add(Items.NETHERITE_HOE);
            RARE_ITEMS.add(Items.NETHERITE_HELMET);
            RARE_ITEMS.add(Items.NETHERITE_CHESTPLATE);
            RARE_ITEMS.add(Items.NETHERITE_LEGGINGS);
            RARE_ITEMS.add(Items.NETHERITE_BOOTS);
            RARE_ITEMS.add(Items.BEACON);
            RARE_ITEMS.add(Items.DRAGON_EGG);
            RARE_ITEMS.add(Items.DRAGON_HEAD);
        }
        return RARE_ITEMS;
    }

    @Inject(method={"drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;"}, at={@At(value="HEAD")})
    private void coordlog_onItemDrop(ItemStack stack, boolean dropAll, boolean includeThrowerName, CallbackInfoReturnable<ItemEntity> cir) {
        Minecraft client = Minecraft.getInstance();
        if ((Object)this != client.player) {
            return;
        }
        if (!includeThrowerName) {
            return;
        }
        if (MixinPlayerEntity.getRareItems().contains(stack.getItem())) {
            CoordsLogger.log((LocalPlayer)(Object)this, "ITEM_DROPPED [item: " + stack.getHoverName().getString() + "]");
        }
    }
}
