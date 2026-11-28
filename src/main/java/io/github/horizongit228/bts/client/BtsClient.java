package io.github.horizongit228.bts.client;
import io.github.horizongit228.bts.BeyondTheSignal;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
public final class BtsClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        HandledScreens.register(BeyondTheSignal.RECEIVER_MENU, ReceiverScreen::new);
    }
}
