/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;

import java.util.*;

final class DeathBackup {
    private DeathBackup() {
    }

    record Snapshot(ItemStack[] contents, ItemStack[] armor, int level) {
    }

    static final Map<UUID, Snapshot> BACKUPS = new HashMap<>();

    static ItemStack[] copy(ItemStack[] stacks) {
        ItemStack[] out = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            out[i] = stacks[i] == null ? null : stacks[i].clone();
        }
        return out;
    }
}

final class DeathListener implements Listener {
    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        DeathBackup.BACKUPS.put(player.getUniqueId(), new DeathBackup.Snapshot(
                DeathBackup.copy(player.getInventory().getContents()),
                DeathBackup.copy(player.getInventory().getArmorContents()),
                player.getLevel()));
    }
}

final class InventorySubcommand implements SubcommandHandler {
    static final String SEE = "zn.inventory.see";
    static final String CLEAR = "zn.inventory.clear";
    static final String CLONE = "zn.inventory.clone";
    static final String GIVE = "zn.inventory.give";
    static final String ROLLBACK = "zn.inventory.rollback";
    static final String ADMIN = "zn.inventory.admin";
    private static final Map<String, String> ACTIONS = actions();
    private final ZellysNexus plugin;

    InventorySubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                InventoryMenu.show(translator, plugin, player);
                return;
            }
            player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "see":
                if (!player.hasPermission("zn.inventory.see")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player seeTarget = player.getServer().getPlayerExact(args[1]);
                if (seeTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                player.openInventory(seeTarget.getInventory());
                break;

            case "endersee":
                if (!player.hasPermission("zn.inventory.see")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player enderSeeTarget = player.getServer().getPlayerExact(args[1]);
                if (enderSeeTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                player.openInventory(enderSeeTarget.getEnderChest());
                break;

            case "clear":
                if (!player.hasPermission("zn.inventory.clear")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length > 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player clearTarget = args.length == 1 ? player : player.getServer().getPlayerExact(args[1]);
                if (clearTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                ThreadRouter.owner(plugin, clearTarget, () -> clearTarget.getInventory().clear());
                player.sendMessage(Messages.of(translator, TranslationKey.INV_CLEARED, clearTarget.getName()));
                break;

            case "enderclear":
                if (!player.hasPermission("zn.inventory.clear")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player enderClearTarget = player.getServer().getPlayerExact(args[1]);
                if (enderClearTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                ThreadRouter.owner(plugin, enderClearTarget, () -> enderClearTarget.getEnderChest().clear());
                player.sendMessage(Messages.of(translator, TranslationKey.INV_ENDER_CLEARED, enderClearTarget.getName()));
                break;

            case "clone":
                if (!player.hasPermission("zn.inventory.clone")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length != 3) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player cloneSrc = player.getServer().getPlayerExact(args[1]);
                Player cloneDest = player.getServer().getPlayerExact(args[2]);
                if (cloneSrc == null || cloneDest == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                ThreadRouter.owner(plugin, cloneSrc, () -> {
                    ItemStack[] contents = DeathBackup.copy(cloneSrc.getInventory().getContents());
                    ThreadRouter.owner(plugin, cloneDest, () -> cloneDest.getInventory().setContents(contents));
                });
                player.sendMessage(Messages.of(translator, TranslationKey.INV_CLONED, cloneSrc.getName(), cloneDest.getName()));
                break;

            case "enderclone":
                if (!player.hasPermission("zn.inventory.clone")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length != 3) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player enderCloneSrc = player.getServer().getPlayerExact(args[1]);
                Player enderCloneDest = player.getServer().getPlayerExact(args[2]);
                if (enderCloneSrc == null || enderCloneDest == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                ThreadRouter.owner(plugin, enderCloneSrc, () -> {
                    ItemStack[] contents = DeathBackup.copy(enderCloneSrc.getEnderChest().getContents());
                    ThreadRouter.owner(plugin, enderCloneDest, () -> enderCloneDest.getEnderChest().setContents(contents));
                });
                player.sendMessage(Messages.of(translator, TranslationKey.INV_ENDER_CLONED, enderCloneSrc.getName(), enderCloneDest.getName()));
                break;

            case "give":
                if (!player.hasPermission("zn.inventory.give")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length < 3 || args.length > 4) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player giveTarget = player.getServer().getPlayerExact(args[1]);
                if (giveTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                Material mat = Material.matchMaterial(args[2]);
                if (mat == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_INVALID_MATERIAL, args[2]));
                    return;
                }
                int amount = 1;
                if (args.length == 4) {
                    try {
                        amount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                        return;
                    }
                }
                ItemStack given = new ItemStack(mat, amount);
                ThreadRouter.owner(plugin, giveTarget, () -> giveTarget.getInventory().addItem(given));
                player.sendMessage(Messages.of(translator, TranslationKey.INV_GIVEN, amount + "x " + mat.name(), giveTarget.getName()));
                break;

            case "endergive":
                if (!player.hasPermission("zn.inventory.give")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length < 3 || args.length > 4) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                    return;
                }
                Player enderGiveTarget = player.getServer().getPlayerExact(args[1]);
                if (enderGiveTarget == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                    return;
                }
                Material enderMat = Material.matchMaterial(args[2]);
                if (enderMat == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_INVALID_MATERIAL, args[2]));
                    return;
                }
                int enderAmount = 1;
                if (args.length == 4) {
                    try {
                        enderAmount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Messages.of(translator, TranslationKey.INV_USAGE));
                        return;
                    }
                }
                ItemStack enderGiven = new ItemStack(enderMat, enderAmount);
                ThreadRouter.owner(plugin, enderGiveTarget, () -> enderGiveTarget.getEnderChest().addItem(enderGiven));
                player.sendMessage(Messages.of(translator, TranslationKey.INV_ENDER_GIVEN, enderAmount + "x " + enderMat.name(), enderGiveTarget.getName()));
                break;

            case "rollback":
                if (!player.hasPermission("zn.inventory.rollback")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length == 1 && plugin.dialogs().useDialogs()) {
                    RollbackMenu.show(translator, player, 0);
                    return;
                }
                Player rollTarget = player;
                if (args.length == 2) {
                    rollTarget = player.getServer().getPlayerExact(args[1]);
                    if (rollTarget == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.INV_OFFLINE));
                        return;
                    }
                }
                DeathBackup.Snapshot snapshot = DeathBackup.BACKUPS.get(rollTarget.getUniqueId());
                if (snapshot == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INV_EMPTY));
                    return;
                }
                Player restored = rollTarget;
                ThreadRouter.owner(plugin, restored, () -> {
                    restored.getInventory().setContents(DeathBackup.copy(snapshot.contents()));
                    restored.getInventory().setArmorContents(DeathBackup.copy(snapshot.armor()));
                    restored.setLevel(snapshot.level());
                });
                player.sendMessage(Messages.of(translator, TranslationKey.INV_RESTORED));
                break;

            case "reload":
                if (!player.hasPermission("zn.inventory.admin")) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                DeathBackup.BACKUPS.keySet().removeIf(id -> player.getServer().getPlayer(id) == null);
                player.sendMessage(Messages.of(translator, TranslationKey.INV_RELOADED));
                break;

            default:
                player.sendMessage(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, sub));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> visible = ACTIONS.entrySet().stream()
                    .filter(e -> e.getValue() == null || source.getSender().hasPermission(e.getValue()))
                    .map(Map.Entry::getKey)
                    .toList();
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String permission = ACTIONS.get(sub);
        if (!ACTIONS.containsKey(sub) || sub.equals("menu") || sub.equals("reload") || !source.getSender().hasPermission(permission)) {
            return List.of();
        }
        if (args.length == 2) {
            return SubcommandHandler.players(args, 1);
        }
        if (args.length == 3 && (sub.equals("clone") || sub.equals("enderclone"))) {
            return SubcommandHandler.players(args, 2);
        }
        if (args.length == 3 && (sub.equals("give") || sub.equals("endergive"))) {
            return SubcommandHandler.matching(Arrays.stream(Material.values())
                    .filter(Material::isItem)
                    .map(m -> m.name().toLowerCase(Locale.ROOT))
                    .toList(), args, 2);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return SEE;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }

    private static Map<String, String> actions() {
        Map<String, String> actions = new LinkedHashMap<>();
        actions.put("menu", null);
        actions.put("see", SEE);
        actions.put("endersee", SEE);
        actions.put("clear", CLEAR);
        actions.put("enderclear", CLEAR);
        actions.put("clone", CLONE);
        actions.put("enderclone", CLONE);
        actions.put("give", GIVE);
        actions.put("endergive", GIVE);
        actions.put("rollback", ROLLBACK);
        actions.put("reload", ADMIN);
        return actions;
    }
}

