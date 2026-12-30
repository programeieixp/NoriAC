package cc.noriac;

import cc.noriac.violation.ViolationManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class NoriAC extends JavaPlugin {
    private String alertPrefix;
    private ViolationManager violationManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        violationManager = new ViolationManager(this);
        long decayInterval = Math.max(1L, getConfig().getLong("violations.decay-interval-seconds", 60L)) * 20L;
        getServer().getScheduler().runTaskTimer(this, violationManager::decay, decayInterval, decayInterval);

        if (getCommand("noriac") != null) {
            getCommand("noriac").setExecutor(this);
        }
        getLogger().info("NoriAC " + getDescription().getVersion()
                + " enabled. Core and violation tracking are ready; detection checks are not enabled yet.");
    }

    @Override
    public void onDisable() {
        getLogger().info("NoriAC disabled.");
    }

    public ViolationManager getViolationManager() {
        return violationManager;
    }

    private void loadSettings() {
        String configuredPrefix = getConfig().getString("alerts.prefix", "&8[&bNoriAC&8]");
        alertPrefix = ChatColor.translateAlternateColorCodes('&', configuredPrefix) + " ";
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(alertPrefix + ChatColor.GREEN + "NoriAC is running.");
            sender.sendMessage(ChatColor.GRAY + "Version: " + ChatColor.WHITE + getDescription().getVersion());
            sender.sendMessage(ChatColor.GRAY + "Mode: " + ChatColor.YELLOW + "Core only — detection checks are not active");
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
