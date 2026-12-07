package com.zhanci.app.util;

/**
 * 版别常量：同一个应用（com.zhanci.app）的两个发行版共用包名、签名与数据目录，
 * 通过 Release 的 tag/资产后缀区分，避免应用内更新串版。
 *
 * <p>OPPO/ColorOS 版在 main 分支构建，发布 tag 形如 v1.9.2、资产 ciya-1.9.2.apk；
 * 小米澎湃OS（HyperOS）大屏版在本分支构建，发布 tag 形如 v1.9.2-hyperos、
 * 资产 ciya-1.9.2-hyperos.apk。</p>
 */
public final class Edition {

    /** OPPO/ColorOS 版的发布标识。 */
    public static final String OPPO = "oppo";
    /** 小米澎湃OS（HyperOS）大屏版的发布标识。 */
    public static final String HYPEROS = "hyperos";

    /** 当前构建的版别；本分支固定为 {@link #HYPEROS}。 */
    public static final String ID = HYPEROS;

    /** Release tag 后缀，例如 {@code -hyperos}。 */
    public static final String TAG_SUFFIX = "-" + ID;
    /** Release 安装包资产后缀，例如 {@code -hyperos.apk}。 */
    public static final String APK_SUFFIX = "-" + ID + ".apk";

    /** 版别展示名，用于设置页/关于页（不随系统语言变化）。 */
    public static final String DISPLAY_NAME = "HyperOS";

    private Edition() {
    }
}
