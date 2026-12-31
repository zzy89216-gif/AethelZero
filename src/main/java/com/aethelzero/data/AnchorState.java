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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 服务端持久化：玩家安全锚点、首次进入标记、安全平台/测试遗迹是否已生成。重启不丢失。 */
public class AnchorState extends SavedData {
    private static final String NAME = "aethelzero_anchors";
    private static final Factory<AnchorState> FACTORY =
            new Factory<AnchorState>(AnchorState::new, AnchorState::load, null);

    private final Map<UUID, BlockPos> anchors = new HashMap<>();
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
        state.platformBuilt = tag.getBoolean("platformBuilt");
        state.ruinBuilt = tag.getBoolean("ruinBuilt");
        return state;
    }
}
