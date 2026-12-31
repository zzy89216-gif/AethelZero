// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.config;

// 配置：平台高度、折返线、缓降系数、遗迹开关，改后重启生效。

import com.aethelzero.AethelZero;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 配置文件 config/aethelzero.properties，首次启动写默认值。
 * 不引入配置库硬依赖；游戏内配置界面走可选兼容（Mod Menu/Cloth），见 docs/compat.md。
 * 改 platform_y 只影响之后新生成的平台，已生成平台不会搬家。
 */
public final class AethelZeroConfig {
    public static int platformY = 160;
    public static int voidReturnY = -16;
    public static double slowFallFactor = 0.92;
    public static float fallDistanceFactor = 0.5f;
    public static boolean testRuin = true;
    private static Path configFile;

    private AethelZeroConfig() {
    }

    /** 平台层传入各自的配置目录（Fabric/NeoForge 共用本类）。 */
    public static void load(Path configDir) {
        Path file = configDir.resolve("aethelzero.properties");
        configFile = file;
        Properties props = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                AethelZero.LOGGER.warn("AethelZero 配置读取失败，用默认值", e);
            }
        }
        platformY = clampInt(props, "platform_y", platformY, 16, 300);
        voidReturnY = clampInt(props, "void_return_y", voidReturnY, -64, 64);
        slowFallFactor = clampDouble(props, "slow_fall_factor", slowFallFactor, 0.5, 1.0);
        fallDistanceFactor = (float) clampDouble(props, "fall_distance_factor", fallDistanceFactor, 0.0, 1.0);
        testRuin = Boolean.parseBoolean(props.getProperty("test_ruin", Boolean.toString(testRuin)));
        if (!Files.exists(file)) {
            props.setProperty("platform_y", Integer.toString(platformY));
            props.setProperty("void_return_y", Integer.toString(voidReturnY));
            props.setProperty("slow_fall_factor", Double.toString(slowFallFactor));
            props.setProperty("fall_distance_factor", Float.toString(fallDistanceFactor));
            props.setProperty("test_ruin", Boolean.toString(testRuin));
            try {
                Files.createDirectories(file.getParent());
                try (OutputStream out = Files.newOutputStream(file)) {
                    props.store(out, "AethelZero config");
                }
            } catch (IOException e) {
                AethelZero.LOGGER.warn("AethelZero 配置写入失败", e);
            }
        if (!Files.exists(file)) save();
    }

    /** 把当前配置写回 config/aethelzero.properties（配置界面保存时调用）。 */
    public static void save() {
        if (configFile == null) return;
        Path file = configFile;
        Properties props = new Properties();
        props.setProperty("platform_y", Integer.toString(platformY));
        props.setProperty("void_return_y", Integer.toString(voidReturnY));
        props.setProperty("slow_fall_factor", Double.toString(slowFallFactor));
        props.setProperty("fall_distance_factor", Float.toString(fallDistanceFactor));
        props.setProperty("test_ruin", Boolean.toString(testRuin));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "AethelZero config");
            }
        } catch (IOException e) {
            AethelZero.LOGGER.warn("AethelZero 配置写入失败", e);
        }
    }

    private static int clampInt(Properties props, String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(props.getProperty(key, "").trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double clampDouble(Properties props, String key, double fallback, double min, double max) {
        try {
            return Math.max(min, Math.min(max, Double.parseDouble(props.getProperty(key, "").trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
