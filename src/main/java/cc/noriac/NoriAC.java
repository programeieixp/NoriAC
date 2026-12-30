package cc.noriac;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class NoriAC extends JavaPlugin {
    private String alertPrefix;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        if (getCommand("noriac") != null) {
            getCommand("noriac").setExecutor(this);
        }
        getLogger().info("NoriAC " + getPluginMeta().getVersion() + " enabled. Detection checks are not enabled in this core build.");
    }

    @Override
    public void onDisable() {
        getLogger().info("NoriAC disabled.");
    }

    private void loadSettings() {
        String configuredPrefix = getConfig().getString("alerts.prefix", "&8[&bNoriAC&8]");
        alertPrefix = ChatColor.translateAlternateColorCodes('&', configuredPrefix) + " ";
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(alertPrefix + ChatColor.GREEN + "NoriAC is running.");
            sender.sendMessage(ChatColor.GRAY + "Version: " + ChatColor.WHITE + getPluginMeta().getVersion());
            sender.sendMessage(ChatColor.GRAY + "Mode: " + ChatColor.YELLOW + "Core only — no detection checks enabled");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("noriac.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            reloadConfig();
            loadSettings();
            sender.sendMessage(alertPrefix + ChatColor.GREEN + "Configuration reloaded.");
            return true;
        }
        sender.sendMessage(ChatColor.YELLOW + "Usage: /noriac <status|reload>");
        return true;
    }
}
