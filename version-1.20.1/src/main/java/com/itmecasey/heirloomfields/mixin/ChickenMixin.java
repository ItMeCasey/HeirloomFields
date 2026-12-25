package com.itmecasey.heirloomfields.mixin;

import com.itmecasey.heirloomfields.version.Game;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.20.1 chickens have their food written into them, so the seeds of the tag later versions read are added here. */
@Mixin(Chicken.class)
public abstract class ChickenMixin extends Animal {
    private ChickenMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    private static TagKey<Item> heirloomfields$food() {
        return TagKey.create(Registries.ITEM, com.itmecasey.heirloomfields.version.Ids.of("minecraft:chicken_food"));
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void heirloomfields$tempt(CallbackInfo callback) {
        if (Game.CHICKENS_NEED_SEEDS) {
            goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(heirloomfields$food()), false));
        }
    }

    @Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
    private void heirloomfields$seeds(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (stack.is(heirloomfields$food())) {
            callback.setReturnValue(true);
        }
    }
}
