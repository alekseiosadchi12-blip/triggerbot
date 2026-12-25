package ru.example.triggerbot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class TriggerbotClient implements ClientModInitializer {

    private static boolean enabled = false;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register(
            (dispatcher, registryAccess) -> {
                dispatcher.register(
                    literal("triggerbot").executes(context -> {
                        enabled = !enabled;

                        context.getSource().sendFeedback(
                            Text.literal(
                                enabled
                                    ? "Триггербот включён"
                                    : "Триггербот выключен"
                            )
                        );

                        return 1;
                    })
                );
            }
        );

        ClientTickEvents.END_CLIENT_TICK.register(
            TriggerbotClient::onClientTick
        );
    }

    private static void onClientTick(MinecraftClient client) {
        if (!enabled) {
            return;
        }

        if (client.player == null
                || client.world == null
                || client.interactionManager == null) {
            return;
        }

        // Не атакуем при открытом чате, меню или инвентаре.
        if (client.currentScreen != null) {
            return;
        }

        if (!client.player.isAlive()
                || client.player.isSpectator()
                || client.player.isUsingItem()) {
            return;
        }

        // Ждём полного восстановления обычного удара.
        if (client.player.getAttackCooldownProgress(0.0F) < 1.0F) {
            return;
        }

        // Под прицелом должна находиться сущность.
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) {
            return;
        }

        // В этой версии атакуем только живых существ.
        if (!(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }

        if (!target.isAlive() || target == client.player) {
            return;
        }

        // Не увеличиваем стандартную дальность взаимодействия.
        if (!client.player.canInteractWithEntity(target, 0.0)) {
            return;
        }

        client.interactionManager.attackEntity(
            client.player,
            target
        );

        client.player.swingHand(Hand.MAIN_HAND);
    }
}
