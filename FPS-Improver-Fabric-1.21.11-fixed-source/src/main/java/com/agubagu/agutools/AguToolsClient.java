package com.agubagu.agutools;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.block.entity.BlockEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AguToolsClient implements ClientModInitializer {
    private static boolean menuOpen = false;
    private static boolean chestFinder = true;
    private static boolean chunkInspector = false;
    private static boolean playerRadar = true;

    private static KeyBinding menuKey;
    private static final List<String> chestLines = new ArrayList<>();
    private static final List<String> chunkLines = new ArrayList<>();
    private static final List<String> playerLines = new ArrayList<>();
    private static int scanTimer = 0;
    private static boolean prev1, prev2, prev3;

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.agutools.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) menuOpen = !menuOpen;
            boolean k1 = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_1);
            boolean k2 = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_2);
            boolean k3 = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_3);
            if (menuOpen && client.currentScreen == null && client.player != null) {
                if (k1 && !prev1) { chestFinder = !chestFinder; chestLines.clear(); }
                if (k2 && !prev2) { chunkInspector = !chunkInspector; chunkLines.clear(); }
                if (k3 && !prev3) { playerRadar = !playerRadar; playerLines.clear(); }
            }
            prev1 = k1; prev2 = k2; prev3 = k3;
            if (client.player == null || client.world == null) {
                chestLines.clear(); chunkLines.clear(); playerLines.clear(); scanTimer = 0;
                return;
            }
            if (++scanTimer >= 40) {
                scanTimer = 0;
                scanLoadedWorld(client);
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> renderHud(drawContext));
    }

    private static void scanLoadedWorld(MinecraftClient client) {
        chestLines.clear();
        chunkLines.clear();
        playerLines.clear();

        var player = client.player;
        var world = client.world;
        if (player == null || world == null) return;

        if (chestFinder) {
            BlockPos origin = player.getBlockPos();
            int radius = 20;
            for (BlockPos pos : BlockPos.iterate(
                    origin.add(-radius, -8, -radius),
                    origin.add(radius, 8, radius))) {
                var state = world.getBlockState(pos);
                if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.TRAPPED_CHEST) || state.isOf(Blocks.BARREL)) {
                    double distance = Math.sqrt(player.squaredDistanceTo(pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5));
                    chestLines.add(state.getBlock().getName().getString() + "  " +
                            pos.getX() + " " + pos.getY() + " " + pos.getZ() +
                            "  [" + Math.round(distance) + "m]");
                }
            }
            chestLines.sort(Comparator.comparingDouble(AguToolsClient::distanceFromLine));
            if (chestLines.size() > 6) chestLines.subList(6, chestLines.size()).clear();
        }

        if (playerRadar) {
            world.getPlayers().stream()
                    .filter(other -> other != player)
                    .filter(other -> player.squaredDistanceTo(other) <= 128 * 128)
                    .sorted(Comparator.comparingDouble(player::distanceTo))
                    .limit(6)
                    .forEach(other -> playerLines.add(other.getName().getString() +
                            "  [" + Math.round(player.distanceTo(other)) + "m]"));
        }

        if (chunkInspector) {
            ChunkPos center = player.getChunkPos();
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                    var chunk = world.getChunkManager().getWorldChunk(cp.x, cp.z);
                    if (chunk == null) continue;
                    int blockEntities = chunk.getBlockEntities().size();
                    if (blockEntities >= 8) {
                        chunkLines.add("Loaded chunk " + cp.x + ", " + cp.z +
                                "  [block entities: " + blockEntities + "]");
                    }
                }
            }
        }
    }

    private static double distanceFromLine(String line) {
        int open = line.lastIndexOf('[');
        int end = line.lastIndexOf('m');
        if (open < 0 || end < open) return Double.MAX_VALUE;
        try { return Double.parseDouble(line.substring(open + 1, end)); }
        catch (Exception ignored) { return Double.MAX_VALUE; }
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        int x = 8, y = 8;
        ctx.fill(x - 4, y - 4, x + 220, y + 18, 0x990B0D14);
        ctx.drawText(client.textRenderer, "FPS Improver  |  Right Shift: menu", x, y, 0xFFE7D7B5, true);
        y += 22;

        if (chestFinder && !chestLines.isEmpty()) {
            ctx.drawText(client.textRenderer, "Chest finder (loaded area)", x, y, 0xFFFFD27A, true);
            y += 12;
            for (String line : chestLines) {
                ctx.drawText(client.textRenderer, line, x, y, 0xFFFFFFFF, true);
                y += 11;
            }
        }
        if (playerRadar && !playerLines.isEmpty()) {
            ctx.drawText(client.textRenderer, "Visible players", x, y, 0xFF80D9FF, true);
            y += 12;
            for (String line : playerLines) {
                ctx.drawText(client.textRenderer, line, x, y, 0xFFFFFFFF, true);
                y += 11;
            }
        }
        if (chunkInspector && !chunkLines.isEmpty()) {
            ctx.drawText(client.textRenderer, "Chunk inspection (heuristic)", x, y, 0xFFB8E986, true);
            y += 12;
            for (String line : chunkLines) {
                ctx.drawText(client.textRenderer, line, x, y, 0xFFFFFFFF, true);
                y += 11;
            }
        }

        if (menuOpen) {
            int top = 100;
            ctx.fill(70, top, 310, top + 112, 0xE0101420);
            ctx.drawBorder(70, top, 240, 112, 0xFFB99B68);
            ctx.drawText(client.textRenderer, "FPS Improver modules", 82, top + 10, 0xFFFFD7A0, false);
            ctx.drawText(client.textRenderer, "[1] Chest finder: " + onOff(chestFinder), 82, top + 30, 0xFFFFFFFF, false);
            ctx.drawText(client.textRenderer, "[2] Chunk inspector: " + onOff(chunkInspector), 82, top + 48, 0xFFFFFFFF, false);
            ctx.drawText(client.textRenderer, "[3] Player radar: " + onOff(playerRadar), 82, top + 66, 0xFFFFFFFF, false);
            ctx.drawText(client.textRenderer, "Press 1 / 2 / 3 to toggle; Right Shift closes", 82, top + 88, 0xFFB7C0D0, false);

        }
    }

    private static String onOff(boolean value) { return value ? "ON" : "OFF"; }
}
