// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.data;

// 锚点持久化：记录玩家进入前位置与安全锚点，重启不丢。26.x 用 SavedDataType + Codec。

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 服务端持久化：玩家安全锚点、首次进入标记、安全平台/测试遗迹是否已生成。重启不丢失。 */
public class AnchorState extends SavedData {
    /** 锚点网节点：维度 ID + 锚点方块坐标。按玩家登记，联机各人一张网。 */
    public record Node(String dimension, BlockPos pos) {
    }

    public static final int MAX_NODES = 8;

    private static final Codec<Node> NODE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(Node::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(Node::pos)
    ).apply(instance, Node::new));

    private static final Codec<AnchorState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.CODEC, BlockPos.CODEC)
                    .optionalFieldOf("anchors", Map.of()).forGetter(state -> state.anchors),
            UUIDUtil.CODEC.listOf()
                    .optionalFieldOf("entered", List.of()).forGetter(state -> new ArrayList<>(state.entered)),
            Codec.BOOL.optionalFieldOf("platformBuilt", false).forGetter(state -> state.platformBuilt),
            Codec.BOOL.optionalFieldOf("ruinBuilt", false).forGetter(state -> state.ruinBuilt),
            Codec.unboundedMap(UUIDUtil.CODEC, NODE_CODEC.listOf())
                    .optionalFieldOf("nodes", Map.of()).forGetter(state -> state.nodes),
            Codec.unboundedMap(UUIDUtil.CODEC, Codec.STRING.listOf())
                    .optionalFieldOf("keptItems", Map.of()).forGetter(state -> state.keptItems)
    ).apply(instance, AnchorState::new));

    private static final SavedDataType<AnchorState> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("aethelzero", "anchors"),
            AnchorState::new, CODEC, null);

    private final Map<UUID, BlockPos> anchors;
    private final Map<UUID, List<Node>> nodes;
    private final Map<UUID, List<String>> keptItems;
    private final Set<UUID> entered;
    private boolean platformBuilt;
    private boolean ruinBuilt;

    public AnchorState() {
        this(Map.of(), List.of(), false, false, Map.of(), Map.of());
    }

    private AnchorState(Map<UUID, BlockPos> anchors, List<UUID> entered,
                        boolean platformBuilt, boolean ruinBuilt,
                        Map<UUID, List<Node>> nodes, Map<UUID, List<String>> keptItems) {
        this.anchors = new HashMap<>(anchors);
        this.nodes = new HashMap<>();
        nodes.forEach((player, list) -> this.nodes.put(player, new ArrayList<>(list)));
        this.keptItems = new HashMap<>();
        keptItems.forEach((player, list) -> this.keptItems.put(player, new ArrayList<>(list)));
        this.entered = new HashSet<>(entered);
        this.platformBuilt = platformBuilt;
        this.ruinBuilt = ruinBuilt;
    }

    public static AnchorState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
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
}
