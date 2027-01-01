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
    private static final Codec<AnchorState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.CODEC, BlockPos.CODEC)
                    .optionalFieldOf("anchors", Map.of()).forGetter(state -> state.anchors),
            UUIDUtil.CODEC.listOf()
                    .optionalFieldOf("entered", List.of()).forGetter(state -> new ArrayList<>(state.entered)),
            Codec.BOOL.optionalFieldOf("platformBuilt", false).forGetter(state -> state.platformBuilt),
            Codec.BOOL.optionalFieldOf("ruinBuilt", false).forGetter(state -> state.ruinBuilt)
    ).apply(instance, AnchorState::new));

    private static final SavedDataType<AnchorState> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("aethelzero", "anchors"),
            AnchorState::new, CODEC, null);

    private final Map<UUID, BlockPos> anchors;
    private final Set<UUID> entered;
    private boolean platformBuilt;
    private boolean ruinBuilt;

    public AnchorState() {
        this(Map.of(), List.of(), false, false);
    }

    private AnchorState(Map<UUID, BlockPos> anchors, List<UUID> entered,
                        boolean platformBuilt, boolean ruinBuilt) {
        this.anchors = new HashMap<>(anchors);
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
