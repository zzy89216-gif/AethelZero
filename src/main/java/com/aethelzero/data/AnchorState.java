// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.data;

// 锚点持久化：记录玩家进入前位置与安全锚点，重启不丢。

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 服务端持久化：玩家安全锚点、首次进入标记、安全平台/测试遗迹是否已生成。重启不丢失。 */
public class AnchorState extends SavedData {
    private static final String NAME = "aethelzero_anchors";
    private static final Factory<AnchorState> FACTORY =
            new Factory<AnchorState>(AnchorState::new, AnchorState::load, null);

    /** 锚点网节点：维度 ID + 锚点方块坐标。按玩家登记，联机各人一张网。 */
    public record Node(String dimension, BlockPos pos) {
    }

    public static final int MAX_NODES = 8;

    private final Map<UUID, BlockPos> anchors = new HashMap<>();
    private final Map<UUID, List<Node>> nodes = new HashMap<>();
    private final Map<UUID, List<String>> keptItems = new HashMap<>();
    private final Set<UUID> entered = new HashSet<>();
    private boolean platformBuilt;
    private boolean ruinBuilt;

    public static AnchorState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public BlockPos anchor(UUID player) {
        return anchors.get(player);
    }

    public void setAnchor(UUID player, BlockPos pos) {
        if (!pos.equals(anchors.get(player))) {
            anchors.put(player, pos.immutable());
            setDirty();
        }
    }

    public List<Node> nodes(UUID player) {
        return List.copyOf(nodes.getOrDefault(player, List.of()));
    }

    /** 登记锚点：成功返回登记后总数，已登记返回 -1，满了返回 -2。 */
    public int registerNode(UUID player, String dimension, BlockPos pos) {
        List<Node> list = nodes.computeIfAbsent(player, key -> new ArrayList<>());
        Node node = new Node(dimension, pos.immutable());
        if (list.contains(node)) return -1;
        if (list.size() >= MAX_NODES) return -2;
        list.add(node);
        setDirty();
        return list.size();
    }

    public boolean removeNode(UUID player, String dimension, BlockPos pos) {
        List<Node> list = nodes.get(player);
        if (list != null && list.remove(new Node(dimension, pos.immutable()))) {
            setDirty();
            return true;
        }
        return false;
    }

    /** 死亡时暂存关键道具 ID，重生后归还；服务端持久化，重启不丢。 */
    public void stashKeptItems(UUID player, List<String> itemIds) {
        if (itemIds.isEmpty()) return;
        keptItems.computeIfAbsent(player, key -> new ArrayList<>()).addAll(itemIds);
        setDirty();
    }

    public boolean hasKeptItems(UUID player) {
        List<String> list = keptItems.get(player);
        return list != null && !list.isEmpty();
    }

    public List<String> takeKeptItems(UUID player) {
        List<String> list = keptItems.remove(player);
        if (list == null) return List.of();
        setDirty();
        return list;
    }

    /** 首次进入返回 true 并记下，之后返回 false。 */
    public boolean markEntered(UUID player) {
        if (entered.add(player)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean platformBuilt() {
        return platformBuilt;
    }

    public void setPlatformBuilt() {
        platformBuilt = true;
        setDirty();
    }

    public boolean ruinBuilt() {
        return ruinBuilt;
    }

    public void setRuinBuilt() {
        ruinBuilt = true;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag anchorList = new ListTag();
        anchors.forEach((player, pos) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            anchorList.add(entry);
        });
        tag.put("anchors", anchorList);
        ListTag enteredList = new ListTag();
        entered.forEach(player -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            enteredList.add(entry);
        });
        tag.put("entered", enteredList);
        ListTag nodeList = new ListTag();
        nodes.forEach((player, list) -> list.forEach(node -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putString("dimension", node.dimension());
            BlockPos pos = node.pos();
            entry.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            nodeList.add(entry);
        }));
        tag.put("nodes", nodeList);
        ListTag keptList = new ListTag();
        keptItems.forEach((player, list) -> list.forEach(itemId -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putString("item", itemId);
            keptList.add(entry);
        }));
        tag.put("keptItems", keptList);
        tag.putBoolean("platformBuilt", platformBuilt);
        tag.putBoolean("ruinBuilt", ruinBuilt);
        return tag;
    }

    private static AnchorState load(CompoundTag tag, HolderLookup.Provider registries) {
        AnchorState state = new AnchorState();
        ListTag anchorList = tag.getList("anchors", Tag.TAG_COMPOUND);
        for (int i = 0; i < anchorList.size(); i++) {
            CompoundTag entry = anchorList.getCompound(i);
            int[] pos = entry.getIntArray("pos");
            if (entry.hasUUID("player") && pos.length == 3) {
                state.anchors.put(entry.getUUID("player"), new BlockPos(pos[0], pos[1], pos[2]));
            }
        }
        ListTag enteredList = tag.getList("entered", Tag.TAG_COMPOUND);
        for (int i = 0; i < enteredList.size(); i++) {
            CompoundTag entry = enteredList.getCompound(i);
            if (entry.hasUUID("player")) state.entered.add(entry.getUUID("player"));
        }
        ListTag nodeList = tag.getList("nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < nodeList.size(); i++) {
            CompoundTag entry = nodeList.getCompound(i);
            int[] pos = entry.getIntArray("pos");
            if (entry.hasUUID("player") && pos.length == 3 && !entry.getString("dimension").isEmpty()) {
                state.nodes.computeIfAbsent(entry.getUUID("player"), key -> new ArrayList<>())
                        .add(new Node(entry.getString("dimension"), new BlockPos(pos[0], pos[1], pos[2])));
            }
        }
        ListTag keptList = tag.getList("keptItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < keptList.size(); i++) {
            CompoundTag entry = keptList.getCompound(i);
            if (entry.hasUUID("player") && !entry.getString("item").isEmpty()) {
                state.keptItems.computeIfAbsent(entry.getUUID("player"), key -> new ArrayList<>())
                        .add(entry.getString("item"));
            }
        }
        state.platformBuilt = tag.getBoolean("platformBuilt");
        state.ruinBuilt = tag.getBoolean("ruinBuilt");
        return state;
    }
}
