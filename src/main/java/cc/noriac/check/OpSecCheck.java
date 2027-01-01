package cc.noriac.check;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;

/**
 * Conservative OpSec side-channel signals. A flag is a review signal, not proof of cheating.
 * No automatic punishment is performed by this check.
 */
public final class OpSecCheck implements Listener {
    private static final String GUI_TITLE = ChatColor.DARK_RED + "NRAC Suspects";
    private final JavaPlugin plugin;
    private final YamlConfiguration checks;
    private final Map<UUID, Set<String>> evidence = new LinkedHashMap<>();
    private final Map<UUID, Set<String>> channels = new LinkedHashMap<>();
    private final Set<UUID> acceptedPacks = new LinkedHashSet<>();
    private final Map<UUID, Set<String>> detectedMods = new LinkedHashMap<>();

    public OpSecCheck(JavaPlugin plugin) {
        this.plugin = plugin;
        this.checks = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "checks.yml"));
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        if (!enabled("unsigned-chat-sig")) return;
        if (!Bukkit.getOnlineMode() && !checks.getBoolean(
                "opsec.force-offline-chat-signature-check", false)) return;

        boolean unsigned = event.signedMessage().signature() == null;
        if (unsigned) {
            UUID id = event.getPlayer().getUniqueId();
            String name = event.getPlayer().getName();
            Bukkit.getScheduler().runTask(plugin, () -> flag(id, name, "unsigned-chat-sig"));
        }
    }

    @EventHandler
    public void onRegisterChannel(PlayerRegisterChannelEvent event) {
        Player player = event.getPlayer();
        String channel = event.getChannel();
        channels.computeIfAbsent(player.getUniqueId(), ignored -> new LinkedHashSet<>()).add(channel);

        String detectedMod = identifyMod(channel);\n        if (detectedMod != null && enabled("mod-detection")) {\n            detectedMods.computeIfAbsent(player.getUniqueId(), ignored -> new LinkedHashSet<>()).add(detectedMod);\n            flag(player, "mod-channel:" + detectedMod);\n        }\n\n        if (enabled("opsec-brand") && containsOpSec(channel)) {
            flag(player, "opsec-channel");
        }
        if (enabled("vanilla-brand-spoof") && isVanillaBrand(player.getClientBrandName())
                && isNonVanillaChannel(channel)) {
            flag(player, "vanilla-brand-spoof");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        channels.put(player.getUniqueId(), new LinkedHashSet<>());
        acceptedPacks.remove(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            String brand = player.getClientBrandName();
            if (enabled("opsec-brand") && containsOpSec(brand)) {
                flag(player, "opsec-brand");
            }
            if (enabled("vanilla-brand-spoof") && isVanillaBrand(brand)) {
                Set<String> registered = channels.getOrDefault(player.getUniqueId(), Set.of());
                if (registered.stream().anyMatch(this::isNonVanillaChannel)) {
                    flag(player, "vanilla-brand-spoof");
                }
            }
        }, 20L);
    }

    @EventHandler
    public void onPackStatus(PlayerResourcePackStatusEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        switch (event.getStatus()) {
            case ACCEPTED -> acceptedPacks.add(id);
            case SUCCESSFULLY_LOADED -> {
                if (enabled("pack-loaded-without-accept") && !acceptedPacks.contains(id)) {
                    flag(event.getPlayer(), "pack-loaded-without-accept");
                }
                acceptedPacks.remove(id);
            }
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED ->
                    acceptedPacks.remove(id);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        channels.remove(event.getPlayer().getUniqueId());
        acceptedPacks.remove(event.getPlayer().getUniqueId());\n        detectedMods.remove(event.getPlayer().getUniqueId());
    }

    private boolean enabled(String key) {
        return checks.getBoolean("opsec.checks." + key, true);
    }

    private String identifyMod(String channel) {\n        if (channel == null) return null;\n        String value = channel.toLowerCase(java.util.Locale.ROOT);\n        String[] signatures = {"fabric:", "forge:", "fml:", "neoforge:", "lunarclient:", "badlion:", "labymod:", "feather:", "meteor:", "wurst:"};\n        for (String signature : signatures) if (value.startsWith(signature)) return signature.substring(0, signature.length() - 1);\n        return null;\n    }\n\n    private boolean isVanillaBrand(String brand) {
        return brand != null && brand.trim().equalsIgnoreCase("vanilla");
    }

    private boolean containsOpSec(String value) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT).contains("opsec");
    }

    private boolean isNonVanillaChannel(String channel) {
        if (channel == null) return false;
        String normalized = channel.toLowerCase(java.util.Locale.ROOT);
        return !normalized.equals("minecraft:brand")
                && !normalized.equals("minecraft:register")
                && !normalized.equals("minecraft:unregister")
                && !normalized.startsWith("minecraft:");
    }

    private void flag(Player player, String vector) {
        flag(player.getUniqueId(), player.getName(), vector);
    }

    private void flag(UUID id, String name, String vector) {
        Set<String> signals = evidence.computeIfAbsent(id, ignored -> new LinkedHashSet<>());
        if (!signals.add(vector)) return;

        String prefix = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("alerts.prefix", "&8[&bNRAC&8]"));
        String message = prefix + ChatColor.RED + " " + name + ChatColor.GRAY
                + " flagged as " + ChatColor.GOLD + "OpSec (B)" + ChatColor.GRAY
                + " [" + vector + "] — review only";
        if (plugin.getConfig().getBoolean("alerts.enabled", true)) {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.hasPermission("nrac.alerts")) viewer.sendMessage(message);
            }
            plugin.getLogger().warning(ChatColor.stripColor(message));
        }
    }

    public void openSuspects(Player viewer) {
        Inventory inventory = Bukkit.createInventory(null, 54, GUI_TITLE);
        int slot = 0;
        for (Map.Entry<UUID, Set<String>> entry : evidence.entrySet()) {
            if (slot >= inventory.getSize()) break;
            Player online = Bukkit.getPlayer(entry.getKey());
            String playerName = online != null ? online.getName() : Bukkit.getOfflinePlayer(entry.getKey()).getName();
            if (playerName == null) playerName = entry.getKey().toString().substring(0, 8);
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.RED + playerName + ChatColor.GRAY + " — " + ChatColor.GOLD + "OpSec (B)");
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Signals:");
            for (String signal : entry.getValue()) lore.add(ChatColor.YELLOW + "• " + signal);
            Set<String> mods = detectedMods.getOrDefault(entry.getKey(), Set.of());\n            if (!mods.isEmpty()) {\n                lore.add(ChatColor.AQUA + "Detected mod channels:");\n                for (String mod : mods) lore.add(ChatColor.BLUE + "• " + mod);\n            }\n            lore.add(ChatColor.DARK_GRAY + "Modded does not mean cheating; review manually.");
            meta.setLore(lore);
            item.setItemMeta(meta);
            inventory.setItem(slot++, item);
        }
        if (slot == 0) {
            ItemStack empty = new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = empty.getItemMeta();
            meta.setDisplayName(ChatColor.GRAY + "No OpSec flags yet");
            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        }
        viewer.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (GUI_TITLE.equals(event.getView().getTitle())) event.setCancelled(true);
    }
}
