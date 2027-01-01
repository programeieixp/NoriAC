package cc.noriac;

import cc.noriac.check.OpSecCheck;
import cc.noriac.violation.ViolationManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class NoriAC extends JavaPlugin {
    private String alertPrefix;
    private ViolationManager violationManager;
    private OpSecCheck opSecCheck;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        if (!new java.io.File(getDataFolder(), "checks.yml").exists()) saveResource("checks.yml", false);
        loadSettings();

        violationManager = new ViolationManager(this);
        opSecCheck = new OpSecCheck(this);
        getServer().getPluginManager().registerEvents(opSecCheck, this);

        long decayInterval = Math.max(1L, getConfig().getLong("violations.decay-interval-seconds", 60L)) * 20L;
        getServer().getScheduler().runTaskTimer(this, violationManager::decay, decayInterval, decayInterval);

        getCommand("nrac").setExecutor(this);
        getCommand("sus").setExecutor(this);
        getLogger().info("NRAC " + getDescription().getVersion() + " enabled. OpSec review check is active.");
    }

    @Override
    public void onDisable() {
        getLogger().info("NRAC disabled.");
    }

    public ViolationManager getViolationManager() {
        return violationManager;
    }

    private void loadSettings() {
        String configuredPrefix = getConfig().getString("alerts.prefix", "&8[&bNRAC&8]");
        alertPrefix = ChatColor.translateAlternateColorCodes('&', configuredPrefix) + " ";
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("sus") || (args.length > 0 && args[0].equalsIgnoreCase("sus"))) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("This command can only be used in-game.");
                return true;
            }
            opSecCheck.openSuspects(player);
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(alertPrefix + ChatColor.GREEN + "NRAC is running.");
            sender.sendMessage(ChatColor.GRAY + "Version: " + ChatColor.WHITE + getDescription().getVersion());
            sender.sendMessage(ChatColor.GRAY + "Checks: " + ChatColor.GOLD + "OpSec side-channel review");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("nrac.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
                return true;
            }
            reloadConfig();
            loadSettings();
            sender.sendMessage(alertPrefix + ChatColor.GREEN + "Configuration reloaded. Restart to reload checks.yml.");
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /nrac <status|sus|reload>");
        return true;
    }
}