public final class InventoryModule {
    private InventoryModule() {
    }

    public static long enable(ZellysNexus plugin) {
        return enable(plugin, plugin.znCommand());
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand) {
        long start = System.nanoTime();
        plugin.getServer().getPluginManager().registerEvents(new DeathListener(), plugin);
        InventorySubcommand cmd = new InventorySubcommand(plugin);
        if (znCommand != null) {
            znCommand.registerHandler("inventory", "inv", cmd);
            znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry(
                    "inventory",
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_INVENTORY,
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_INVENTORY_TIP,
                    dev.zellys.nexus.common.dialog.DialogPalette.SOFT_BLUE,
                    cmd::canUse,
                    50,
                    (player, back) -> InventoryMenu.show(plugin.translator(), plugin, player, back)
            ));
        }
        for (String node : List.of(InventorySubcommand.SEE, InventorySubcommand.CLEAR, InventorySubcommand.CLONE,
                InventorySubcommand.GIVE, InventorySubcommand.ROLLBACK, InventorySubcommand.ADMIN)) {
            plugin.permission(node, PermissionDefault.OP);
        }
        plugin.registerRootAlias("inventory", cmd);
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("invsee", SubcommandHandler.forward(cmd, InventorySubcommand.SEE, "see"));
        aliases.put("endersee", SubcommandHandler.forward(cmd, InventorySubcommand.SEE, "endersee"));
        aliases.put("ecsee", SubcommandHandler.forward(cmd, InventorySubcommand.SEE, "endersee"));
        aliases.put("clearinventory", SubcommandHandler.forward(cmd, InventorySubcommand.CLEAR, "clear"));
        aliases.put("ci", SubcommandHandler.forward(cmd, InventorySubcommand.CLEAR, "clear"));
        aliases.put("invrollback", SubcommandHandler.forward(cmd, InventorySubcommand.ROLLBACK, "rollback"));
        plugin.registerRootAliases(aliases);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
