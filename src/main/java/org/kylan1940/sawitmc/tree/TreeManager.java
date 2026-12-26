package org.kylan1940.sawitmc.tree;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.kylan1940.sawitmc.SawitMC;
import org.kylan1940.sawitmc.item.SawitItems;
import org.kylan1940.sawitmc.message.MessageUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/*
 * Satu pohon = 1 Interaction (hitbox + data) + beberapa ItemDisplay (batang, pelepah, buah).
 * Data disimpan di entity, jadi ikut tersimpan bersama chunk.
 */
public final class TreeManager {

    private final SawitMC plugin;
    private final SawitItems items;
    private final NamespacedKey stageKey;
    private final NamespacedKey ageKey;
    private final NamespacedKey displayKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey ownerIdKey;
    private final NamespacedKey labelKey;
    private final NamespacedKey fastKey;
    private final NamespacedKey partKey;
    private final NamespacedKey lookKey;
    private Predicate<Location> fastLand = location -> false;
    private final Set<UUID> loaded = new HashSet<>();

    public TreeManager(SawitMC plugin, SawitItems items) {
        this.plugin = plugin;
        this.items = items;
        this.stageKey = new NamespacedKey(plugin, "stage");
        this.ageKey = new NamespacedKey(plugin, "age");
        this.displayKey = new NamespacedKey(plugin, "display");
        this.ownerKey = new NamespacedKey(plugin, "owner");
        this.ownerIdKey = new NamespacedKey(plugin, "owner_id");
        this.labelKey = new NamespacedKey(plugin, "label");
        this.fastKey = new NamespacedKey(plugin, "fast");
        this.partKey = new NamespacedKey(plugin, "part_of");
        this.lookKey = new NamespacedKey(plugin, "look");
    }

    /* lokasi yang membuat bibit tumbuh 2x lebih cepat */
    public void setFastLand(Predicate<Location> fastLand) {
        this.fastLand = fastLand;
    }

    private int rate(Entity tree) {
        return tree.getPersistentDataContainer().has(fastKey, PersistentDataType.BYTE) ? 2 : 1;
    }

