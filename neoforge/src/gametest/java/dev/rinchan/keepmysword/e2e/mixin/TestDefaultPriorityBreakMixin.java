package dev.rinchan.keepmysword.e2e.mixin;

import dev.rinchan.keepmysword.e2e.KeepMySwordE2EMod;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Test-only default-priority (1000) Mixin simulating a third-party mod that intercepts {@code ItemStack.shrink(1)}
 * to implement its own custom break handler. Must run BEFORE Keep My Sword's priority-2000 fallback.
 */
@Mixin(ItemStack.class)
public abstract class TestDefaultPriorityBreakMixin {
    @Inject(
            method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
            cancellable = true)
    private void e2e$interceptMixinHandledTool(
            int amount, ServerLevel level, LivingEntity entity, Consumer<Item> onBreak, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.is(KeepMySwordE2EMod.MIXIN_HANDLED_TOOL.get())) {
            KeepMySwordE2EMod.DEFAULT_PRIORITY_MIXIN_INTERCEPTS.incrementAndGet();
            self.setDamageValue(self.getMaxDamage() - 1);
            ci.cancel();
        }
    }
}
