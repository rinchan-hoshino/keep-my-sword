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
 * 26.x Engine Root #1 last-resort destruction safety net.
 * Uses Mixin priority 2000 so default-priority (1000) third-party Mixins, NeoForge {@code damageItem},
 * and {@code hurtAndConvertOnBreak} conversions always execute first.
 */
@Mixin(value = ItemStack.class, priority = 2000)
public abstract class ItemStackBreakFallbackMixin {
    @Inject(
            method = {
                "applyDamage(ILnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
                "applyDamage(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
            cancellable = true,
            require = 1)
    private void kms$preventDestruction(
            int newDamage, @Coerce LivingEntity entity, Consumer<Item> onBreak, CallbackInfo ci) {
        if (HurtBreakContext.isInConvertOnBreak()) return;
        ItemStack self = (ItemStack) (Object) this;
        if (!BrokenState.isProtectable(self)) return;

        int maxDamage = self.getMaxDamage();
        Integer captured = HurtBreakContext.getBeforeDamage();
        int beforeDamage = captured != null ? captured : Math.max(0, maxDamage - 1);
        int delta = Math.max(0, newDamage - beforeDamage);
        DurabilityPolicy.HurtOutcome outcome =
                DurabilityPolicy.evaluateHurt(beforeDamage, delta, maxDamage, true);

        self.setDamageValue(outcome.resultingDamage());
        if (outcome.firstBreak()) {
            LivingEntity owner = entity != null ? entity : BrokenState.getHurtOwner();
            ServerLevel level = owner != null && owner.level() instanceof ServerLevel sl ? sl : null;
            BrokenState.onFirstBreak(self, level, owner);
        }
        HurtBreakContext.clearBeforeDamage();
        ci.cancel();
    }
}