    public void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Interaction entity : world.getEntitiesByClass(Interaction.class)) {
                track(entity);
            }
        }
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public boolean isTree(Entity entity) {
        return entity instanceof Interaction
                && entity.getPersistentDataContainer().has(stageKey, PersistentDataType.INTEGER);
    }

    public void track(Entity entity) {
        if (isTree(entity)) {
            loaded.add(entity.getUniqueId());
            /* tunda 1 tick: tunggu semua bagian pohon di chunk ini selesai dimuat */
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (entity.isValid()) {
                    refresh(entity);
                }
            });
        }
    }

    /* Dipakai setelah /sawit reload, supaya ukuran baru langsung terpakai */
    public void refreshAll() {
        for (UUID id : new HashSet<>(loaded)) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null && entity.isValid()) {
                refresh(entity);
            }
        }
    }

    public List<Interaction> matureTrees() {
        List<Interaction> result = new ArrayList<>();
        for (UUID id : loaded) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null && entity.isValid() && stageOf(entity).isLast()) {
                result.add((Interaction) entity);
            }
        }
        return result;
    }

    public int loadedCount() {
        return loaded.size();
    }

    public void plant(Block space, Player owner) {
        Location base = space.getLocation().add(0.5, 0, 0.5);
        World world = space.getWorld();

        Interaction hitbox = world.spawn(base, Interaction.class, i -> {
            i.setPersistent(true);
            PersistentDataContainer data = i.getPersistentDataContainer();
            data.set(stageKey, PersistentDataType.INTEGER, 0);
            data.set(ageKey, PersistentDataType.INTEGER, 0);
            data.set(ownerKey, PersistentDataType.STRING, owner.getName());
            if (fastLand.test(base)) {
                data.set(fastKey, PersistentDataType.BYTE, (byte) 1);
            }
            data.set(ownerIdKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        });

        loaded.add(hitbox.getUniqueId());
        refresh(hitbox);
        world.playSound(base, Sound.ITEM_CROP_PLANT, 1f, 1f);
    }

    /* false = pohon ini dikunci dan bukan punya player ini */
    public boolean canUse(Player player, Entity tree) {
        if (!plugin.getConfig().getBoolean("protect-owner") || player.hasPermission("sawitmc.bypass.protect")) {
            return true;
        }
        String owner = tree.getPersistentDataContainer().get(ownerIdKey, PersistentDataType.STRING);
        return owner == null || owner.equals(player.getUniqueId().toString());
    }

    public String ownerName(Entity tree) {
        return tree.getPersistentDataContainer().getOrDefault(ownerKey, PersistentDataType.STRING, "?");
    }

    public TreeStage stageOf(Entity tree) {
        int index = tree.getPersistentDataContainer().getOrDefault(stageKey, PersistentDataType.INTEGER, 0);
        return TreeStage.values()[Math.max(0, Math.min(index, TreeStage.values().length - 1))];
    }

    public int secondsLeft(Entity tree) {
        int age = tree.getPersistentDataContainer().getOrDefault(ageKey, PersistentDataType.INTEGER, 0);
        return (Math.max(duration(stageOf(tree)) - age, 0) + rate(tree) - 1) / rate(tree);
    }

    public boolean grow(Interaction tree) {
        TreeStage stage = stageOf(tree);
        if (stage.isLast()) {
            if (isFruitReady(tree)) {
                return false;
            }
            tree.getPersistentDataContainer().set(ageKey, PersistentDataType.INTEGER, fruitDuration());
            refresh(tree);
            return true;
        }

        TreeStage next = TreeStage.values()[stage.ordinal() + 1];
        tree.getPersistentDataContainer().set(stageKey, PersistentDataType.INTEGER, next.ordinal());
        tree.getPersistentDataContainer().set(ageKey, PersistentDataType.INTEGER, 0);

        refresh(tree);
        return true;
    }

    public boolean isFruitReady(Entity tree) {
        return stageOf(tree).isLast()
                && tree.getPersistentDataContainer().getOrDefault(ageKey, PersistentDataType.INTEGER, 0) >= fruitDuration();
    }

    public int fruitSecondsLeft(Entity tree) {
        int age = tree.getPersistentDataContainer().getOrDefault(ageKey, PersistentDataType.INTEGER, 0);
        return Math.max(fruitDuration() - age, 0);
    }

    /* Ambil buahnya, pohon mulai berbuah lagi dari nol */
    public void harvest(Interaction tree) {
        tree.getPersistentDataContainer().set(ageKey, PersistentDataType.INTEGER, 0);
        refresh(tree);
    }

    private int fruitDuration() {
        return Math.max(plugin.getConfig().getInt("growth.buah", 120), 1);
    }

    private void refresh(Entity tree) {
        applyLook((Interaction) tree);
        updateLabel((Interaction) tree);
    }

    public void remove(Interaction tree) {
        partsOf(tree).forEach(Entity::remove);
        removeOldDisplay(tree);
        TextDisplay label = labelOf(tree);
        if (label != null) {
            label.remove();
        }
        loaded.remove(tree.getUniqueId());
        tree.remove();
    }

    /* Pohon yang pangkalnya ada di blok ini, atau null */
    public Interaction treeAt(Block block) {
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        for (Entity entity : block.getWorld().getNearbyEntities(center, 0.4, 0.6, 0.4)) {
            if (isTree(entity) && entity.getLocation().getBlock().equals(block)) {
                return (Interaction) entity;
            }
        }
        return null;
    }

    private void tick() {
        for (UUID id : new HashSet<>(loaded)) {
            Entity entity = Bukkit.getEntity(id);
            if (entity == null || !entity.isValid()) {
                loaded.remove(id);
                continue;
            }

            Interaction tree = (Interaction) entity;
            advance(tree);
            updateLabel(tree);
        }
    }

    private void advance(Interaction tree) {
        TreeStage stage = stageOf(tree);
        if (stage.isLast()) {
            if (!isFruitReady(tree)) {
                PersistentDataContainer fruit = tree.getPersistentDataContainer();
                fruit.set(ageKey, PersistentDataType.INTEGER,
                        fruit.getOrDefault(ageKey, PersistentDataType.INTEGER, 0) + 1);
                if (isFruitReady(tree)) {
                    refresh(tree);
                }
            }
            return;
        }

        PersistentDataContainer data = tree.getPersistentDataContainer();
        int age = data.getOrDefault(ageKey, PersistentDataType.INTEGER, 0) + rate(tree);

        if (age >= duration(stage)) {
            grow(tree);
        } else {
            data.set(ageKey, PersistentDataType.INTEGER, age);
        }
    }

    private int duration(TreeStage stage) {
        return Math.max(plugin.getConfig().getInt("growth." + stage.name().toLowerCase(java.util.Locale.ROOT), 60), 1);
    }

    private void updateLabel(Interaction tree) {
        TextDisplay label = labelOf(tree);
        if (!plugin.getConfig().getBoolean("hologram.enabled")) {
            if (label != null) {
                label.remove();
            }
            return;
        }

        TreeStage stage = stageOf(tree);
        float size = modelScale();
        Location location = tree.getLocation().add(0, stage.labelHeight * size, 0);

        if (label == null) {
            label = tree.getWorld().spawn(location, TextDisplay.class, text -> {
                text.setPersistent(true);
                text.setBillboard(Display.Billboard.CENTER);
            });
            tree.getPersistentDataContainer().set(labelKey, PersistentDataType.STRING, label.getUniqueId().toString());
        } else if (Math.abs(label.getLocation().getY() - location.getY()) > 0.01) {
            label.teleport(location);
        }

        label.setTransformation(new Transformation(
                new Vector3f(0f, 0f, stage.labelForward * size),
                new Quaternionf(),
                new Vector3f(1f, 1f, 1f),
                new Quaternionf()));
        label.setText(labelText(tree, stage));
    }

    private String labelText(Interaction tree, TreeStage stage) {
        String path;
        int seconds = 0;
        if (!stage.isLast()) {
            path = "hologram.growing";
            seconds = secondsLeft(tree);
        } else if (isFruitReady(tree)) {
            path = "hologram.ready";
        } else {
            path = "hologram.fruiting";
            seconds = fruitSecondsLeft(tree);
        }

        String owner = tree.getPersistentDataContainer().getOrDefault(ownerKey, PersistentDataType.STRING, "?");
        String next = stage.isLast() ? "" : TreeStage.values()[stage.ordinal() + 1].label;
        String time = seconds >= 60 ? (seconds / 60) + "m " + (seconds % 60) + "d" : seconds + "d";

        return MessageUtil.format(String.join("\n", plugin.getConfig().getStringList(path))
                .replace("%owner%", owner)
                .replace("%stage%", stage.label)
                .replace("%next%", next)
                .replace("%time%", time));
    }

    private TextDisplay labelOf(Entity tree) {
        String id = tree.getPersistentDataContainer().get(labelKey, PersistentDataType.STRING);
        if (id == null) {
            return null;
        }
        Entity entity = Bukkit.getEntity(UUID.fromString(id));
        return entity instanceof TextDisplay ? (TextDisplay) entity : null;
    }

    private float modelScale() {
        return (float) Math.max(0.4, Math.min(plugin.getConfig().getDouble("tree-model.scale"), 2.0));
    }

    private float viewRange() {
        return (float) Math.max(0.2, Math.min(plugin.getConfig().getDouble("tree-model.view-range"), 4.0));
    }

    /* Semua bagian model milik pohon ini. Posisinya sama persis dengan hitbox */
    private List<ItemDisplay> partsOf(Entity tree) {
        String id = tree.getUniqueId().toString();
        List<ItemDisplay> parts = new ArrayList<>();
        for (Entity entity : tree.getWorld().getNearbyEntities(tree.getLocation(), 0.3, 0.3, 0.3)) {
            if (entity instanceof ItemDisplay display
                    && id.equals(display.getPersistentDataContainer().get(partKey, PersistentDataType.STRING))) {
                parts.add(display);
            }
        }
        return parts;
    }

    /* Pohon dari versi lama cuma punya 1 ItemDisplay, buang supaya diganti model baru */
    private void removeOldDisplay(Entity tree) {
        String id = tree.getPersistentDataContainer().get(displayKey, PersistentDataType.STRING);
        if (id == null) {
            return;
        }
        Entity old = Bukkit.getEntity(UUID.fromString(id));
        if (old != null) {
            old.remove();
            tree.getPersistentDataContainer().remove(displayKey);
        }
    }

    /* Samakan hitbox dan model dengan fase pohon */
    private void applyLook(Interaction tree) {
        TreeStage stage = stageOf(tree);
        float size = modelScale();
        float range = viewRange();
        tree.setInteractionWidth(stage.width * size);
        tree.setInteractionHeight(stage.height * size);
        removeOldDisplay(tree);

        List<TreeLook.Part> look = TreeLook.of(stage, isFruitReady(tree));
        List<ItemDisplay> current = partsOf(tree);
        String signature = look.hashCode() + ":" + size + ":" + range;
        if (current.size() == look.size()
                && signature.equals(tree.getPersistentDataContainer().get(lookKey, PersistentDataType.STRING))) {
            return;
        }

        while (current.size() > look.size()) {
            current.remove(current.size() - 1).remove();
        }

        /* tiap pohon diputar beda-beda biar kebunnya tidak seperti fotokopi */
        float turn = Math.floorMod(tree.getUniqueId().hashCode(), 360);
        for (int i = 0; i < look.size(); i++) {
            TreeLook.Part part = look.get(i);
            if (i < current.size()) {
                shape(current.get(i), part, turn, size, range);
            } else {
                tree.getWorld().spawn(tree.getLocation(), ItemDisplay.class, display -> {
                    display.setPersistent(true);
                    display.getPersistentDataContainer()
                            .set(partKey, PersistentDataType.STRING, tree.getUniqueId().toString());
                    shape(display, part, turn, size, range);
                });
            }
        }
        tree.getPersistentDataContainer().set(lookKey, PersistentDataType.STRING, signature);
    }

    private void shape(ItemDisplay display, TreeLook.Part part, float turn, float size, float range) {
        display.setItemStack(items.part(part.model()));
        display.setViewRange(range);
        float scale = part.scale() * size;
        display.setTransformation(new Transformation(
                new Vector3f(0f, part.y() * size, 0f),
                new Quaternionf().rotationY((float) Math.toRadians(turn + part.yaw())),
                new Vector3f(scale, scale, scale),
                new Quaternionf()));
    }
}
