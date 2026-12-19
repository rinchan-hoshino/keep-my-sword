package dev.rinchan.keepmysword.e2e;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(KeepMySwordE2EMod.MOD_ID)
public final class KeepMySwordE2EMod {
    public static final String MOD_ID = "keep_my_sword_e2e";

    public static final AtomicInteger SELF_CLAMPING_DAMAGE_CALLS = new AtomicInteger();
    public static final AtomicInteger SELF_CLAMPING_BREAK_CALLBACKS = new AtomicInteger();
    public static final AtomicInteger DEFAULT_PRIORITY_MIXIN_INTERCEPTS = new AtomicInteger();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    /**
     * Simulates third-party mods with native durability-zero broken states (Silent Gear, SlashBlade, Tetra, Tinkers):
     * overrides {@code damageItem} to clamp durability at {@code maxDamage - 1} and return 0.
     */
    public static final DeferredItem<Item> SELF_CLAMPING_TOOL = ITEMS.register(
            "self_clamping_tool",
            () -> new Item(new Item.Properties().durability(10)) {
                @Override
                public <T extends LivingEntity> int damageItem(
                        ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
                    SELF_CLAMPING_DAMAGE_CALLS.incrementAndGet();
                    int max = stack.getMaxDamage();
                    if (stack.getDamageValue() + amount >= max) {
                        stack.setDamageValue(max - 1);
                        onBroken.accept(this);
                        SELF_CLAMPING_BREAK_CALLBACKS.incrementAndGet();
                        return 0;
                    }
                    return amount;
                }

                @Override
                public float getDestroySpeed(ItemStack stack, BlockState state) {
                    return 6.0F;
                }
            });

    /**
     * Plain damageable item intercepted by {@code TestDefaultPriorityBreakMixin} (default priority 1000)
     * at {@code INVOKE ItemStack.shrink(I)V} to verify Keep My Sword's priority-2000 fallback yields.
     */
    public static final DeferredItem<Item> MIXIN_HANDLED_TOOL = ITEMS.register(
            "mixin_handled_tool",
            () -> new Item(new Item.Properties().durability(10)) {
                @Override
                public float getDestroySpeed(ItemStack stack, BlockState state) {
                    return 5.0F;
                }
            });

    public KeepMySwordE2EMod(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
