package me.my;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;

import java.util.*;

public class Main extends JavaPlugin implements Listener, TabExecutor {

    private static final String OWNER = "Mr_Boouss";

    // /enable er age hide thakbe emon command gulo
    private static final List<String> SECRET = List.of(
            "myheavycore", "myeffort", "myplayer", "food", "hide"
    );

    // Floodgate prefix (default ".") soriye real naam ber kore. Java naame prefix thake na.
    private static String baseName(String n) {
        if (!n.isEmpty() && !Character.isLetterOrDigit(n.charAt(0)) && n.charAt(0) != '_') {
            return n.substring(1);
        }
        return n;
    }

    // Sudhu Java account Mr_Boouss owner (Bedrock .Mr_Boouss owner na)
    private boolean isOwner(Player p) {
        return p.getName().equals(OWNER);
    }

    private final Set<UUID> unlocked = new HashSet<>();
    private final Set<UUID> heavyActive = new HashSet<>();

    // ---------- Ominous Vault: mode ON thakle 1 Heavy Core + Wind Burst book extra ----------
    @EventHandler
    public void onVault(PlayerInteractEvent e) {
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        if (!heavyActive.contains(p.getUniqueId())) return;
        if (e.getClickedBlock() == null || e.getClickedBlock().getType() != Material.VAULT) return;
        if (!(e.getClickedBlock().getBlockData() instanceof org.bukkit.block.data.type.Vault vd) || !vd.isOminous()) return;
        if (p.getInventory().getItemInMainHand().getType() != Material.OMINOUS_TRIAL_KEY) return;

        int before = countKeys(p);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!p.isOnline() || countKeys(p) >= before) return; // key use hoyni
            give(p, new ItemStack(Material.HEAVY_CORE, 1));
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta m = (EnchantmentStorageMeta) book.getItemMeta();
            m.addStoredEnchant(Enchantment.WIND_BURST, 2, true);
            book.setItemMeta(m);
            give(p, book);
            p.sendMessage("§aHeavy Core x1 + Wind Burst II book peyecho! Sathe vault er random loot-o asbe.");
        }, 2L);
    }

    private int countKeys(Player p) {
        int c = 0;
        for (ItemStack i : p.getInventory().getContents())
            if (i != null && i.getType() == Material.OMINOUS_TRIAL_KEY) c += i.getAmount();
        return c;
    }

    // ---------- Spear / Lunge: hunger kombe na (SOBAR jonno) ----------
    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.getFoodLevel() >= p.getFoodLevel()) return; // sudhu hunger kombar somoy
        if (p.getInventory().getItemInMainHand().getType().name().endsWith("_SPEAR")
                || p.getInventory().getItemInOffHand().getType().name().endsWith("_SPEAR")) {
            e.setCancelled(true);
        }
    }

    // ---------- Secret commands: /enable na dile suggestion-e dekhabe na ----------
    @EventHandler
    public void onCmdList(PlayerCommandSendEvent e) {
        e.getCommands().remove("enable");
        e.getCommands().remove("myplugin:enable");
        if (!isOwner(e.getPlayer())) {
            for (String c : SECRET) {
                e.getCommands().remove(c);
                e.getCommands().remove("myplugin:" + c);
            }
            return;
        }
        if (!unlocked.contains(e.getPlayer().getUniqueId())) {
            for (String s : SECRET) {
                e.getCommands().remove(s);
                e.getCommands().remove("myplugin:" + s);
            }
        }
    }

    // ---------- /grim off , /grim on  (GrimAC exempt) ----------
    private final Map<UUID, org.bukkit.permissions.PermissionAttachment> grimOff = new HashMap<>();

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGrimCmd(PlayerCommandPreprocessEvent e) {
        String[] parts = e.getMessage().trim().split("\\s+");
        if (parts.length != 2 || !parts[0].equalsIgnoreCase("/grim")) return;
        String sub = parts[1].toLowerCase();
        if (!sub.equals("off") && !sub.equals("on")) return;
        Player p = e.getPlayer();
        if (!isOwner(p)) return;
        if (!unlocked.contains(p.getUniqueId())) return; // /enable na dile Grim nijer moto handle korbe
        e.setCancelled(true);

        org.bukkit.permissions.PermissionAttachment old = grimOff.remove(p.getUniqueId());
        if (old != null) p.removeAttachment(old);
        if (sub.equals("off")) {
            var att = p.addAttachment(this);
            att.setPermission("grim.exempt", true);
            grimOff.put(p.getUniqueId(), att);
            p.sendMessage("§aGrim OFF (tomar jonno).");
        } else {
            p.sendMessage("§cGrim ON.");
        }
        p.recalculatePermissions();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        unlocked.remove(e.getPlayer().getUniqueId());
        grimOff.remove(e.getPlayer().getUniqueId());
    }

    private void refresh(Player p) { p.updateCommands(); }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player p)) { s.sendMessage("Player only."); return true; }
        if (!isOwner(p)) { p.sendMessage("§cUnknown or incomplete command."); return true; }
        String n = cmd.getName().toLowerCase();

        if (n.equals("enable")) {
            if (unlocked.add(p.getUniqueId())) {
                p.sendMessage("§aUnlocked! Commands: /myheavycore, /myeffort, /myplayer, /food, /hide, /grim off");
            } else {
                unlocked.remove(p.getUniqueId());
                p.sendMessage("§cCommands hidden again.");
            }
            refresh(p);
            return true;
        }

        if (!unlocked.contains(p.getUniqueId())) {
            p.sendMessage("§cUnknown command.");
            return true;
        }

        switch (n) {
            case "myheavycore" -> {
                if (heavyActive.contains(p.getUniqueId())) { p.sendMessage("§cMode ekhon e cholche!"); return true; }
                heavyActive.add(p.getUniqueId());
                p.sendMessage("§5Heavy Core mode ON! §72 second er moddhe Ominous Vault e key daw.");
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (heavyActive.remove(p.getUniqueId()) && p.isOnline()) {
                        p.sendMessage("§c/myheavycore mode OFF hoye gelo.");
                    }
                }, 40L);
            }
            case "myeffort" -> {
                if (a.length < 1) { p.sendMessage("§eUsage: /myeffort <effect> [seconds] [level]"); return true; }
                PotionEffectType t = Registry.EFFECT.get(NamespacedKey.minecraft(a[0].toLowerCase()));
                if (t == null) { p.sendMessage("§cEffect pawa jayni: " + a[0]); return true; }
                int sec = a.length > 1 ? parse(a[1], 60) : 60;
                int lvl = a.length > 2 ? parse(a[2], 1) : 1;
                p.addPotionEffect(new PotionEffect(t, sec * 20, Math.max(0, lvl - 1)));
                p.sendMessage("§aEffect " + a[0] + " (level " + lvl + ", " + sec + "s) peyecho.");
            }
            case "food" -> {
                Material m = Material.COOKED_BEEF;
                if (a.length > 0) {
                    Material f = Material.matchMaterial(a[0]);
                    if (f == null || !f.isEdible()) { p.sendMessage("§cEta khabar na: " + a[0]); return true; }
                    m = f;
                }
                int amt = a.length > 1 ? Math.max(1, Math.min(64, parse(a[1], 64))) : 64;
                give(p, new ItemStack(m, amt));
                p.sendMessage("§a" + m.name().toLowerCase() + " x" + amt + " dilam.");
            }
            case "hide" -> {
                ItemStack it = p.getInventory().getItemInMainHand();
                if (it.getType().isAir() || !it.hasItemMeta() || it.getItemMeta().getEnchants().isEmpty()) {
                    p.sendMessage("§cHate enchanted item nei!");
                    return true;
                }
                if (a.length < 1) { p.sendMessage("§eUsage: /hide <enchant> | /hide reset"); return true; }
                org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
                org.bukkit.NamespacedKey hk = new org.bukkit.NamespacedKey(this, "hidden");
                String cur = meta.getPersistentDataContainer().getOrDefault(hk, org.bukkit.persistence.PersistentDataType.STRING, "");
                Set<String> hidden = new LinkedHashSet<>();
                if (!cur.isEmpty()) hidden.addAll(Arrays.asList(cur.split(",")));
                String name = a[0].toLowerCase();
                if (name.equals("reset")) {
                    hidden.clear();
                } else {
                    Enchantment en = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name));
                    if (en == null || !meta.hasEnchant(en)) { p.sendMessage("§cEi enchant item e nei: " + name); return true; }
                    hidden.add(name);
                }
                rebuildLore(meta, hidden);
                meta.getPersistentDataContainer().set(hk, org.bukkit.persistence.PersistentDataType.STRING, String.join(",", hidden));
                if (hidden.isEmpty()) meta.getPersistentDataContainer().remove(hk);
                it.setItemMeta(meta);
                p.sendMessage(name.equals("reset") ? "§aSob enchant abar dekha jabe." : "§a" + name + " enchant hide hoyeche.");
            }
            case "myplayer" -> {
                if (a.length < 1) { p.sendMessage("§eUsage: /myplayer <name>"); return true; }
                Player t = null;
                String want = baseName(a[0]);
                for (Player o : Bukkit.getOnlinePlayers()) {
                    if (o.getName().equalsIgnoreCase(a[0]) || baseName(o.getName()).equalsIgnoreCase(want)) {
                        t = o;
                        break;
                    }
                }
                if (t == null) { p.sendMessage("§cPlayer online nei."); return true; }
                Location l = t.getLocation();
                p.sendMessage("§b" + t.getName() + " §7-> §fX: " + l.getBlockX() + " Y: " + l.getBlockY()
                        + " Z: " + l.getBlockZ() + " §7(" + l.getWorld().getName() + ")");
            }
        }
        return true;
    }

    private void rebuildLore(org.bukkit.inventory.meta.ItemMeta meta, Set<String> hidden) {
        org.bukkit.NamespacedKey gk = new org.bukkit.NamespacedKey(this, "gen");
        var pdc = meta.getPersistentDataContainer();
        int gen = pdc.getOrDefault(gk, org.bukkit.persistence.PersistentDataType.INTEGER, 0);
        List<net.kyori.adventure.text.Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        for (int i = 0; i < gen && !lore.isEmpty(); i++) lore.remove(0);
        List<net.kyori.adventure.text.Component> add = new ArrayList<>();
        if (hidden.isEmpty()) {
            meta.removeItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
            pdc.remove(gk);
        } else {
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
            meta.getEnchants().forEach((en, lvl) -> {
                if (!hidden.contains(en.getKey().getKey()))
                    add.add(en.displayName(lvl).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            });
            pdc.set(gk, org.bukkit.persistence.PersistentDataType.INTEGER, add.size());
        }
        add.addAll(lore);
        meta.lore(add.isEmpty() ? null : add);
    }

    private void give(Player p, ItemStack i) {
        p.getInventory().addItem(i).values().forEach(x -> p.getWorld().dropItemNaturally(p.getLocation(), x));
    }

    private int parse(String s, int d) { try { return Integer.parseInt(s); } catch (Exception e) { return d; } }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p) || !isOwner(p) || !unlocked.contains(p.getUniqueId())) return List.of();
        String n = c.getName().toLowerCase();
        List<String> out = new ArrayList<>();
        if (n.equals("myeffort") && a.length == 1) {
            Registry.EFFECT.forEach(t -> out.add(t.getKey().getKey()));
        } else if (n.equals("hide") && a.length == 1) {
            out.add("reset");
            p.getInventory().getItemInMainHand().getEnchantments().keySet().forEach(en -> out.add(en.getKey().getKey()));
        } else if (n.equals("food") && a.length == 1) {
            for (Material m : Material.values()) if (m.isItem() && m.isEdible()) out.add(m.name().toLowerCase());
        } else if (n.equals("myplayer") && a.length == 1) {
            Bukkit.getOnlinePlayers().forEach(o -> out.add(o.getName()));
        }
        out.removeIf(x -> !x.toLowerCase().startsWith(a[a.length - 1].toLowerCase()));
        return out;
    }
}
