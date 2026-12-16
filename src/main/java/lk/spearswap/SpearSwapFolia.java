package lk.spearswap;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Folia-safe: every player change runs on that player's own scheduler.
 * Not tested on Storia 26.3 yet, test before using on the live server.
 */
public class SpearSwapFolia extends JavaPlugin implements Listener {

    private NamespacedKey modKey;
    private final Map<UUID, Long> armed = new ConcurrentHashMap<>();
    private final AtomicLong tokenCounter = new AtomicLong();

    private boolean enabled;
    private int freeTicks;
    private double boost;
    private boolean handSwap;
    private boolean lungeOnly;
    private int disarmDelay;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        modKey = new NamespacedKey(this, "free_jab");
        loadSettings();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("SpearSwapFolia enabled.");
    }

    @Override
    public void onDisable() {
        // Remove leftover modifiers from online players (best effort)
        for (Player p : getServer().getOnlinePlayers()) {
            p.getScheduler().run(this, t -> removeModifier(p), null);
        }
        armed.clear();
    }

    private void loadSettings() {
        reloadConfig();
        enabled = getConfig().getBoolean("enabled", true);
        freeTicks = getConfig().getInt("zero-cooldown-ticks", 40);
        boost = getConfig().getDouble("attack-speed-boost", 1000);
        if (boost <= 0) boost = 1000;
        handSwap = getConfig().getBoolean("hand-swap-triggers", false);
        lungeOnly = getConfig().getBoolean("lunge-only", false);
        disarmDelay = Math.max(1, getConfig().getInt("disarm-delay-ticks", 2));
    }

    // ---------- helpers ----------

    private boolean isSpear(ItemStack item) {
        if (item == null) return false;
        Material m = item.getType();
        if (m == Material.AIR || !m.name().endsWith("_SPEAR")) return false;
        if (!lungeOnly) return true;
        Enchantment lunge = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("lunge"));
        return lunge != null && item.getEnchantmentLevel(lunge) > 0;
    }

    private void removeModifier(Player p) {
        AttributeInstance attr = p.getAttribute(Attribute.ATTACK_SPEED);
        if (attr == null) return;
        for (AttributeModifier mod : attr.getModifiers()) {
            if (modKey.equals(mod.getKey())) {
                attr.removeModifier(mod);
            }
        }
    }

    private void arm(Player p) {
        AttributeInstance attr = p.getAttribute(Attribute.ATTACK_SPEED);
        if (attr == null) return;
        removeModifier(p);
        attr.addModifier(new AttributeModifier(
                modKey, boost, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));

        final long token = tokenCounter.incrementAndGet();
        armed.put(p.getUniqueId(), token);

        if (freeTicks > 0) {
            // expire if not used
            p.getScheduler().runDelayed(this, t -> {
                Long cur = armed.get(p.getUniqueId());
                if (cur != null && cur == token) disarm(p);
            }, null, freeTicks);
        }
    }

    private void disarm(Player p) {
        armed.remove(p.getUniqueId());
        removeModifier(p);
    }

    // ---------- events ----------

    @EventHandler
    public void onHeld(PlayerItemHeldEvent e) {
        if (!enabled) return;
        Player p = e.getPlayer();
        ItemStack now = p.getInventory().getItem(e.getNewSlot());
        if (isSpear(now)) {
            arm(p);
        } else if (armed.containsKey(p.getUniqueId())) {
            disarm(p);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        if (!enabled || !handSwap) return;
        Player p = e.getPlayer();
        // after the swap, the spear is in the main hand
        if (isSpear(e.getOffHandItem())) {
            arm(p);
        } else if (armed.containsKey(p.getUniqueId())) {
            disarm(p);
        }
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        if (!armed.containsKey(p.getUniqueId())) return;
        // Remove after a short delay so the jab itself is not affected
        final Long token = armed.get(p.getUniqueId());
        p.getScheduler().runDelayed(this, t -> {
            Long cur = armed.get(p.getUniqueId());
            if (cur != null && cur.equals(token)) disarm(p);
        }, null, disarmDelay);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        p.getScheduler().run(this, t -> removeModifier(p), null); // clean leftovers
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        armed.remove(p.getUniqueId());
        removeModifier(p);
    }

    // ---------- command ----------

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("toggle")) {
            enabled = !enabled;
            s.sendMessage("SpearSwapFolia is now " + (enabled ? "ON" : "OFF"));
            if (!enabled) {
                for (Player p : getServer().getOnlinePlayers()) {
                    p.getScheduler().run(this, t -> disarm(p), null);
                }
            }
            return true;
        }
        if (a[0].equalsIgnoreCase("reload")) {
            loadSettings();
            s.sendMessage("SpearSwapFolia config reloaded.");
            return true;
        }
        return false;
    }
}
