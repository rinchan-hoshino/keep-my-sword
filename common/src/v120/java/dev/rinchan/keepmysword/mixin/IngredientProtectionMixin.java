package dev.rinchan.keepmysword.mixin;

import dev.rinchan.keepmysword.state.BrokenState;
import dev.rinchan.keepmysword.state.ReentrancyGuard;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.20.1 engine root #6: reject broken items as ordinary crafting recipe ingredients. */
@Mixin(Ingredient.class)
public abstract class IngredientProtectionMixin {
    @Unique
    private static final ReentrancyGuard KMS_INGREDIENT_GUARD = new ReentrancyGuard();

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void kms$rejectBrokenIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!KMS_INGREDIENT_GUARD.tryEnter()) {
            return;
        }
        try {
            if (BrokenState.isBroken(stack)) {
                cir.setReturnValue(false);
            }
        } finally {
            KMS_INGREDIENT_GUARD.exit();
        }
    }
}
