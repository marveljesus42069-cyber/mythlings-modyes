package com.legion3000;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Queue;

public final class Legion3000 implements ModInitializer {
    public static final String MOD_ID = "legion3000";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final int TOTAL_SOLDIERS = 3000;
    private static final int COLUMNS = 60;
    private static final int ROWS = 50;
    private static final int PER_TICK = 12;
    private static final Queue<String> pendingSummons = new ArrayDeque<>();
    private static MinecraftServer activeServer;

    // Minecraft's built-in 26.2 player skins plus two bundled CC0 skin files.
    private static final String[] SKIN_TEXTURES = {
            "minecraft:entity/player/wide/steve",
            "minecraft:entity/player/wide/alex",
            "minecraft:entity/player/wide/ari",
            "minecraft:entity/player/wide/efe",
            "minecraft:entity/player/wide/kai",
            "minecraft:entity/player/wide/makena",
            "minecraft:entity/player/wide/noor",
            "minecraft:entity/player/wide/sunny",
            "minecraft:entity/player/wide/zuri",
            "legion3000:entity/player/skins/cyan_hoodie",
            "legion3000:entity/player/skins/rose_explorer"
    };

    private static final String[] TRIM_MATERIALS = {
            "quartz", "iron", "netherite", "redstone", "copper",
            "gold", "emerald", "diamond", "lapis", "amethyst"
    };

    private static final String[] TRIM_PATTERNS = {
            "sentry", "dune", "coast", "wild", "ward", "eye", "vex", "tide", "snout", "rib",
            "spire", "wayfinder", "shaper", "silence", "raiser", "host", "flow", "bolt"
    };

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("legion")
                    .then(Commands.literal("spawn").executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        beginSpawn(context.getSource(), player);
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(Commands.literal("remove").executes(context -> {
                        context.getSource().getServer().getCommands().performPrefixedCommand(
                                context.getSource(),
                                "kill @e[type=minecraft:mannequin,tag=legion3000]"
                        );
                        context.getSource().sendSuccess(
                                () -> Component.literal("Removed the Eternal Legion mannequins."),
                                true
                        );
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(Commands.literal("cancel").executes(context -> {
                        int cancelled = pendingSummons.size();
                        pendingSummons.clear();
                        activeServer = null;
                        context.getSource().sendSuccess(
                                () -> Component.literal("Cancelled pending legion spawns (" + cancelled + " left)."),
                                false
                        );
                        return Command.SINGLE_SUCCESS;
                    })));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (activeServer != server || pendingSummons.isEmpty()) return;

            int spawnedThisTick = 0;
            while (spawnedThisTick < PER_TICK && !pendingSummons.isEmpty()) {
                server.getCommands().performPrefixedCommand(
                        server.createCommandSourceStack(),
                        pendingSummons.poll()
                );
                spawnedThisTick++;
            }

            if (pendingSummons.isEmpty()) {
                activeServer = null;
                server.getPlayerList().broadcastSystemMessage(
                        Component.literal("§6THE ETERNAL LEGION §7has assembled. 3,000 soldiers stand ready."),
                        false
                );
                LOGGER.info("Finished spawning the {}-soldier legion.", TOTAL_SOLDIERS);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (activeServer == server) {
                pendingSummons.clear();
                activeServer = null;
            }
        });
    }

    private static void beginSpawn(CommandSourceStack source, ServerPlayer player) {
        if (!pendingSummons.isEmpty()) {
            source.sendFailure(Component.literal("A legion is already being assembled. Use /legion cancel first."));
            return;
        }

        // Entity yaw is the player's body direction. Do not use the camera look vector.
        float bodyYaw = player.getYRot();
        double radians = Math.toRadians(bodyYaw);
        Vec3 forward = new Vec3(-Math.sin(radians), 0, Math.cos(radians));
        Vec3 right = new Vec3(-Math.cos(radians), 0, -Math.sin(radians));
        Vec3 start = player.position().add(forward.scale(9));

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                double sideOffset = (col - (COLUMNS - 1) / 2.0) * 1.5;
                double depthOffset = row * 1.5;
                Vec3 pos = start.add(right.scale(sideOffset)).add(forward.scale(depthOffset));
                int soldierIndex = row * COLUMNS + col;
                pendingSummons.add(buildSummon(pos.x, pos.y, pos.z, bodyYaw, soldierIndex));
            }
        }

        activeServer = source.getServer();
        source.sendSuccess(
                () -> Component.literal("§6Assembling THE ETERNAL LEGION: 3,000 player-skin soldiers. Use /legion cancel to stop."),
                true
        );
        LOGGER.info("Started spawning a {}-soldier formation for {}", TOTAL_SOLDIERS, player.getName().getString());
    }

    private static String buildSummon(double x, double y, double z, float bodyYaw, int index) {
        String material = TRIM_MATERIALS[index % TRIM_MATERIALS.length];
        String pattern = TRIM_PATTERNS[(index / TRIM_MATERIALS.length) % TRIM_PATTERNS.length];

        String trim = "{material:" + quote("minecraft:" + material)
                + ",pattern:" + quote("minecraft:" + pattern) + "}";

        String helmet = item("netherite_helmet", trim);
        String chest = item("netherite_chestplate", trim);
        String legs = item("netherite_leggings", trim);
        String boots = item("netherite_boots", trim);
        String sword = "{id:" + quote("minecraft:netherite_sword") + ",count:1}";

        String skin = SKIN_TEXTURES[skinIndex(index)];
        String profile = "{texture:" + quote(skin) + ",model:" + quote("wide") + "}";

        return String.format(java.util.Locale.ROOT,
                "summon minecraft:mannequin %.3f %.3f %.3f {Tags:["
                        + quote("legion3000") + "],profile:%s,pose:" + quote("standing")
                        + ",main_hand:" + quote("right")
                        + ",immovable:1b,hide_description:1b,NoGravity:1b,Silent:1b,Invulnerable:1b,"
                        + "Rotation:[%.1ff,-12f],equipment:{head:%s,chest:%s,legs:%s,feet:%s,mainhand:%s}}",
                x, y, z, profile, bodyYaw, helmet, chest, legs, boots, sword);
    }

    private static int skinIndex(int index) {
        // A deterministic shuffle so adjacent rows do not all use the same few skins.
        int mixed = index * 1103515245 + 12345;
        return Math.floorMod(mixed >>> 16, SKIN_TEXTURES.length);
    }

    private static String item(String itemId, String trim) {
        return "{id:" + quote("minecraft:" + itemId)
                + ",count:1,components:{" + quote("minecraft:trim") + ":" + trim + "}}";
    }

    private static String quote(String value) {
        return Character.toString((char) 34) + value + Character.toString((char) 34);
    }
}
