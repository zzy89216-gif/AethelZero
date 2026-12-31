// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.compat;

// 兼容探测：可选模组缺失时静默跳过，绝不硬依赖。

import com.aethelzero.AethelZero;
import net.fabricmc.loader.api.FabricLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * 可选兼容检测：只记录在场的常见模组，不硬依赖任何一家。
 * 实际兼容靠数据层（Tag/配方/维度 effects）与 JEI 插件入口点，见 docs/compat.md。
 */
public final class Compat {
    private static final String[] KNOWN = {
            "sodium", "iris", "xaerominimap", "xaeroworldmap", "journeymap",
            "jei", "roughlyenoughitems", "emi", "modmenu", "cloth-config",
            "trinkets", "enchantinginfuser"
    };

    private Compat() {
    }

    public static boolean loaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static void logDetected() {
        List<String> present = new ArrayList<>();
        for (String modId : KNOWN) {
            if (loaded(modId)) present.add(modId);
        }
        if (!present.isEmpty()) {
            AethelZero.LOGGER.info("AethelZero 可选兼容在场: {}", String.join(", ", present));
        }
    }
}
