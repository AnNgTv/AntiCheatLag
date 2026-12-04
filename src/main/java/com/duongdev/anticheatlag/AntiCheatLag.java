package com.duongdev.anticheatlag;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AntiCheatLag extends JavaPlugin implements Listener {
    private final Map<UUID, Sample> samples = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("AntiCheatLag 1.1.0 enabled (detection-only mode).");
    }

    @Override
    public void onDisable() {
        samples.clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("anticheatlag.bypass") || player.getAllowFlight()
                || player.isFlying() || player.isInsideVehicle() || player.isGliding()
                || event.getTo() == null || event.getFrom().getWorld() != event.getTo().getWorld()) return;

        double dx = event.getTo().getX() - event.getFrom().getX();
        double dz = event.getTo().getZ() - event.getFrom().getZ();
        double step = Math.hypot(dx, dz);
        if (step > 8.0) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        long windowMs = Math.max(250L, getConfig().getLong("settings.window-ms", 1000L));
        Sample sample = samples.computeIfAbsent(id, ignored -> new Sample(now));
        sample.distance += step;

        if (now - sample.startedAt >= windowMs) {
            double perSecond = sample.distance * 1000.0 / Math.max(1L, now - sample.startedAt);
            double max = getConfig().getDouble("settings.max-horizontal-distance-per-second", 12.0);
            if (perSecond > max) sample.suspiciousWindows++;
            else sample.suspiciousWindows = Math.max(0, sample.suspiciousWindows - 1);

            int required = Math.max(1, getConfig().getInt("settings.consecutive-windows-to-alert", 2));
            if (sample.suspiciousWindows >= required
                    && now - sample.lastAlertAt >= getConfig().getLong("settings.alert-cooldown-ms", 10000L)) {
                alert(player, perSecond);
                sample.lastAlertAt = now;
                sample.suspiciousWindows = 0;
            }
            sample.startedAt = now;
            sample.distance = 0.0;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        samples.remove(event.getPlayer().getUniqueId());
    }

    private void alert(Player player, double distance) {
        String prefix = getConfig().getString("settings.alert-prefix", "&8[&cAntiCheatLag&8] ");
        String body = getConfig().getString("messages.alert", "&e{player} unusual movement: {distance}")
                .replace("{player}", player.getName())
                .replace("{distance}", String.format(java.util.Locale.US, "%.2f", distance));
        String message = ChatColor.translateAlternateColorCodes('&', prefix + body);
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("anticheatlag.notify")) staff.sendMessage(message);
        }
        getLogger().warning(ChatColor.stripColor(message));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("anticheatlag.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.GOLD + "/aclag reload");
            sender.sendMessage(ChatColor.GOLD + "/aclag info <player>");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "AntiCheatLag configuration reloaded.");
            return true;
        }
        if (args[0].equalsIgnoreCase("info") && args.length > 1) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) sender.sendMessage(ChatColor.RED + "Player is not online.");
            else {
                Sample sample = samples.get(target.getUniqueId());
                sender.sendMessage(ChatColor.YELLOW + target.getName() + ": "
                        + (sample == null ? "no movement sample" : String.format(java.util.Locale.US, "%.2f blocks in current window", sample.distance)));
            }
            return true;
        }
        sender.sendMessage(ChatColor.RED + "Usage: /aclag <reload|info <player>>");
        return true;
    }

    private static final class Sample {
        private long startedAt;
        private double distance;
        private int suspiciousWindows;
        private long lastAlertAt;
        private Sample(long startedAt) { this.startedAt = startedAt; }
    }
}