package cc.noriac.violation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Tracks per-player violation levels for future detection modules. */
public final class ViolationManager {
    private final JavaPlugin plugin;
    private final Map<UUID, Double> levels = new ConcurrentHashMap<>();

    public ViolationManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public double addViolation(Player player, String checkName, double amount) {
        if (amount <= 0.0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Violation amount must be a finite positive number.");
        }
        double level = levels.merge(player.getUniqueId(), amount, Double::sum);
        if (plugin.getConfig().getBoolean("alerts.enabled", true)) {
            String prefix = ChatColor.translateAlternateColorCodes('&',
                    plugin.getConfig().getString("alerts.prefix", "&8[&bNoriAC&8]"));
            String message = prefix + ChatColor.RED + " " + player.getName()
                    + ChatColor.GRAY + " failed " + ChatColor.YELLOW + checkName
                    + ChatColor.GRAY + " (VL: " + ChatColor.WHITE + String.format(java.util.Locale.ROOT, "%.1f", level) + ")";
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.hasPermission("noriac.alerts")) viewer.sendMessage(message);
            }
        }
        return level;
    }

    public double getViolationLevel(UUID playerId) {
        return levels.getOrDefault(playerId, 0.0);
    }

    public void clear(UUID playerId) {
        levels.remove(playerId);
    }

    public void decay() {
        if (!plugin.getConfig().getBoolean("violations.decay-enabled", true)) return;
        double amount = plugin.getConfig().getDouble("violations.decay-amount", 1.0);
        if (amount <= 0.0) return;
        levels.replaceAll((id, level) -> Math.max(0.0, level - amount));
        levels.entrySet().removeIf(entry -> entry.getValue() <= 0.0);
    }
}
