import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.plugin.java.JavaPlugin;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KaosAC extends JavaPlugin implements Listener {
    private final Map<UUID, Integer> clicks = new HashMap<>();
    private final Map<UUID, Integer> streak = new HashMap<>();
    private final Map<UUID, Long> lastReport = new HashMap<>();
    private int seconds = 0;

    @Override
    public void onEnable() {
        getConfig().addDefault("acik", true);
        getConfig().options().copyDefaults(true);
        saveConfig();
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::everySecond, 20L, 20L);
    }

    private boolean active() {
        return getConfig().getBoolean("acik");
    }

    private void alert(String text) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isOp()) p.sendMessage("§4§lKaosAC §8» §f" + text);
        }
        getLogger().info(text);
    }

    private void everySecond() {
        if (!active()) {
            clicks.clear();
            streak.clear();
            seconds = 0;
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            int cps = clicks.getOrDefault(id, 0);
            if (cps > 20) {
                int s = streak.merge(id, 1, Integer::sum);
                if (s >= 3) {
                    alert(p.getName() + " şüpheli tıklama: " + cps + " CPS");
                    streak.remove(id);
                }
            } else {
                streak.remove(id);
            }
        }
        clicks.clear();

        seconds++;
        if (seconds == 110) {
            Bukkit.broadcastMessage("Yerdeki eşyalar 10 saniye sonra silinecek.");
        }
        if (seconds >= 120) {
            seconds = 0;
            Bukkit.getWorlds().forEach(w -> w.getEntitiesByClass(Item.class).forEach(Entity::remove));
        }
    }

    @EventHandler
    public void onSwing(PlayerInteractEvent e) {
        if (e.getAction() == Action.LEFT_CLICK_AIR) {
            clicks.merge(e.getPlayer().getUniqueId(), 1, Integer::sum);
        }
    }

    @EventHandler
    public void onAttack(PrePlayerAttackEntityEvent e) {
        clicks.merge(e.getPlayer().getUniqueId(), 1, Integer::sum);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (!active()) return;
        CreatureSpawnEvent.SpawnReason r = e.getSpawnReason();
        if (r != CreatureSpawnEvent.SpawnReason.NATURAL
                && r != CreatureSpawnEvent.SpawnReason.SPAWNER
                && r != CreatureSpawnEvent.SpawnReason.BREEDING) return;
        int count = 0;
        for (Entity en : e.getLocation().getChunk().getEntities()) {
            if (en instanceof LivingEntity && !(en instanceof Player)) count++;
        }
        if (count >= 50) e.setCancelled(true);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("kaosac")) {
            if (args.length == 1 && (args[0].equalsIgnoreCase("ac") || args[0].equalsIgnoreCase("kapat"))) {
                getConfig().set("acik", args[0].equalsIgnoreCase("ac"));
                saveConfig();
            }
            sender.sendMessage("§4§lKaosAC §8» " + (active() ? "§aaçık" : "§ckapalı") + " §7(/kaosac ac|kapat)");
            return true;
        }
        if (!(sender instanceof Player p)) return true;
        if (args.length < 2) {
            p.sendMessage("§7/sikayet <oyuncu> <sebep>");
            return true;
        }
        long now = System.currentTimeMillis();
        if (now - lastReport.getOrDefault(p.getUniqueId(), 0L) < 60000) {
            p.sendMessage("§cBiraz bekle.");
            return true;
        }
        lastReport.put(p.getUniqueId(), now);
        alert(p.getName() + " şikayet etti: " + String.join(" ", args));
        p.sendMessage("§aŞikayetin iletildi.");
        return true;
    }
}
