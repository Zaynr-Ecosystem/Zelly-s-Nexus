/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.debug;

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.BuildInfo;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.debug.DiagnosticResult;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class DebugSubcommand implements SubcommandHandler {
    static final String PERMISSION = "zn.debug";
    private static final List<String> AREAS = List.of(
        "environment", "configuration", "translation", "persistence", "storage",
        "listeners", "commands_permissions", "user_interface", "utilities",
        "player_simulation", "auth", "clans", "files", "toolkit", "threads", "world"
    );
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private final ZellysNexus plugin;

    DebugSubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        CommandSender sender = source.getSender();
        if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("menu"))) {
            if (sender instanceof Player player && plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.DebugDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                return;
            }
        }
        String area = args.length == 0 ? "all" : args[0].toLowerCase(Locale.ROOT);
        if (args.length > 1 || (!area.equals("all") && !AREAS.contains(area))) {
            Messages.send(sender, translator, TranslationKey.DEBUG_USAGE);
            return;
        }
        Map<String, CompletableFuture<List<DiagnosticResult>>> runs = new LinkedHashMap<>();
        for (String name : area.equals("all") ? AREAS : List.of(area)) {
            runs.put(name, runArea(name, sender).orTimeout(10, TimeUnit.SECONDS).exceptionally(e -> List.of(DiagnosticResult.fail(name, "timeout", e.toString()))));
        }
        AsyncFailures.logged(CompletableFuture.allOf(runs.values().toArray(CompletableFuture[]::new)).thenRun(() -> report(sender, runs)));
    }

    private void report(CommandSender sender, Map<String, CompletableFuture<List<DiagnosticResult>>> runs) {
        Translator translator = plugin.translator();
        List<String> lines = new ArrayList<>();
        BuildInfo build = BuildInfo.load();
        lines.add(translator.get(TranslationKey.BOOT_BUILD, build.version(), build.compiled(), build.published()));
        Messages.send(sender, translator, TranslationKey.BOOT_BUILD, build.version(), build.compiled(), build.published());
        int passed = 0;
        int failed = 0;
        for (Map.Entry<String, CompletableFuture<List<DiagnosticResult>>> run : runs.entrySet()) {
            List<DiagnosticResult> results = run.getValue().join();
            for (DiagnosticResult r : results) {
                if (r.passed()) {
                    passed++;
                    String msg = translator.get(TranslationKey.DEBUG_PASS, r.group() + "/" + r.name());
                    lines.add(msg);
                    Messages.send(sender, translator, TranslationKey.DEBUG_PASS, r.group() + "/" + r.name());
                } else {
                    failed++;
                    String msg = translator.get(TranslationKey.DEBUG_FAIL, r.group() + "/" + r.name(), r.detail());
                    lines.add(msg);
                    Messages.send(sender, translator, TranslationKey.DEBUG_FAIL, r.group() + "/" + r.name(), r.detail());
                }
            }
        }
        int total = passed + failed;
        String summary = translator.get(TranslationKey.DEBUG_SUMMARY, passed, failed, total);
        lines.add(summary);
        Messages.send(sender, translator, TranslationKey.DEBUG_SUMMARY, passed, failed, total);
        plugin.getLogger().info(summary);

        ThreadRouter.async(plugin, () -> {
            Path file = dev.zellys.nexus.config.ModulePaths.debugDir(plugin.getDataFolder().toPath()).resolve("debug-" + STAMP.format(LocalDateTime.now()) + ".log");
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, lines);
                Messages.send(sender, translator, TranslationKey.DEBUG_REPORT_SAVED, file);
            } catch (IOException e) {
                Messages.send(sender, translator, TranslationKey.DEBUG_REPORT_FAILED, e.getMessage());
            }
        });
    }

    private CompletableFuture<List<DiagnosticResult>> runArea(String area, CommandSender sender) {
        return switch (area) {
            case "translation" -> CompletableFuture.completedFuture(checkTranslation());
            case "auth" -> runAsyncCheck(this::checkAuth);
            case "clans" -> runAsyncCheck(this::checkClans);
            case "files" -> runAsyncCheck(this::checkFiles);
            case "toolkit" -> CompletableFuture.completedFuture(checkToolkit());
            case "threads" -> checkThreads();
            case "world" -> checkWorld(sender);
            case "environment" -> CompletableFuture.completedFuture(runGroup(new EnvironmentDiagnostics()));
            case "configuration" -> CompletableFuture.completedFuture(runGroup(new ConfigurationDiagnostics()));
            case "persistence" -> CompletableFuture.completedFuture(runGroup(new PersistenceDiagnostics()));
            case "storage" -> CompletableFuture.completedFuture(runGroup(new StorageDiagnostics()));
            case "listeners" -> CompletableFuture.completedFuture(runGroup(new ListenersDiagnostics()));
            case "commands_permissions" -> CompletableFuture.completedFuture(runGroup(new CommandsAndPermissionsDiagnostics()));
            case "user_interface" -> CompletableFuture.completedFuture(runGroup(new UserInterfaceDiagnostics()));
            case "utilities" -> CompletableFuture.completedFuture(runGroup(new UtilityDiagnostics()));
            case "player_simulation" -> CompletableFuture.completedFuture(runGroup(new PlayerSimulationDiagnostics()));
            default -> CompletableFuture.completedFuture(List.of(DiagnosticResult.fail("unknown", area, "Unknown area")));
        };
    }

    private CompletableFuture<List<DiagnosticResult>> runAsyncCheck(java.util.function.Supplier<List<DiagnosticResult>> check) {
        CompletableFuture<List<DiagnosticResult>> result = new CompletableFuture<>();
        ThreadRouter.async(plugin, () -> {
            try {
                result.complete(check.get());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result;
    }

    private List<DiagnosticResult> runGroup(DiagnosticGroup group) {
        try {
            return group.run(plugin);
        } catch (Throwable t) {
            return List.of(DiagnosticResult.fail(group.id(), "crash", t.getMessage() != null ? t.getMessage() : t.toString()));
        }
    }

    private CompletableFuture<List<DiagnosticResult>> checkThreads() {
        Server server = plugin.getServer();
        Location spawn = server.getWorlds().get(0).getSpawnLocation();
        CompletableFuture<List<DiagnosticResult>> result = new CompletableFuture<>();
        ThreadRouter.async(plugin, () -> {
            List<DiagnosticResult> res = new ArrayList<>();
            recordCheck(res, "threads", "async-off-tick", !server.isGlobalTickThread() && !server.isOwnedByCurrentRegion(spawn));
            ThreadRouter.global(plugin, () -> {
                recordCheck(res, "threads", "global", server.isGlobalTickThread());
                result.complete(res);
            });
        });
        return result;
    }

    private CompletableFuture<List<DiagnosticResult>> checkWorld(CommandSender sender) {
        Location base = sender instanceof Player player ? player.getLocation() : plugin.getServer().getWorlds().get(0).getSpawnLocation();
        World world = base.getWorld();
        Location probe = new Location(world, base.getBlockX(), world.getMaxHeight() - 1, base.getBlockZ());
        CompletableFuture<List<DiagnosticResult>> result = new CompletableFuture<>();
        AsyncFailures.logged(world.getChunkAtAsync(probe).thenRun(() -> ThreadRouter.region(plugin, probe, () -> {
            try {
                List<DiagnosticResult> res = new ArrayList<>();
                recordCheck(res, "world", "region-owner", plugin.getServer().isOwnedByCurrentRegion(probe));
                Block block = probe.getBlock();
                BlockData original = block.getBlockData();
                Material marker = original.getMaterial() == Material.STONE ? Material.GLASS : Material.STONE;
                try {
                    block.setType(marker, false);
                    recordCheck(res, "world", "block-set", block.getType() == marker);
                } finally {
                    block.setBlockData(original, false);
                }
                recordCheck(res, "world", "block-restored", block.getBlockData().equals(original));
                result.complete(res);
            } catch (RuntimeException e) {
                result.complete(List.of(DiagnosticResult.fail("world", "exception", e.toString())));
            }
        })));
        return result;
    }

    private List<DiagnosticResult> checkTranslation() {
        Translator translator = plugin.translator();
        List<DiagnosticResult> res = new ArrayList<>();
        int en = translator.completion("en");
        int es = translator.completion("es");
        if (en == 100) {
            res.add(DiagnosticResult.pass("translation", "en"));
        } else {
            res.add(DiagnosticResult.fail("translation", "en", "completion=" + en + "%"));
        }
        if (es == 100) {
            res.add(DiagnosticResult.pass("translation", "es"));
        } else {
            res.add(DiagnosticResult.fail("translation", "es", "completion=" + es + "%"));
        }
        return res;
    }

    private List<DiagnosticResult> checkAuth() {
        List<DiagnosticResult> res = new ArrayList<>();
        Path temp = null;
        try {
            temp = Files.createTempDirectory("zn-debug-auth");
            AuthService service = new AuthService(new YamlStore(temp.resolve("auth.yml")));
            UUID premium = UUID.randomUUID();
            recordCheck(res, "auth", "register", service.register(premium, "10.9.9.1", "secret") == AuthService.AuthResult.OK);
            service.setPremium(premium);
            service.logout(premium);
            recordCheck(res, "auth", "premium-autologin", service.autoLoginIfPremium(premium, "Zell", "10.9.9.1", true));
            UUID passwordOnly = UUID.randomUUID();
            service.register(passwordOnly, "10.9.9.2", "secret");
            service.setPasswordOnly(passwordOnly);
            service.logout(passwordOnly);
            recordCheck(res, "auth", "password-only-blocked", !service.autoLoginIfPremium(passwordOnly, "Zell", "10.9.9.2"));
            recordCheck(res, "auth", "login-wrong", service.login(premium, "10.9.9.1", "wrong") == AuthService.AuthResult.WRONG_PASSWORD);
        } catch (Exception e) {
            res.add(DiagnosticResult.fail("auth", "exception", e.toString()));
        } finally {
            deleteTemp(temp);
        }
        return res;
    }

    private List<DiagnosticResult> checkClans() {
        List<DiagnosticResult> res = new ArrayList<>();
        Path temp = null;
        try {
            temp = Files.createTempDirectory("zn-debug-clans");
            ClanService service = new ClanService(new YamlStore(temp.resolve("clans.yml")));
            UUID owner = UUID.randomUUID();
            UUID member = UUID.randomUUID();
            recordCheck(res, "clans", "create", service.create(owner, "Debug") == ClanService.ClanResult.OK);
            recordCheck(res, "clans", "invite", service.invite(owner, member) == ClanService.ClanResult.OK);
            recordCheck(res, "clans", "accept", service.accept(member) == ClanService.ClanResult.OK);
            recordCheck(res, "clans", "friendly", service.areFriendly(owner, member));
            service.setGlobalFf(true);
            recordCheck(res, "clans", "globalff", !service.areFriendly(owner, member));
            service.setGlobalFf(false);
            recordCheck(res, "clans", "globalff-off", service.areFriendly(owner, member));
        } catch (Exception e) {
            res.add(DiagnosticResult.fail("clans", "exception", e.toString()));
        } finally {
            deleteTemp(temp);
        }
        return res;
    }

    private List<DiagnosticResult> checkFiles() {
        List<DiagnosticResult> res = new ArrayList<>();
        Path temp = null;
        try {
            temp = Files.createTempDirectory("zn-debug-files");
            YamlStore store = new YamlStore(temp.resolve("roundtrip.yml"));
            Map<String, Object> data = new HashMap<>();
            data.put("name", "Zelly");
            data.put("numbers", List.of(1, 2, 3));
            Map<String, Object> nested = new HashMap<>();
            nested.put("on", true);
            data.put("nested", nested);
            store.save(data);
            Map<String, Object> back = store.load();
            recordCheck(res, "files", "roundtrip", "Zelly".equals(back.get("name")) && back.get("nested") instanceof Map);
        } catch (Exception e) {
            res.add(DiagnosticResult.fail("files", "exception", e.toString()));
        } finally {
            deleteTemp(temp);
        }
        return res;
    }

    @SuppressWarnings("unchecked")
    private List<DiagnosticResult> checkToolkit() {
        List<DiagnosticResult> res = new ArrayList<>();
        Path temp = null;
        try {
            temp = Files.createTempDirectory("zn-debug-toolkit");
            YamlStore store = new YamlStore(temp.resolve("kits.yml"));
            org.bukkit.inventory.ItemStack original = new org.bukkit.inventory.ItemStack(org.bukkit.Material.STONE, 2);
            Map<String, Object> node = new HashMap<>();
            node.put("cooldown", 60L);
            node.put("items", List.of(original.serialize()));
            Map<String, Object> root = new HashMap<>();
            root.put("starter", node);
            store.save(root);
            Map<String, Object> back = store.load();
            Object kitRaw = back.get("starter");
            boolean roundtrip = false;
            if (kitRaw instanceof Map) {
                Object itemsRaw = ((Map<?, ?>) kitRaw).get("items");
                if (itemsRaw instanceof List && !((List<?>) itemsRaw).isEmpty() && ((List<?>) itemsRaw).get(0) instanceof Map) {
                    org.bukkit.inventory.ItemStack restored = org.bukkit.inventory.ItemStack.deserialize((Map<String, Object>) ((List<?>) itemsRaw).get(0));
                    roundtrip = restored.getType() == org.bukkit.Material.STONE && restored.getAmount() == 2;
                }
            }
            recordCheck(res, "toolkit", "kit-roundtrip", roundtrip);
            recordCheck(res, "toolkit", "kit-cooldown", dev.zellys.nexus.toolkit.ToolkitData.kitCooldownLeft(60L, 1000L, 1030L) == 30L
                    && dev.zellys.nexus.toolkit.ToolkitData.kitCooldownLeft(60L, 1000L, 2000L) == 0L
                    && dev.zellys.nexus.toolkit.ToolkitData.kitCooldownLeft(0L, 1000L, 1001L) == 0L);
        } catch (Exception e) {
            res.add(DiagnosticResult.fail("toolkit", "exception", e.toString()));
        } finally {
            deleteTemp(temp);
        }
        return res;
    }

    private static void recordCheck(List<DiagnosticResult> list, String group, String name, boolean ok) {
        list.add(ok ? DiagnosticResult.pass(group, name) : DiagnosticResult.fail(group, name, "check failed"));
    }

    private static void deleteTemp(Path temp) {
        if (temp == null) {
            return;
        }
        try (var stream = Files.walk(temp)) {
            for (Path path : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException e) { temp.toFile().deleteOnExit(); }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length > 1) {
            return List.of();
        }
        List<String> options = new ArrayList<>(AREAS);
        options.add("all");
        if (source.getSender() instanceof Player) {
            options.add("menu");
        }
        return SubcommandHandler.matching(options, args.length == 0 ? new String[] {""} : args, 0);
    }

    @Override
    public String permission() {
        return PERMISSION;
    }
}

public final class DebugModule {
    private DebugModule() {
    }

    public static long enable(ZellysNexus plugin) {
        return enable(plugin, plugin.znCommand());
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand) {
        long start = System.nanoTime();
        DebugSubcommand cmd = new DebugSubcommand(plugin);
        if (znCommand != null) {
            znCommand.registerHandler("debug", null, cmd);
        }
        plugin.permission(DebugSubcommand.PERMISSION, org.bukkit.permissions.PermissionDefault.OP);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
