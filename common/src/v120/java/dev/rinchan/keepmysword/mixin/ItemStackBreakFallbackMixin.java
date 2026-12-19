package dev.rinchan.keepmysword.mixin;

import dev.rinchan.keepmysword.state.BrokenState;
import dev.rinchan.keepmysword.state.DurabilityPolicy;
import dev.rinchan.keepmysword.state.HurtBreakContext;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1 Engine Root #1 last-resort destruction safety net.
 * Uses Mixin priority 2000 so default-priority (1000) third-party Mixins and Forge {@code damageItem}
 * implementations always execute first; Keep My Sword only intercepts if the stack is still about to be destroyed.
 */
@Mixin(value = ItemStack.class, priority = 2000)
public abstract class ItemStackBreakFallbackMixin {
    @Inject(
            method = "hurtAndBreak",
            at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"),
            cancellable = true)
    private <T extends LivingEntity> void kms$preventDestruction(
            int amount, T entity, Consumer<T> onBreak, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (!BrokenState.isProtectable(self)) return;

        int maxDamage = self.getMaxDamage();
        int beforeDamage = Math.max(0, self.getDamageValue() - Math.max(0, amount));
        DurabilityPolicy.HurtOutcome outcome =
                DurabilityPolicy.evaluateHurt(beforeDamage, Math.max(0, amount), maxDamage, true);

        self.setDamageValue(outcome.resultingDamage());
        if (outcome.firstBreak()) {
            ServerLevel level = entity != null && entity.level() instanceof ServerLevel sl ? sl : null;
            BrokenState.onFirstBreak(self, level, entity);
        }
        HurtBreakContext.exitHurtAndBreak();
        ci.cancel();
    }

    // Protect direct callers of ItemStack.hurt (e.g., dispensers using shears or flint and steel) from zeroing count.
    @Inject(method = "hurt", at = @At("RETURN"), cancellable = true)
    private void kms$clampDirectHurtDestruction(
            int amount, RandomSource random, ServerPlayer user, CallbackInfoReturnable<Boolean> cir) {
        if (HurtBreakContext.isInHurtAndBreak()) return;
        if (!cir.getReturnValueZ()) return;
        ItemStack self = (ItemStack) (Object) this;
        if (!BrokenState.isProtectable(self)) return;
        self.setDamageValue(self.getMaxDamage());
        cir.setReturnValue(false);
    }
}
