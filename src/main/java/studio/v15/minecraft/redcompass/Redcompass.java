package studio.v15.minecraft.redcompass;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.GlobalPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class Redcompass implements ModInitializer {

    public static final Identifier SYNC_DEATH_POS = Identifier.of("redcompass", "sync_death_pos");

    // Map to track who is tracking whom
    private static final Map<UUID, UUID> trackers = new HashMap<>();
    private static int tickCounter = 0;

    @Override
    public void onInitialize() {
        // Register command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("redcompass")
                        .then(CommandManager.argument("target", EntityArgumentType.player())
                                .executes(context -> {
                                    ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "target");
                                    var unbreaking = player.getRegistryManager().getEntryOrThrow(Enchantments.UNBREAKING);

                                    ItemStack itemStack = Items.RECOVERY_COMPASS.getDefaultStack();
                                    itemStack.addEnchantment(unbreaking, 10);
                                    itemStack.set(DataComponentTypes.CUSTOM_NAME,
                                            Text.literal("Tracking: ")
                                                    .styled(style -> style.withColor(0xFF5555))
                                                    .append(Text.literal(target.getName().getString())
                                                            .styled(style -> style.withColor(0xFFFF55))));
                                    itemStack.setHolder(player);

                                    player.getInventory().forEach(itemStack1 -> {
                                        if (itemStack1.getItem() == Items.RECOVERY_COMPASS && itemStack1.hasGlint()) {
                                            itemStack1.setCount(0);
                                        }
                                    });
                                    player.giveOrDropStack(itemStack);
                                    // Send initial position
                                    trackers.put(player.getUuid(), target.getUuid());
                                    updateTrackerPosition(player, target);
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("stop")
                                .executes(context -> {
                                    ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                    if (trackers.remove(player.getUuid()) != null) {
                                        player.sendMessage(Text.literal("Stopped tracking"), false);
                                        player.getInventory().forEach(itemStack1 -> {
                                            if (itemStack1.getItem() == Items.RECOVERY_COMPASS && itemStack1.hasGlint()) {
                                                itemStack1.setCount(0);
                                            }
                                        });
                                    } else {
                                        player.sendMessage(Text.literal("You weren't tracking anyone"), false);
                                    }

                                    return 1;
                                })
                        )
                ));

        // Register tick event for periodic updates
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
    }

    private void onServerTick(MinecraftServer server) {
        tickCounter++;

        // Every 10 seconds (200 ticks)
        if (tickCounter >= 200) {
            tickCounter = 0;

            // Update all trackers
            trackers.forEach((trackerId, targetId) -> {
                ServerPlayerEntity tracker = server.getPlayerManager().getPlayer(trackerId);
                ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetId);

                if (tracker != null && target != null) {
                    updateTrackerPosition(tracker, target);
                } else if (tracker == null) {
                    // Remove offline trackers
                    trackers.remove(trackerId);
                }
            });
        }
    }

    private void updateTrackerPosition(ServerPlayerEntity tracker, ServerPlayerEntity target) {
        GlobalPos targetPos = GlobalPos.create(
                target.getWorld().getRegistryKey(),
                target.getBlockPos()
        );

        tracker.setLastDeathPos(Optional.of(targetPos));
        ServerPlayNetworking.send(tracker, new SyncDeathPosPayload(targetPos));
    }
}