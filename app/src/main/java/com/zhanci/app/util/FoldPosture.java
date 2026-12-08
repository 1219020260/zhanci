package com.zhanci.app.util;

import android.app.Activity;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 折叠屏悬停姿态监听（无 AndroidX 方案）。
 *
 * 来源：小米澎湃OS《android T 无androidX实现悬停监听》pId=2046。
 * 通过监听 Settings.Global 的 display_features 字段识别 fold/hinge 的
 * flat / half-opened 状态与折痕区域，不依赖 androidx.window。
 *
 * 说明：
 * 1. 官方建议该方案作为过渡，最终可切换到 Jetpack WindowManager 标准监听；
 *    本工程无 AndroidX / Gradle，故采用官方过渡方案。
 * 2. 数据库中的折痕坐标只按 rotation=0 写入，转屏时需要自行换算（本类已处理）。
 */
public final class FoldPosture {

    /** 无折叠特征（直板机 / 完全折叠 / 无法读取）。 */
    public static final int UNKNOWN = 0;
    /** 完全展开（同一 display 尺寸）。 */
    public static final int FLAT = 1;
    /** 上下对折半开（物理 TableTop 桌面模式）。 */
    public static final int TABLETOP = 2;
    /** 左右对折半开（物理 Book 书本模式）。 */
    public static final int BOOK = 3;

    private static final Pattern FEATURE_PATTERN = Pattern.compile(
            "([a-z]+)-\\[(\\d+),(\\d+),(\\d+),(\\d+)]-?(flat|half-opened)?");
    private static final String FEATURE_TYPE_FOLD = "fold";
    private static final String FEATURE_TYPE_HINGE = "hinge";
    private static final String STATE_FLAT = "flat";
    private static final String STATE_HALF_OPENED = "half-opened";
    private static final String DISPLAY_FEATURES = "display_features";

    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ContentObserver observer;
    private Uri uri;
    private Listener listener;

    private int posture = UNKNOWN;
    private final Rect hinge = new Rect();
    private boolean verticalCrease;
    private boolean registered;

    public interface Listener {
        void onPostureChanged(FoldPosture fold);
    }

    public FoldPosture(Activity activity) {
        this.activity = activity;
    }

    public void start(Listener listener) {
        this.listener = listener;
        // display_features 是小米 HyperOS / MIUI 的字段：其他品牌不注册无意义的监听
        if (Build.VERSION.SDK_INT < 29 || !DeviceBrand.isXiaomi()) {
            notifyNow();
            return;
        }
        try {
            uri = Settings.Global.getUriFor(DISPLAY_FEATURES);
            observer = new ContentObserver(handler) {
                @Override
                public void onChange(boolean selfChange, Uri changed) {
                    if (uri != null && uri.equals(changed)) {
                        notifyNow();
                    }
                }

                @Override
                public void onChange(boolean selfChange) {
                    notifyNow();
                }
            };
            activity.getContentResolver().registerContentObserver(uri, false, observer);
            registered = true;
        } catch (Throwable ignored) {
            // 部分机型不允许读取该字段时安全降级为「无折叠特征」
        }
        notifyNow();
    }

    public void stop() {
        if (registered && observer != null) {
            try {
                activity.getContentResolver().unregisterContentObserver(observer);
            } catch (Throwable ignored) {
            }
        }
        registered = false;
        observer = null;
        listener = null;
    }

    /** onCreate / onConfigurationChanged 时主动刷新一次（与官方 demo 一致）。 */
    public void notifyNow() {
        int newPosture = UNKNOWN;
        Rect rect = new Rect();
        boolean vertical = false;
        String raw = readFeatureString();
        if (!TextUtils.isEmpty(raw)) {
            try {
                // display_features 可能同时列出 fold / hinge 多个特征，取第一个带状态的
                Matcher matcher = FEATURE_PATTERN.matcher(raw);
                String type = null;
                Rect feature = new Rect();
                String state = null;
                while (matcher.find()) {
                    String candidateState = matcher.group(6);
                    if (type == null || candidateState != null) {
                        type = matcher.group(1);
                        feature = new Rect(Integer.parseInt(matcher.group(2)),
                                Integer.parseInt(matcher.group(3)),
                                Integer.parseInt(matcher.group(4)),
                                Integer.parseInt(matcher.group(5)));
                        state = candidateState;
                    }
                    if (candidateState != null) {
                        break;
                    }
                }
                if (type != null
                        && (feature.width() != 0 || feature.height() != 0
                        || FEATURE_TYPE_FOLD.equals(type) || FEATURE_TYPE_HINGE.equals(type))) {
                    // 物理折痕方向必须先于转屏坐标交换判定
                    boolean physicalHorizontal = featureWide(feature);
                    // 官方只写入 rotation=0 的坐标，转屏后需要交换宽高
                    Rect maxBounds = WindowSize.maxWindowBounds(activity);
                    if (physicalHorizontal) {
                        if (maxBounds.width() != feature.width()) {
                            swap(feature);
                        }
                    } else if (maxBounds.height() != feature.height()) {
                        swap(feature);
                    }
                    boolean verticalOnScreen = feature.height() > feature.width();
                    if (STATE_HALF_OPENED.equals(state)) {
                        newPosture = physicalHorizontal ? TABLETOP : BOOK;
                        rect.set(feature);
                        // 转屏后物理横向折痕在屏幕上呈纵向细带
                        vertical = verticalOnScreen;
                    } else if (STATE_FLAT.equals(state)) {
                        newPosture = FLAT;
                        rect.set(feature);
                        vertical = verticalOnScreen;
                    }
                }
            } catch (Throwable ignored) {
                newPosture = UNKNOWN;
                rect.setEmpty();
                vertical = false;
            }
        }
        boolean changed = newPosture != posture
                || vertical != verticalCrease
                || !rect.equals(hinge);
        posture = newPosture;
        verticalCrease = vertical;
        hinge.set(rect);
        if (changed && listener != null) {
            listener.onPostureChanged(this);
        }
    }

    /**
     * 修正后的折痕可能变成一条零厚度的线（例如 [960,0,960,1792]），
     * 物理折痕仍有可见宽度，因此给出最小避让厚度。
     */
    public boolean isHalfOpened() {
        return posture == TABLETOP || posture == BOOK;
    }

    public int posture() {
        return posture;
    }

    public boolean isFlat() {
        return posture == FLAT;
    }

    /** 屏幕上折痕是否为纵向（左右分屏）。 */
    public boolean isVerticalCreaseOnScreen() {
        return verticalCrease;
    }

    public Rect hingeBounds() {
        return new Rect(hinge);
    }

    /** 折痕在分屏方向上的厚度（像素）：纵向折痕取宽，横向折痕取高。 */
    public int creaseThicknessPx() {
        if (hinge.isEmpty()) {
            return 0;
        }
        int thickness = verticalCrease ? hinge.width() : hinge.height();
        int minimum = Ui.dp(activity, 16);
        return Math.max(thickness, minimum);
    }

    private String readFeatureString() {
        try {
            String value = Settings.Global.getString(activity.getContentResolver(),
                    DISPLAY_FEATURES);
            return value == null ? "" : value;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean featureWide(Rect rect) {
        return rect.width() > rect.height();
    }

    private static void swap(Rect rect) {
        int oriLeft = rect.left;
        int oriRight = rect.right;
        rect.left = rect.top;
        rect.top = oriLeft;
        rect.right = rect.bottom;
        rect.bottom = oriRight;
    }
}
