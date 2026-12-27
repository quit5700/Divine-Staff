package cn.quit5700.divinestaff;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import net.minecraft.world.item.Items;

import net.minecraft.core.component.DataComponents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

public final class PetLocator extends Item {
    private static final Gson GSON = new Gson();
    private static final Map<MinecraftServer, Store> STORES = new WeakHashMap<>();
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("divine_staff/pet_locator");

    PetLocator(Properties settings) { super(settings); }

    static Component tr(String key, Object... args) {
        return Component.translatable("locator.divine_staff." + key, args);
    }

    static void initialize() {
        LocatorNetwork.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Store active = STORES.get(server);
            if (active != null) active.finishSearches(server);
            if (server.getTickCount() % 100 != 0 || server.getPlayerList().getPlayers().isEmpty()) return;
            Store store = store(server);
            if (!store.ready) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) store.observeNearby(player);
            store.trackLoaded(server);
            store.saveIfDirty();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Store store = STORES.remove(server);
            if (store != null) store.saveIfDirty();
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) ->
                player.getItemInHand(hand).is(DivineStaffMod.PET_LOCATOR) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !player.getMainHandItem().is(DivineStaffMod.PET_LOCATOR));
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (!player.getItemInHand(hand).is(DivineStaffMod.PET_LOCATOR)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()
                    && target instanceof LivingEntity living) {
                Store store = store(world(serverPlayer).getServer());
                message(serverPlayer, store.register(serverPlayer, living));
            }
            // SUCCESS makes Fabric send the client's interaction packet and bypass vanilla damage.
            return InteractionResult.SUCCESS;
        });
    }

    public static void onDeath(LivingEntity animal) {
        if (animal.level() instanceof ServerLevel level) {
            Store store = store(level.getServer());
            store.removeDead(animal.getUUID());
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()) open(serverPlayer);
        return InteractionResult.SUCCESS;
    }

    private static void open(ServerPlayer player) {
        Store store = store(world(player).getServer());
        if (!store.ready) {
            message(player, "storage");
            return;
        }
        if (!LocatorNetwork.canSend(player)) {
            message(player, "client_update");
            return;
        }
        store.observeNearby(player);
        sendRows(player, store, true);
    }

    static void act(ServerPlayer player, LocatorNetwork.Action action) {
        if (!holding(player) || player.isSpectator() || !LocatorNetwork.canSend(player)) return;
        Store store = store(world(player).getServer());
        String result = store.move(player, action.animal(), action.recall());
        message(player, result);
        if (result.equals("arrived") || result.equals("recalled")) closeList(player);
        else if (result.equals("gone")) sendRows(player, store, false);
    }

    private static void closeList(ServerPlayer player) {
        if (LocatorNetwork.canSend(player)) LocatorNetwork.send(player,
                new LocatorNetwork.Snapshot(true, true, false, true, List.of()));
    }

    private static void sendRows(ServerPlayer player, Store store, boolean open) {
        if (!LocatorNetwork.canSend(player)) return;
        var entries = store.forPlayer(player);
        MinecraftServer server = world(player).getServer();
        int offset = 0;
        do {
            int end = Math.min(entries.size(), offset + LocatorNetwork.BATCH_SIZE);
            List<LocatorNetwork.Row> rows = new ArrayList<>(end - offset);
            for (Entry entry : entries.subList(offset, end)) {
                rows.add(new LocatorNetwork.Row(entry.animal(), entry.type(), entry.customName(), entry.dimension(),
                        entry.x(), entry.y(), entry.z(), resolve(server, entry.animal()) == null));
            }
            LocatorNetwork.send(player, new LocatorNetwork.Snapshot(offset == 0, end == entries.size(),
                    open, false, rows));
            offset = end;
        } while (offset < entries.size());
    }

    private static Store store(MinecraftServer server) {
        return STORES.computeIfAbsent(server, s ->
                new Store(s.getWorldPath(LevelResource.ROOT).resolve("data/divine_staff/pet_locator.json")));
    }

    private static ServerLevel world(Entity entity) { return (ServerLevel) entity.level(); }
    private static String dimension(ServerLevel level) { return level.dimension().identifier().toString(); }
    private static String type(LivingEntity animal) { return BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).toString(); }

    private static boolean manualMount(LivingEntity animal) {
        String type = type(animal);
        return switch (type) {
            case "minecraft:pig", "minecraft:strider", "minecraft:camel", "minecraft:camel_husk",
                    "minecraft:skeleton_horse", "minecraft:happy_ghast" -> true;
            default -> false;
        };
    }

    private static boolean saddled(LivingEntity animal) {
        String kind = type(animal);
        if (kind.equals("minecraft:happy_ghast")) {
            var item = animal.getItemBySlot(EquipmentSlot.BODY);
            return !item.isEmpty() && BuiltInRegistries.ITEM.getKey(item.getItem()).toString().endsWith("_harness");
        }
        if (kind.equals("minecraft:camel") || kind.equals("minecraft:camel_husk")
                || kind.equals("minecraft:skeleton_horse")) return !animal.isBaby();

        return animal.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE);
    }

    private static UUID tameOwner(LivingEntity animal) {
        if (animal instanceof OwnableEntity tame && tame.getOwnerReference() != null)
            return tame.getOwnerReference().getUUID();
        return null;
    }

    private static void message(ServerPlayer player, String key) { player.sendSystemMessage(tr(key)); }

    record Entry(UUID animal, UUID owner, boolean manual, String type, String customName,
                 String dimension, int x, int y, int z, Set<UUID> viewers, boolean dead) {
        static Entry of(LivingEntity animal, UUID owner, boolean manual, Set<UUID> viewers) {
            BlockPos pos = animal.blockPosition();
            return new Entry(animal.getUUID(), owner, manual, PetLocator.type(animal),
                    animal.hasCustomName() ? animal.getName().getString() : null,
                    PetLocator.dimension(world(animal)), pos.getX(), pos.getY(), pos.getZ(), Set.copyOf(viewers), false);
        }

        Set<UUID> registrations() {
            return viewers == null ? Set.of(owner) : viewers;
        }
        boolean visibleTo(UUID player) {
            return manual ? registrations().contains(player) : owner.equals(player);
        }
        Entry markDead() {
            return new Entry(animal, owner, manual, type, customName, dimension, x, y, z, registrations(), true);
        }
        Component name() {
            if (customName != null) return Component.literal(customName);
            return Component.translatable("entity." + type.replace(':', '.'));
        }
    }

    static final class Store {
        private static final int SEARCH_TICKS = 65;
        private final Path file;
        private final Map<UUID, Entry> entries = new HashMap<>();
        private boolean ready = true;
        private boolean dirty;
        private record Search(UUID animal, boolean recall, int deadline, boolean landing) {}
        private final Map<UUID, Search> searches = new HashMap<>();
        private final Map<UUID, Integer> lastSearch = new HashMap<>();

        void removeDead(UUID id) {
            Entry old = entries.get(id);
            if (old == null || old.dead()) return;
            entries.put(id, old.markDead());
            dirty = true;
            saveIfDirty();
        }

        private void finishSearches(MinecraftServer server) {
            if (searches.isEmpty()) return;
            var iterator = searches.entrySet().iterator();
            while (iterator.hasNext()) {
                var request = iterator.next();
                Search search = request.getValue();
                ServerPlayer player = server.getPlayerList().getPlayer(request.getKey());
                if (player == null || !holding(player)) {
                    iterator.remove();
                    continue;
                }
                int now = server.getTickCount();
                Entry entry = entries.get(search.animal());
                LivingEntity animal = resolve(server, search.animal());
                boolean valid = entry != null && !entry.dead() && entry.visibleTo(player.getUUID());
                if (valid && animal == null && now < search.deadline()) continue;
                if (valid && animal != null && now < search.deadline() && now % 5 != 0) continue;
                String result = move(player, search.animal(), search.recall(), false);
                if (result.equals("landing_wait")) {
                    if (!search.landing() && animal != null) {
                        Entity anchor = search.recall() ? player : animal;
                        loadArea(world(anchor), anchor.blockPosition());
                        request.setValue(new Search(search.animal(), search.recall(), now + SEARCH_TICKS, true));
                        message(player, "landing_wait");
                        continue;
                    }
                    if (now < search.deadline()) continue;
                    result = "landing_unloaded";
                }
                iterator.remove();
                message(player, result);
                if (result.equals("arrived") || result.equals("recalled")) closeList(player);
                else if (result.equals("gone")) sendRows(player, this, false);
            }
        }

        Store(Path file) {
            this.file = file;
            if (!Files.exists(file)) return;
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                List<Entry> data = GSON.fromJson(reader, new TypeToken<List<Entry>>() {}.getType());
                if (data == null) throw new IOException("Missing locator entries");
                for (Entry entry : data) {
                    if (entry == null || entry.animal() == null || entry.owner() == null
                            || entry.dimension() == null || entry.type() == null
                            || entries.putIfAbsent(entry.animal(), entry) != null)
                        throw new IOException("Invalid locator entry");
                }
            } catch (IOException | RuntimeException ex) {
                ready = false;
                entries.clear();
                LOGGER.error("Cannot read pet locator records from {}", file, ex);
            }
        }

        boolean saveIfDirty() {
            if (!ready) return false;
            if (!dirty) return true;
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(temp, GSON.toJson(entries.values()), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
                dirty = false;
                return true;
            } catch (IOException ex) {
                LOGGER.error("Cannot save pet locator records to {}", file, ex);
                return false;
            }
        }

        private void observe(LivingEntity animal, UUID owner, boolean manual) {
            Entry old = entries.get(animal.getUUID());
            if (old != null && old.dead()) return;
            Set<UUID> viewers = manual && old != null && old.manual() ? old.registrations() : Set.of(owner);
            Entry entry = Entry.of(animal, owner, manual, viewers);
            if (!entry.equals(entries.put(entry.animal(), entry))) dirty = true;
        }

        void observeNearby(ServerPlayer player) {
            UUID owner = player.getUUID();
            for (LivingEntity animal : world(player).getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(48), e -> owner.equals(tameOwner(e)))) {
                if (animal.isAlive()) observe(animal, owner, false);
            }
        }

        void trackLoaded(MinecraftServer server) {
            for (Entry entry : List.copyOf(entries.values())) {
                if (entry.dead()) continue;
                LivingEntity animal = resolve(server, entry.animal());
                if (animal == null) continue;
                UUID nativeOwner = tameOwner(animal);
                UUID owner = nativeOwner != null ? nativeOwner : entry.manual() ? entry.owner() : null;
                if (owner != null && (!entry.manual() || manualMount(animal))) observe(animal, owner, nativeOwner == null);
                else {
                    entries.remove(entry.animal());
                    dirty = true;
                }
            }
        }

        String register(ServerPlayer player, LivingEntity animal) {
            if (!ready) return "storage";
            if (!animal.isAlive() || player.distanceToSqr(animal) > 64) return "unavailable";
            UUID owner = player.getUUID();
            Entry old = entries.get(animal.getUUID());
            UUID nativeOwner = tameOwner(animal);
            boolean manual = nativeOwner == null;
            if (manual) {
                if (!manualMount(animal)) return "no_owner";
                if (!saddled(animal)) return "needs_saddle";
            } else if (!owner.equals(nativeOwner)) return "no_owner";
            if (old != null && old.dead()) return "gone";
            Set<UUID> viewers = new java.util.HashSet<>();
            if (manual && old != null && old.manual()) viewers.addAll(old.registrations());
            viewers.add(owner);
            Entry updated = Entry.of(animal, owner, manual, viewers);
            entries.put(updated.animal(), updated);
            dirty = true;
            if (saveIfDirty()) {
                if (animal instanceof Mob mob) mob.setPersistenceRequired();
                return "registered";
            }
            if (old == null) entries.remove(animal.getUUID());
            else entries.put(old.animal(), old);
            return "storage";
        }

        List<Entry> forPlayer(ServerPlayer player) {
            return entries.values().stream().filter(e -> !e.dead() && e.visibleTo(player.getUUID()))
                    .sorted(Comparator.comparing(Entry::type).thenComparing(Entry::animal))
                    .collect(Collectors.toList());
        }

        String move(ServerPlayer player, UUID id, boolean recall) {
            Search waiting = searches.get(player.getUUID());
            if (waiting != null) return waiting.landing() ? "landing_wait" : "searching";
            return move(player, id, recall, true);
        }

        private String move(ServerPlayer player, UUID id, boolean recall, boolean allowSearch) {
            Entry entry = entries.get(id);
            if (!ready || entry == null || !entry.visibleTo(player.getUUID())) return "no_owner";
            if (entry.dead()) return "gone";
            MinecraftServer server = world(player).getServer();
            LivingEntity animal = resolve(server, id);
            if (animal == null) {
                if (!allowSearch) return "unavailable";
                int now = server.getTickCount();
                UUID actor = player.getUUID();
                if (searches.containsKey(actor) || searches.size() >= 8
                        || now - lastSearch.getOrDefault(actor, -200) < 100) return "searching";
                for (ServerLevel level : server.getAllLevels()) {
                    if (!dimension(level).equals(entry.dimension())) continue;
                    BlockPos oldPos = new BlockPos(entry.x(), entry.y(), entry.z());
                    if (!level.getWorldBorder().isWithinBounds(oldPos)) return "unavailable";
                    loadArea(level, oldPos);
                    searches.put(actor, new Search(id, recall, now + SEARCH_TICKS, false));
                    lastSearch.put(actor, now);
                    lastSearch.entrySet().removeIf(claim -> now - claim.getValue() > 1200);
                    return "searching";
                }
                return "unavailable";
            }
            UUID nativeOwner = tameOwner(animal);
            if (nativeOwner != null) {
                if (!player.getUUID().equals(nativeOwner)) return "no_owner";
            } else if (!entry.manual() || !manualMount(animal) || !saddled(animal)) return "needs_saddle";
            Entity moving = recall ? animal : player;
            Entity anchor = recall ? player : animal;
            if (moving.isPassenger() || moving.isVehicle() || animal.isPassenger() || animal.isVehicle()) return "riding";
            ServerLevel destination = world(anchor);
            Vec3 spot = safeSpot(destination, moving, anchor.blockPosition(), type(animal), recall);
            if (spot == null) {
                BlockPos center = anchor.blockPosition();
                String failure = LocatorLandingReadiness.failure(center.getX(), center.getZ(),
                        (x, z) -> destination.hasChunkAt(new BlockPos(x << 4, center.getY(), z << 4)));
                if (failure.equals("landing_wait") && allowSearch) {
                    int now = server.getTickCount();
                    UUID actor = player.getUUID();
                    if (searches.size() >= 8 || now - lastSearch.getOrDefault(actor, -200) < 100)
                        return "landing_unloaded";
                    loadArea(destination, center);
                    searches.put(actor, new Search(id, recall, now + SEARCH_TICKS, true));
                    lastSearch.put(actor, now);
                    lastSearch.entrySet().removeIf(claim -> now - claim.getValue() > 1200);
                }
                return failure;
            }
            if (!moving.teleportTo(destination, spot.x, spot.y, spot.z, Set.of(), moving.getYRot(), moving.getXRot(), false))
                return "unavailable";
            trackLoaded(world(player).getServer());
            saveIfDirty();
            return recall ? "recalled" : "arrived";
        }
    }

    private static void loadArea(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4), 2);
    }

    private static LivingEntity resolve(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof LivingEntity animal && animal.isAlive()) return animal;
        }
        return null;
    }

    private static Vec3 safeSpot(ServerLevel level, Entity moving, BlockPos anchor, String kind, boolean recall) {
        boolean aquatic = kind.equals("minecraft:nautilus") || kind.equals("minecraft:zombie_nautilus");
        boolean swimming = recall && aquatic;
        boolean flying = recall && kind.equals("minecraft:happy_ghast");
        int[] vertical = aquatic || kind.equals("minecraft:happy_ghast")
                ? new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4, 6, -6, 8, -8, 12, -12, 16, -16}
                : new int[]{0, 1, -1, 2, -2};
        for (int radius = flying ? 4 : 2; radius <= 8; radius++) {
            for (int dy : vertical) {
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos pos = anchor.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) continue;
                    BlockPos floor = pos.below();
                    var ground = level.getBlockState(floor);
                    boolean air = level.getBlockState(pos).isAir();
                    boolean head = level.getBlockState(pos.above()).isAir();
                    boolean water = level.getBlockState(pos).is(Blocks.WATER);
                    if (swimming) {
                        if (!water || !level.getBlockState(pos.above()).is(Blocks.WATER)) continue;
                    } else if (flying) {
                        if (!air || !head) continue;
                    } else {
                        boolean shore = aquatic && !recall && water && head;
                        if (!shore && (!air || !head || !ground.isFaceSturdy(level, floor, Direction.UP)
                                || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS)
                                || ground.is(Blocks.CAMPFIRE) || ground.is(Blocks.SOUL_CAMPFIRE))) continue;
                    }
                    Vec3 target = Vec3.atBottomCenterOf(pos);
                    var bounds = moving.getBoundingBox().move(target.subtract(moving.position()));
                    if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noCollision(moving, bounds)) continue;
                    if (swimming || flying) {
                        boolean clear = true;
                        for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                                BlockPos.containing(bounds.maxX - .001, bounds.maxY - .001, bounds.maxZ - .001))) {
                            if (!level.hasChunkAt(cell) || !(swimming ? level.getBlockState(cell).is(Blocks.WATER)
                                    : level.getBlockState(cell).isAir())) { clear = false; break; }
                        }
                        if (!clear) continue;
                    }
                    return target;
                }
            }
        }
        return null;
    }

    private static boolean holding(Player player) {
        return player.getMainHandItem().is(DivineStaffMod.PET_LOCATOR)
                || player.getOffhandItem().is(DivineStaffMod.PET_LOCATOR);
    }

    private static ItemStack label(Item item, Component title) {
        ItemStack icon = new ItemStack(item);
        icon.set(DataComponents.CUSTOM_NAME, title);
        return icon;
    }
}
