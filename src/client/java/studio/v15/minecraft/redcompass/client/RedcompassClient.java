package studio.v15.minecraft.redcompass.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import studio.v15.minecraft.redcompass.SyncDeathPosPayload;

import java.util.Optional;

public class RedcompassClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        PayloadTypeRegistry.playS2C().register(
                SyncDeathPosPayload.PAYLOAD_ID,
                SyncDeathPosPayload.CODEC
        );

        ClientPlayNetworking.registerGlobalReceiver(
                SyncDeathPosPayload.PAYLOAD_ID,
                (payload, context) -> {
                    context.client().execute(() -> {
                        if (context.player() != null) {
                            context.player().setLastDeathPos(Optional.of(payload.deathPos()));
                        }
                    });
                }
        );
    }
}
