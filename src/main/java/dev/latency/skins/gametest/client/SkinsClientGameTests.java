package dev.latency.skins.gametest.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

public class SkinsClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (Boolean.getBoolean("skins.gametest.auth")) {
            AuthenticatedSkinTests.run(context);
            return;
        }

        InterfaceTests.run(context);
        WorldTests.run(context);
    }
}
