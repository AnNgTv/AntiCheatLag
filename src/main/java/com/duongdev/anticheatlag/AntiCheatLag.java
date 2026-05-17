package com.duongdev.anticheatlag;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Random;

public class AntiCheatLag extends JavaPlugin implements Listener {

    private final Map<UUID, Location> lastSafeLocation = new HashMap<>();
    private final Map<UUID, Integer> cheatViolations = new HashMap<>();
    private final Random random = new Random();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("AntiCheatLag đã kích hoạt! Sẵn sàng gây lag cho cheater.");
        
        // Task dọn dẹp bộ nhớ mỗi 5 phút
        new BukkitRunnable() {
            @Override
            public void run() {
                lastSafeLocation.clear();
            }
        }.runTaskTimer(this, 6000, 6000);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("anticheatlag.bypass") || player.getAllowFlight()) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        double distance = from.distance(to);
        
        // Kiểm tra di chuyển bất thường (Speed hack hoặc Fly)
        // Lưu ý: Đây là kiểm tra cơ bản, có thể tinh chỉnh thêm
        if (distance > 0.8 && !player.isFlying()) {
            UUID uuid = player.getUniqueId();
            int violations = cheatViolations.getOrDefault(uuid, 0) + 1;
            cheatViolations.put(uuid, violations);

            if (violations > 5) {
                // Gây lag bằng Rubberbanding (Teleport ngược lại)
                if (random.nextInt(10) < 7) { // 70% tỉ lệ bị kéo lại
                    event.setTo(from);
                    player.sendMessage("§cMáy chủ đang gặp sự cố kết nối... (Fake Lag)");
                }
            }
        } else {
            // Lưu vị trí an toàn nếu di chuyển bình thường
            lastSafeLocation.put(player.getUniqueId(), from);
            // Giảm dần violation nếu di chuyển bình thường
            if (random.nextInt(100) < 5) {
                cheatViolations.put(player.getUniqueId(), Math.max(0, cheatViolations.getOrDefault(player.getUniqueId(), 0) - 1));
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (cheatViolations.getOrDefault(player.getUniqueId(), 0) > 10) {
            // 50% tỉ lệ hủy hành động tương tác để tạo cảm giác lag click
            if (random.nextBoolean()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (cheatViolations.getOrDefault(player.getUniqueId(), 0) > 10) {
            // Hủy việc phá block (Ghost blocks)
            if (random.nextInt(10) < 4) {
                event.setCancelled(true);
                player.sendMessage("§7Block này có vẻ cứng hơn bình thường...");
            }
        }
    }
}
