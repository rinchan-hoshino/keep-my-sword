package dev.rinchan.keepmysword.mixin;

import dev.rinchan.keepmysword.state.BrokenState;
import dev.rinchan.keepmysword.state.DurabilityPolicy;
import dev.rinchan.keepmysword.state.HurtBreakContext;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 Engine Root #1 last-resort destruction safety net.
 * Uses Mixin priority 2000 so default-priority (1000) third-party Mixins, NeoForge {@code damageItem},
 * and {@code hurtAndConvertOnBreak} conversions always execute first.
 */
@Mixin(value = ItemStack.class, priority = 2000)
public abstract class ItemStackBreakFallbackMixin {
    @Inject(
            method = {
                "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
                "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
            cancellable = true,
            require = 1)
    private void kms$preventDestruction(
            int amount, ServerLevel level, @Coerce LivingEntity entity, Consumer<Item> onBreak, CallbackInfo ci) {
        if (HurtBreakContext.isInConvertOnBreak()) return;
        ItemStack self = (ItemStack) (Object) this;
        if (!BrokenState.isProtectable(self)) return;

        int maxDamage = self.getMaxDamage();
        int beforeDamage = Math.max(0, self.getDamageValue() - Math.max(0, amount));
        DurabilityPolicy.HurtOutcome outcome =
                DurabilityPolicy.evaluateHurt(beforeDamage, Math.max(0, amount), maxDamage, true);

        self.setDamageValue(outcome.resultingDamage());
        if (outcome.firstBreak()) {
            LivingEntity owner = entity != null ? entity : BrokenState.getHurtOwner();
            BrokenState.onFirstBreak(self, level, owner);
        }
        ci.cancel();
    }
}
