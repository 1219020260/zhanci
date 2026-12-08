package com.zhanci.app.util;

import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import com.zhanci.app.R;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * 运行期设备品牌 / ROM 识别。
 *
 * 统一包（com.zhanci.app）不再分「OPPO 版 / 小米版」两个安装包：
 * 同一个 APK 在启动时识别厂商与 ROM，再启用对应的系统适配分支。
 *
 * <ul>
 *   <li>小米 / Redmi / POCO（HyperOS / MIUI）：折叠悬停（display_features）、
 *       大屏断点与折痕避让、HyperOS 后台保活提示；</li>
 *   <li>OPPO / 一加 / realme（ColorOS / realme UI / OxygenOS）：ITGSA 内存回调、
 *       ColorOS 后台耗电管理提示；</li>
 *   <li>其他品牌：只启用与品牌无关的通用大屏 / 折叠 / 键鼠能力。</li>
 * </ul>
 *
 * 识别只读取 Build 与系统属性，不申请权限、不上传任何信息。
 */
public final class DeviceBrand {

    public static final int UNKNOWN = 0;
    public static final int XIAOMI = 1;
    public static final int OPPO = 2;
    public static final int VIVO = 3;
    public static final int HONOR = 4;
    public static final int SAMSUNG = 5;

    private static int cachedBrand = -1;
    private static String cachedRom;
    private static String cachedModel;

    private DeviceBrand() {
    }

    public static int brand() {
        if (cachedBrand >= 0) {
            return cachedBrand;
        }
        String maker = (safe(Build.MANUFACTURER) + " " + safe(Build.BRAND)).toLowerCase(Locale.US);
        int result = UNKNOWN;
        if (maker.contains("xiaomi") || maker.contains("redmi") || maker.contains("poco")) {
            result = XIAOMI;
        } else if (maker.contains("oppo") || maker.contains("oneplus")
                || maker.contains("realme") || maker.contains("oplus")) {
            result = OPPO;
        } else if (maker.contains("vivo") || maker.contains("iqoo")) {
            result = VIVO;
        } else if (maker.contains("honor")) {
            result = HONOR;
        } else if (maker.contains("samsung")) {
            result = SAMSUNG;
        }
        // 厂商字段被改写的机器再用系统属性兜底
        if (result == UNKNOWN) {
            if (!TextUtils.isEmpty(prop("ro.miui.ui.version.name"))
                    || !TextUtils.isEmpty(prop("ro.mi.os.version.name"))) {
                result = XIAOMI;
            } else if (!TextUtils.isEmpty(prop("ro.build.version.opporom"))
                    || !TextUtils.isEmpty(prop("ro.build.version.oplusrom"))
                    || !TextUtils.isEmpty(prop("ro.coloros.version"))) {
                result = OPPO;
            }
        }
        cachedBrand = result;
        return result;
    }

    public static boolean isXiaomi() {
        return brand() == XIAOMI;
    }

    public static boolean isOppoFamily() {
        return brand() == OPPO;
    }

    /** 是否 HyperOS（而非旧 MIUI）。 */
    public static boolean isHyperOs() {
        return isXiaomi() && !TextUtils.isEmpty(prop("ro.mi.os.version.name"));
    }

    /** ROM 名称与版本，例如 “HyperOS 2.0”“ColorOS 15”“One UI 7”。 */
    public static String romName() {
        if (cachedRom != null) {
            return cachedRom;
        }
        String rom = "";
        switch (brand()) {
            case XIAOMI: {
                String hyper = prop("ro.mi.os.version.name");
                String miui = prop("ro.miui.ui.version.name");
                if (!TextUtils.isEmpty(hyper)) {
                    rom = "HyperOS " + hyper;
                } else if (!TextUtils.isEmpty(miui)) {
                    rom = "MIUI " + miui;
                } else {
                    rom = "HyperOS / MIUI";
                }
                break;
            }
            case OPPO: {
                String color = prop("ro.build.version.opporom");
                if (TextUtils.isEmpty(color)) {
                    color = prop("ro.build.version.oplusrom");
                }
                rom = TextUtils.isEmpty(color) ? "ColorOS" : color;
                break;
            }
            case VIVO:
                rom = prop("ro.vivo.os.version");
                if (TextUtils.isEmpty(rom)) {
                    rom = "OriginOS / Funtouch";
                }
                break;
            case HONOR:
                rom = "MagicOS";
                break;
            case SAMSUNG:
                rom = "One UI";
                break;
            default:
                rom = "Android " + Build.VERSION.RELEASE;
                break;
        }
        cachedRom = rom;
        return rom;
    }

    /** 展示用设备名，例如 “Xiaomi 15 · HyperOS 2.0”。 */
    public static String deviceLabel(Context context) {
        if (cachedModel == null) {
            String maker = safe(Build.MANUFACTURER);
            String model = safe(Build.MODEL);
            if (model.toLowerCase(Locale.US).startsWith(maker.toLowerCase(Locale.US))
                    || maker.isEmpty()) {
                cachedModel = model;
            } else {
                cachedModel = maker + " " + model;
            }
        }
        return cachedModel + " · " + romName();
    }

    /**
     * 各品牌的后台保活 / 通知设置路径（用于设置页提示）。
     * 只做文案引导，不调用厂商私有接口、不申请额外权限。
     */
    public static String backgroundHint(Context context) {
        if (context == null) {
            return "";
        }
        switch (brand()) {
            case XIAOMI:
                return context.getString(isHyperOs()
                        ? R.string.brand_hint_hyperos : R.string.brand_hint_miui);
            case OPPO:
                return context.getString(R.string.brand_hint_coloros);
            case VIVO:
                return context.getString(R.string.brand_hint_originos);
            case HONOR:
                return context.getString(R.string.brand_hint_magic);
            default:
                return context.getString(R.string.brand_hint_generic);
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    /** 反射读取系统属性；失败返回空串。 */
    private static String prop(String key) {
        try {
            Class<?> clazz = Class.forName("android.os.SystemProperties");
            Method get = clazz.getMethod("get", String.class);
            Object value = get.invoke(null, key);
            return value == null ? "" : value.toString().trim();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
