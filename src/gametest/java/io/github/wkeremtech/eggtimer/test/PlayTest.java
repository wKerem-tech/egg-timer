package io.github.wkeremtech.eggtimer.test;

import io.github.wkeremtech.eggtimer.EggTimer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.ChatScreen;

public final class PlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The test machine has no graphics card: draw little until the world is there, or nothing is left to make it.
        context.runOnClient(mc -> {
            mc.options.menuBackgroundBlurriness().set(0);
            mc.options.framerateLimit().set(10);
            mc.options.renderDistance().set(5);
            mc.options.simulationDistance().set(5);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(mc -> {
                mc.options.menuBackgroundBlurriness().set(5);
                mc.options.framerateLimit().set(60);
            });
            world.getClientWorld().waitForChunksRender();
            var server = world.getServer();
            type(context, "/timer 10m furnace");
            type(context, "/timer 1h30m wheat field");
            type(context, "/timer 3s tea");
            check(timers(context) == 3, "three timers run");
            check(context.computeOnClient(mc -> EggTimer.timers().getFirst().name).equals("tea"), "the next one is first");
            context.takeScreenshot("running");
            context.waitFor(mc -> EggTimer.timers().size() == 2, 400);
            context.waitTicks(3);
            context.takeScreenshot("ready");
            check(timers(context) == 2, "the short one rings and is gone");
            type(context, "/timer nonsense");
            check(timers(context) == 2, "nonsense starts nothing");
            type(context, "/timer stop Furnace");
            check(timers(context) == 1, "one can be stopped by name");
            type(context, "/timer stop all");
            check(timers(context) == 0, "and all at once");
        }
    }

    private static int timers(ClientGameTestContext context) {
        return context.computeOnClient(mc -> EggTimer.timers().size());
    }

    private static void type(ClientGameTestContext context, String text) {
        context.setScreen(() -> new ChatScreen("", false));
        context.waitTicks(2);
        context.getInput().typeChars(text);
        context.waitTicks(2);
        context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER);
        context.waitTicks(4);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("Failed: " + what);
        System.out.println("PLAYTEST ok: " + what);
    }
}
