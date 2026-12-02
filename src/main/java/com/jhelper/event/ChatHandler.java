package com.jhelper.event;

import com.jhelper.JHelperMod;
import com.jhelper.entity.JEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ловит сообщения игрока в чате и передаёт их J, который рядом. */
@Mod.EventBusSubscriber(modid = JHelperMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ChatHandler {

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String text = event.getRawText();
        player.getServer().execute(() -> {
            List<JEntity> list = player.level().getEntitiesOfClass(JEntity.class,
                    player.getBoundingBox().inflate(48.0));
            for (JEntity j : list) {
                j.hear(player, text);
            }
        });
    }
}
