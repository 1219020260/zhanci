package com.zhanci.app.util;

/**
 * 发行标识。
 *
 * <p>v1.10.0 起不再分「OPPO 版 / 小米版」两个安装包：统一包 {@code com.zhanci.app}
 * 在运行期通过 {@link DeviceBrand} 识别品牌并启用对应适配；发布仍走正式 tag
 * （{@code vX.Y.Z}）与资产 {@code ciya-X.Y.Z.apk}。</p>
 *
 * <p>历史版别常量保留，仅用于兼容旧 Release（{@code vX.Y.Z-hyperos} /
 * {@code ciya-X.Y.Z-hyperos.apk}）的更新检查。</p>
 */
public final class Edition {

    /** 统一包（当前发行形态）。 */
    public static final String UNIFIED = "unified";
    /** 历史：OPPO/ColorOS 版。 */
    public static final String OPPO = "oppo";
    /** 历史：小米澎湃OS 版。 */
    public static final String HYPEROS = "hyperos";

    public static final String ID = UNIFIED;

    /** 统一包沿用正式 tag，不再带版别后缀。 */
    public static final String TAG_SUFFIX = "";
    public static final String APK_SUFFIX = ".apk";

    public static final String DISPLAY_NAME = "Unified";

    private Edition() {
    }
}
