package io.github.wkeremtech.eggtimer;

import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public final class EggTimer implements ClientModInitializer {
    public static final String ID = "egg-timer";
    private static final int MOST = 50;
    private static final int SHOWN = 4;
    private static final Type TYPE = new TypeToken<ArrayList<Timer>>() { }.getType();

    public static final class Timer {
        public String name = "";
        public long started;
        public long rings;
    }

    private static List<Timer> timers = new ArrayList<>();
    /** Ticks until the next ring of the bell, and how many are left. */
    private static int pause;
    private static int bells;

    @Override
    public void onInitializeClient() {
        timers = Store.load(Places.config("timers.json"), TYPE, ArrayList::new);
        ClientTickEvents.END_CLIENT_TICK.register(EggTimer::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "timers"), EggTimer::draw);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommandManager.literal("timer")
                .executes(context -> list(context.getSource()))
                .then(ClientCommandManager.literal("list").executes(context -> list(context.getSource())))
                .then(ClientCommandManager.literal("stop").then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                java.util.stream.Stream.concat(timers.stream().map(timer -> timer.name), java.util.stream.Stream.of("all")), builder))
                        .executes(context -> stop(context.getSource(), StringArgumentType.getString(context, "name")))))
                .then(ClientCommandManager.argument("time", StringArgumentType.word())
                        .executes(context -> start(context.getSource(), StringArgumentType.getString(context, "time"), ""))
                        .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                .executes(context -> start(context.getSource(), StringArgumentType.getString(context, "time"),
                                        StringArgumentType.getString(context, "name")))))));
    }

    public static List<Timer> timers() {
        return timers;
    }

    private static int start(FabricClientCommandSource source, String time, String name) {
        int seconds = Span.parse(time);
        if (seconds < 0) {
            source.sendError(Component.translatable("egg-timer.bad", time));
            return 0;
        }
        if (timers.size() >= MOST) {
            source.sendError(Component.translatable("egg-timer.many"));
            return 0;
        }
        Timer timer = new Timer();
        timer.name = name.isBlank() ? Component.translatable("egg-timer.name").getString() + " " + time : name.strip();
        timer.started = System.currentTimeMillis();
        timer.rings = timer.started + seconds * 1000L;
        timers.add(timer);
        timers.sort(Comparator.comparingLong(t -> t.rings));
        save();
        source.sendFeedback(Component.translatable("egg-timer.started", timer.name, Span.show(seconds)));
        return 1;
    }

    private static int list(FabricClientCommandSource source) {
        if (timers.isEmpty()) source.sendFeedback(Component.translatable("egg-timer.none"));
        for (Timer timer : timers) source.sendFeedback(Component.translatable("egg-timer.started", timer.name, Span.show(left(timer))));
        return timers.size();
    }

    private static int stop(FabricClientCommandSource source, String name) {
        List<Timer> gone = timers.stream().filter(timer -> name.equalsIgnoreCase("all") || timer.name.equalsIgnoreCase(name.strip())).toList();
        if (gone.isEmpty()) {
            source.sendError(Component.translatable("egg-timer.unknown", name));
            return 0;
        }
        timers.removeAll(gone);
        save();
        for (Timer timer : gone) source.sendFeedback(Component.translatable("egg-timer.stopped", timer.name));
        return gone.size();
    }

    private static void save() {
        Store.save(Places.config("timers.json"), timers);
    }

    private static long left(Timer timer) {
        return Math.max(0, (timer.rings - System.currentTimeMillis() + 999) / 1000);
    }

    private static void tick(Minecraft mc) {
        // Wait until somebody is there to hear it.
        if (mc.player == null || mc.level == null) return;
        if (bells > 0 && --pause <= 0) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), bells % 2 == 0 ? 1.5F : 1.2F, 1.0F));
            bells--;
            pause = 5;
        }
        long now = System.currentTimeMillis();
        boolean rang = false;
        while (!timers.isEmpty() && timers.getFirst().rings <= now) {
            Timer timer = timers.removeFirst();
            boolean late = now - timer.rings > 10_000;
            Component text = Component.translatable(late ? "egg-timer.late" : "egg-timer.done", timer.name).withColor(0xFFD866);
            mc.gui.getChat().addMessage(text);
            mc.player.displayClientMessage(text, true);
            rang = true;
        }
        if (rang) {
            bells = 6;
            pause = 0;
            save();
        }
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (timers.isEmpty() || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        long now = System.currentTimeMillis();
        // Status effects sit in the same corner.
        int y = mc.player.getActiveEffects().isEmpty() ? 4 : 56;
        for (Timer timer : timers.subList(0, Math.min(SHOWN, timers.size()))) {
            String name = mc.font.plainSubstrByWidth(timer.name, 90);
            String time = Span.show(left(timer));
            int width = mc.font.width(name) + mc.font.width(time) + 16;
            int x = g.guiWidth() - width - 4;
            double part = Math.clamp((now - timer.started) / (double) Math.max(1, timer.rings - timer.started), 0, 1);
            g.fill(x, y, x + width, y + 15, 0x80101418);
            g.fill(x, y + 14, x + (int) (width * part), y + 15, 0xFFE5733D);
            g.drawString(mc.font, name, x + 4, y + 3, 0xFFF3DFB4);
            g.drawString(mc.font, time, x + width - 4 - mc.font.width(time), y + 3, left(timer) <= 10 ? 0xFFFF8A5A : 0xFFFFFFFF);
            y += 17;
        }
    }
}
