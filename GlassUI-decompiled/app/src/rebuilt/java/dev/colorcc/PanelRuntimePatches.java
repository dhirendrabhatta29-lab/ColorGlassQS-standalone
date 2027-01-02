package dev.colorcc;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.colorcc.compat.XC_MethodHook;
import dev.colorcc.compat.XC_MethodReplacement;
import dev.colorcc.compat.XposedBridge;
import dev.colorcc.compat.XposedHelpers;
import java.util.Map;
import java.util.WeakHashMap;

public final class PanelRuntimePatches {
    private static final Map<View, Float> SLIDER_CLIP_RADIUS = new WeakHashMap<>();
    private static final Map<View, Integer> CONTENT_BLUR = new WeakHashMap<>();
    private static final Map<Object, SheetState> SHEET_STATES = new WeakHashMap<>();

    private static final String ICON_EARBUDS =
            "M7.5,4C5.57,4 4,5.57 4,7.5V12c0,1.66 1.34,3 3,3v4.5c0,0.83 0.67,1.5 1.5,1.5S10,20.33 10,19.5V7.5C10,5.57 8.43,4 7.5,4z " +
            "M16.5,4C15.57,4 14,5.57 14,7.5v12c0,0.83 0.67,1.5 1.5,1.5S17,20.33 17,19.5V15c1.66,0 3,-1.34 3,-3V7.5C20,5.57 18.43,4 16.5,4z";
    private static final String ICON_ANC =
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z " +
            "M12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6 6,2.69 6,6 -2.69,6 -6,6z " +
            "M12,8.5c-1.93,0 -3.5,1.57 -3.5,3.5s1.57,3.5 3.5,3.5 3.5,-1.57 3.5,-3.5 -1.57,-3.5 -3.5,-3.5z";
    private static final String ICON_TRANSPARENCY =
            "M3,9v6h4l5,5V4L7,9H3z " +
            "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02z " +
            "M14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z";

    private static final class SheetState {
        boolean brightnessRestyled;
        boolean volumeRestyled;
        TextView brightnessToast;
        TextView brightnessTitle;
        Runnable brightnessTitleReset;
        Runnable brightnessToastHide;
        TextView volumeToast;
        Runnable volumeTitleReset;
        Runnable volumeToastHide;
        boolean volumeDragging;
        LinearLayout volumeRow;
        LinearLayout silentCol;
        LinearLayout dndCol;
        LinearLayout noiseCol;
        FrameLayout noiseBtn;
        ImageView noiseIcon;
        TextView noiseSub;
        Glass noiseGlass;
        int noiseMode; // 0 = off, 1 = anc, 2 = transparency
        String activeOutputName = "This phone";
        boolean earphonesConnected;
    }

    private PanelRuntimePatches() {
    }

    public static void install(ClassLoader systemUiClassLoader) {
        Glass.prepare();
        hookSliderClip();
        hookMediaArtTintCorner();
        hookPanelSubmenuBlur();
        hookColorOs17Popups();
        hookWideTileInteractions();
        hookNotifTopPadding(systemUiClassLoader);
        hookStaticStatusBar();
        hookKeepGpuWarm();
        hookSmoothShadeMotion();
        hookNoSliderOpenJump();
        hookModernSpeakerIcon();
        hookExpandedPlayerCorner();
    }

    private static boolean allowGpuRelease = false;

    private static void hookStaticStatusBar() {
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "swapStatusRow", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object panel = param.thisObject;
                    try {
                        View headerRow = (View) XposedHelpers.getObjectField(panel, "headerRow");
                        View column = (View) XposedHelpers.getObjectField(panel, "column");
                        if (headerRow != null && column != null) {
                            float scrollY = column.getScrollY();
                            if (headerRow.getTranslationY() != scrollY) {
                                headerRow.setTranslationY(scrollY);
                            }
                        }
                        View statusRow = (View) XposedHelpers.getObjectField(panel, "statusRow");
                        if (statusRow != null) {
                            float staticTy = StatusBarTransitionHelper.getStaticStatusTy();
                            if (Math.abs(statusRow.getTranslationY() - staticTy) > 0.5f) {
                                statusRow.setTranslationY(staticTy);
                            }
                            XposedHelpers.setFloatField(panel, "shownStatusShift", 0.0f);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            XposedHelpers.findAndHookMethod(Panel.class, "resetStatusRow", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        View statusRow = (View) XposedHelpers.getObjectField(param.thisObject, "statusRow");
                        if (statusRow != null) {
                            float staticTy = StatusBarTransitionHelper.getStaticStatusTy();
                            if (Math.abs(statusRow.getTranslationY() - staticTy) > 0.5f) {
                                statusRow.setTranslationY(staticTy);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static final class PanelGlideState {
        float lastF;
        float visualP;
        boolean animating;
        long animStartMs;
        float animFromP;
        Runnable tick;
    }

    private static final Map<Object, PanelGlideState> PANEL_GLIDES = new WeakHashMap<>();
    private static final PathInterpolator GLIDE_INTERP = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private static volatile long lastPanelOpenAt = 0L;

    private static void applyContentGlide(Panel panel, View content, float visualP) {
        if (content == null || content.getWidth() <= 0) return;
        float density = content.getResources().getDisplayMetrics().density;
        float p = Math.max(0.0f, Math.min(1.0f, visualP));
        float inv = 1.0f - p;
        float ease = 1.0f - (inv * inv * inv);
        content.setPivotX(content.getWidth() * 0.5f);
        content.setPivotY(0.0f);
        content.setTranslationY(-(1.0f - ease) * 24.0f * density);
        float scale = 0.96f + (0.04f * ease);
        content.setScaleX(scale);
        content.setScaleY(scale);
        try {
            float sheetBack = XposedHelpers.getFloatField(panel, "sheetBack");
            float playerBack = XposedHelpers.getFloatField(panel, "playerBack");
            if (sheetBack <= 0.001f && playerBack <= 0.001f) {
                float t = Math.max(0.0f, Math.min(1.0f, (p - 0.04f) / 0.61f));
                content.setAlpha(t * t * (3.0f - 2.0f * t));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hookSmoothShadeMotion() {
        try {
            Class<?> sm = XposedHelpers.findClassIfExists("dev.colorcc.ShadeMotion", Panel.class.getClassLoader());
            if (sm != null) {
                XposedHelpers.findAndHookMethod(sm, "contentAlpha", float.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        float f = (float) param.args[0];
                        float t = Math.max(0.0f, Math.min(1.0f, (f - 0.05f) / 0.68f));
                        param.setResult(t * t * (3.0f - 2.0f * t));
                    }
                });
                XposedHelpers.findAndHookMethod(sm, "contentScale", float.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(1.0f);
                    }
                });
                XposedHelpers.findAndHookMethod(sm, "stackOffset", float.class, float.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(0.0f);
                    }
                });
            }
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "stepRows", float.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof Panel panel)) return;
                    float f = Math.max(0.0f, Math.min(1.0f, (float) param.args[0]));
                    View content;
                    try {
                        content = (View) XposedHelpers.getObjectField(panel, "content");
                    } catch (Throwable ignored) {
                        return;
                    }
                    if (content == null) return;
                    PanelGlideState st = PANEL_GLIDES.get(panel);
                    if (st == null) {
                        st = new PanelGlideState();
                        PANEL_GLIDES.put(panel, st);
                    }
                    final PanelGlideState state = st;
                    if (f <= 0.01f) {
                        state.animating = false;
                        state.visualP = 0.0f;
                        state.lastF = f;
                        if (state.tick != null) content.removeCallbacks(state.tick);
                        applyContentGlide(panel, content, 0.0f);
                        return;
                    }
                    if (f - state.lastF > 0.25f && f >= 0.98f) {
                        state.animating = true;
                        state.animFromP = state.visualP;
                        state.animStartMs = SystemClock.uptimeMillis();
                        if (state.tick == null) {
                            state.tick = new Runnable() {
                                @Override
                                public void run() {
                                    if (!state.animating) return;
                                    float dt = Math.max(0.0f, Math.min(1.0f,
                                            (SystemClock.uptimeMillis() - state.animStartMs) / 240.0f));
                                    float interp = GLIDE_INTERP.getInterpolation(dt);
                                    state.visualP = state.animFromP + (1.0f - state.animFromP) * interp;
                                    applyContentGlide(panel, content, state.visualP);
                                    if (dt < 1.0f) {
                                        content.postOnAnimation(this);
                                    } else {
                                        state.animating = false;
                                        state.visualP = 1.0f;
                                    }
                                }
                            };
                        }
                        content.removeCallbacks(state.tick);
                        content.postOnAnimation(state.tick);
                    } else if (!state.animating) {
                        state.visualP = f;
                        applyContentGlide(panel, content, f);
                    }
                    state.lastF = f;
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void hookKeepGpuWarm() {
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "onConfigurationChanged",
                    android.content.res.Configuration.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    allowGpuRelease = true;
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    allowGpuRelease = false;
                }
            });
            XposedHelpers.findAndHookMethod(Panel.class, "newL53", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!allowGpuRelease) {
                        param.setResult(null);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void syncGlassBounds(Glass g, float radius) {
        if (g == null) return;
        try {
            g.setRadius(radius);
        } catch (Throwable ignored) {
        }
    }

    private static float proportionalSliderRadius(int w, int h) {
        if (w <= 0 || h <= 0) return 0.0f;
        float half = Math.min(w, h) * 0.5f;
        float frac = Math.max(0.0f, Math.min(1.0f, NotifCards.radius / 34.0f));
        return half * frac;
    }

    private static void hookSliderClip() {
        try {
            XposedHelpers.findAndHookMethod(Slider.class, "onDraw", Canvas.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    View v = (View) param.thisObject;
                    int w = v.getWidth();
                    int h = v.getHeight();
                    if (w <= 0 || h <= 0) return;
                    GlassEffects.ensureLoaded(v.getContext());
                    float r = proportionalSliderRadius(w, h);
                    boolean bgRedraw = false;
                    if (v.getBackground() instanceof Glass bg) {
                        if (bg.getRadius() != Glass.PROPORTIONAL
                                || Math.abs(bg.getLastBuiltRadius() - r) > 0.5f) {
                            bg.setRadius(Glass.PROPORTIONAL);
                            bgRedraw = true;
                        }
                    }
                    try {
                        Object fgObj = XposedHelpers.getObjectField(v, "fillGlass");
                        if (fgObj instanceof Glass fg) {
                            if (fg.getRadius() != Glass.PROPORTIONAL
                                    || Math.abs(fg.getLastBuiltRadius() - r) > 0.5f) {
                                fg.setRadius(Glass.PROPORTIONAL);
                                bgRedraw = true;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    Float prev = SLIDER_CLIP_RADIUS.get(v);
                    if (prev == null || Math.abs(prev - r) > 0.5f) {
                        SLIDER_CLIP_RADIUS.put(v, r);
                        try {
                            XposedHelpers.setFloatField(v, "radius", r);
                        } catch (Throwable ignored) {
                        }
                        Path clip = (Path) XposedHelpers.getObjectField(v, "clip");
                        if (clip != null) {
                            clip.reset();
                            clip.addRoundRect(0.0f, 0.0f, w, h, r, r, Path.Direction.CW);
                        }
                        applyUnifiedOutline(v);
                        bgRedraw = true;
                    }
                    if (bgRedraw) {
                        v.postInvalidateOnAnimation();
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void forceCircleGlass(View view) {
        forceGlassRadius(view, Glass.ROUND);
    }

    private static void applyUnifiedOutline(View v) {
        if (v == null) return;
        final boolean isSlider = (v instanceof Slider)
                || (v instanceof FrameLayout fg && fg.getChildCount() > 0 && fg.getChildAt(0) instanceof Slider);
        v.setClipToOutline(true);
        v.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                int w = view.getWidth();
                int h = view.getHeight();
                float r = isSlider ? proportionalSliderRadius(w, h) : Glass.pillRadius(w, h);
                outline.setRoundRect(0, 0, w, h, r);
            }
        });
        v.invalidateOutline();
    }

    private static void forceUnifiedGlass(View view) {
        if (view != null) {
            GlassEffects.ensureLoaded(view.getContext());
            applyUnifiedOutline(view);
            if (view.getParent() instanceof FrameLayout host) {
                applyUnifiedOutline(host);
            }
        }
        float r = (view instanceof Slider) ? Glass.PROPORTIONAL : -1.0f;
        forceGlassRadius(view, r);
    }

    private static void forceGlassRadius(View view, float radius) {
        if (view == null) return;
        SLIDER_CLIP_RADIUS.remove(view);
        Drawable bg = view.getBackground();
        if (bg instanceof Glass g) {
            syncGlassBounds(g, radius);
        }
        try {
            Object innerGlass = XposedHelpers.getObjectField(view, "glass");
            if (innerGlass instanceof Glass g && g != bg) {
                syncGlassBounds(g, radius);
            }
        } catch (Throwable ignored) {
        }
        try {
            java.lang.reflect.Field fgField = XposedHelpers.findFieldIfExists(view.getClass(), "fillGlass");
            if (fgField != null) {
                Object fgObj = fgField.get(view);
                if (fgObj instanceof Glass fg && fg != bg) {
                    syncGlassBounds(fg, radius);
                }
            }
        } catch (Throwable ignored) {
        }
        view.invalidate();
    }

    private static void detach(View view) {
        if (view == null) return;
        ViewParent parent = view.getParent();
        if (parent instanceof ViewGroup vg) {
            vg.removeView(view);
        }
    }

    private static SheetState stateOf(Object sheet) {
        SheetState s = SHEET_STATES.get(sheet);
        if (s == null) {
            s = new SheetState();
            SHEET_STATES.put(sheet, s);
        }
        return s;
    }

    private static void showToast(TextView toast, Runnable[] hideSlot, String text) {
        if (toast == null) return;
        if (hideSlot[0] != null) {
            toast.removeCallbacks(hideSlot[0]);
        }
        toast.setText(text);
        toast.setVisibility(View.VISIBLE);
        toast.animate().cancel();
        toast.setAlpha(0.0f);
        toast.animate().alpha(1.0f).setDuration(150L).start();
        hideSlot[0] = () -> toast.animate().alpha(0.0f).setDuration(220L).withEndAction(() -> toast.setVisibility(View.INVISIBLE)).start();
        toast.postDelayed(hideSlot[0], 1700L);
    }

    private static void detectAudioOutput(Context context, SheetState state) {
        boolean earphones = false;
        String name = "This phone";
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                AudioDeviceInfo[] devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
                for (AudioDeviceInfo d : devices) {
                    int type = d.getType();
                    if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                            || type == AudioDeviceInfo.TYPE_BLE_HEADSET
                            || type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                            || type == AudioDeviceInfo.TYPE_USB_HEADSET
                            || type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                            || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES) {
                        earphones = true;
                        CharSequence prod = d.getProductName();
                        if (!TextUtils.isEmpty(prod) && !prod.toString().equalsIgnoreCase(Build.MODEL)) {
                            name = prod.toString();
                        } else {
                            name = (type == AudioDeviceInfo.TYPE_WIRED_HEADSET || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
                                    ? "Headphones" : "Earphones";
                        }
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        state.earphonesConnected = earphones;
        state.activeOutputName = name;
    }

    private static void styleActionColumnText(View col, Panel panel) {
        if (!(col instanceof ViewGroup vg)) return;
        int labelIdx = 0;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View child = vg.getChildAt(i);
            if (child instanceof TextView tv) {
                if (labelIdx == 0) {
                    tv.setTextSize(12.0f);
                    tv.setTextColor(0xFFFFFFFF);
                    tv.setGravity(Gravity.CENTER);
                    tv.setMaxLines(2);
                    tv.setIncludeFontPadding(false);
                    if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                        lp.topMargin = panel.dp(8.0f);
                        tv.setLayoutParams(lp);
                    }
                } else {
                    tv.setTextSize(11.0f);
                    tv.setTextColor(0xB3FFFFFF);
                    tv.setGravity(Gravity.CENTER);
                    tv.setIncludeFontPadding(false);
                    if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                        lp.topMargin = panel.dp(2.0f);
                        tv.setLayoutParams(lp);
                    }
                }
                labelIdx++;
            }
        }
    }

    private static LinearLayout buildLabeledCircleColumn(
            Context ctx, Panel panel, View discView, String title, TextView subView) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setClipChildren(false);
        detach(discView);
        forceUnifiedGlass(discView);
        col.addView(discView, new LinearLayout.LayoutParams(panel.dp(58.0f), panel.dp(58.0f)));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(12.0f);
        titleTv.setTextColor(0xFFFFFFFF);
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setMaxLines(2);
        titleTv.setIncludeFontPadding(false);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = panel.dp(8.0f);
        col.addView(titleTv, tLp);

        detach(subView);
        subView.setTextSize(11.0f);
        subView.setTextColor(0xB3FFFFFF);
        subView.setGravity(Gravity.CENTER);
        subView.setIncludeFontPadding(false);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = panel.dp(2.0f);
        col.addView(subView, sLp);
        return col;
    }

    private static boolean isSamsungBudsActive(Context ctx) {
        try {
            return Settings.System.getInt(ctx.getContentResolver(), "buds_enable", 0) == 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isPackageInstalled(Context ctx, String pkg) {
        try {
            return ctx.getPackageManager().getLaunchIntentForPackage(pkg) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String getAppLabel(Context ctx, String pkg) {
        if (TextUtils.isEmpty(pkg)) return null;
        try {
            PackageManager pm = ctx.getPackageManager();
            if (pm.getLaunchIntentForPackage(pkg) == null) return null;
            CharSequence label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0));
            return TextUtils.isEmpty(label) ? pkg : label.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void updateNoiseButton(Context ctx, SheetState state) {
        if (state.noiseBtn == null || state.noiseGlass == null || state.noiseIcon == null || state.noiseSub == null) {
            return;
        }
        GlassEffects.ensureLoaded(ctx);
        String chosen = GlassEffects.earbudsAppPkg;
        String chosenLabel = getAppLabel(ctx, chosen);
        if (chosenLabel != null) {
            state.noiseGlass.setLevel(0.0f);
            state.noiseIcon.setImageDrawable(Icons.of(ICON_ANC));
            state.noiseIcon.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
            state.noiseSub.setText(chosenLabel);
            forceUnifiedGlass(state.noiseBtn);
            return;
        }
        if (!isSamsungBudsActive(ctx)) {
            state.noiseGlass.setLevel(0.0f);
            state.noiseIcon.setImageDrawable(Icons.of(ICON_ANC));
            state.noiseIcon.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
            state.noiseSub.setText(isPackageInstalled(ctx, "com.heytap.headset") ? "HeyMelody" : "Controls");
            forceUnifiedGlass(state.noiseBtn);
            return;
        }
        boolean active = state.noiseMode != 0;
        state.noiseGlass.setLevel(active ? 1.0f : 0.0f);
        state.noiseIcon.setImageDrawable(Icons.of(state.noiseMode == 2 ? ICON_TRANSPARENCY : ICON_ANC));
        state.noiseIcon.setImageTintList(ColorStateList.valueOf(active ? 0xFF1565C0 : 0xFFFFFFFF));
        state.noiseSub.setText(state.noiseMode == 1 ? "ANC" : (state.noiseMode == 2 ? "Transparency" : "Off"));
        forceUnifiedGlass(state.noiseBtn);
    }

    private static void openEarbudsCompanion(Panel panel, Context ctx) {
        GlassEffects.ensureLoaded(ctx);
        PackageManager pm = ctx.getPackageManager();
        String chosen = GlassEffects.earbudsAppPkg;
        if (!TextUtils.isEmpty(chosen)) {
            try {
                Intent launch = pm.getLaunchIntentForPackage(chosen);
                if (launch != null) {
                    panel.startSettings(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        for (String pkg : new String[]{"com.heytap.headset", "com.samsung.accessory.budsunitemgr"}) {
            try {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    panel.startSettings(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        panel.startSettings(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private static void sendSamsungNoiseControl(Context ctx, int mode) {
        try {
            if (isSamsungBudsActive(ctx)) {
                Intent intent = new Intent("com.samsung.accessory.hearablemgr.ACTION_NOISE_CONTROL_CHANGE");
                intent.putExtra("noise_control_mode", mode);
                intent.setPackage("com.samsung.accessory.budsunitemgr");
                ctx.sendBroadcast(intent);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hookColorOs17Popups() {
        try {
            Class<?> sheetCls = XposedHelpers.findClassIfExists("dev.colorcc.Panel$Sheet", Panel.class.getClassLoader());
            if (sheetCls == null) return;

            // Keep 328dp card width for bare ColorOS 17 popups (Brightness & Volume) and 292dp for tile sheets.
            XposedHelpers.findAndHookMethod(sheetCls, "bare", boolean.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    boolean bare = (boolean) param.args[0];
                    View card = (View) XposedHelpers.getObjectField(param.thisObject, "card");
                    Panel panel = (Panel) XposedHelpers.getObjectField(param.thisObject, "this$0");
                    if (card != null && panel != null && card.getLayoutParams() != null) {
                        card.getLayoutParams().width = bare ? panel.dp(328.0f) : panel.dp(292.0f);
                        card.requestLayout();
                    }
                }
            });

            // Restyle Brightness long-press popup to ColorOS 17:
            // Top toast slot -> Sun icon -> "Brightness" (live % on drag) -> 108x264 capsule -> 3-circle row.
            XposedHelpers.findAndHookMethod(sheetCls, "openBrightness", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object sheet = param.thisObject;
                    Panel panel = (Panel) XposedHelpers.getObjectField(sheet, "this$0");
                    SheetState state = stateOf(sheet);
                    Context ctx = ((View) sheet).getContext();

                    LinearLayout extras = (LinearLayout) XposedHelpers.getObjectField(sheet, "extras");
                    Slider level = (Slider) XposedHelpers.getObjectField(sheet, "level");
                    View adaptive = (View) XposedHelpers.getObjectField(sheet, "adaptive");
                    View dark = (View) XposedHelpers.getObjectField(sheet, "dark");
                    View eyeComfort = (View) XposedHelpers.getObjectField(sheet, "eyeComfort");

                    if (!state.brightnessRestyled && extras != null && adaptive != null && dark != null && eyeComfort != null) {
                        state.brightnessRestyled = true;

                        // Insert top status toast slot without shifting layout when visible/invisible.
                        TextView toast = new TextView(ctx);
                        toast.setTextSize(13.0f);
                        toast.setTextColor(0xCCFFFFFF);
                        toast.setGravity(Gravity.CENTER);
                        toast.setVisibility(View.INVISIBLE);
                        toast.setIncludeFontPadding(false);
                        LinearLayout.LayoutParams toastLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        toastLp.bottomMargin = panel.dp(8.0f);
                        extras.addView(toast, 0, toastLp);
                        state.brightnessToast = toast;

                        // Title is now at index 2 (0=toast, 1=sun, 2=title).
                        if (extras.getChildCount() > 2 && extras.getChildAt(2) instanceof TextView titleTv) {
                            titleTv.setTextSize(17.0f);
                            titleTv.setTextColor(0xFFFFFFFF);
                            titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                            state.brightnessTitle = titleTv;
                        }

                        // Resize slider capsule to ColorOS 17 proportions (108x264dp).
                        if (level != null) {
                            View host = (View) level.getParent();
                            if (host != null && host.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                                lp.width = panel.dp(108.0f);
                                lp.height = panel.dp(264.0f);
                                lp.topMargin = panel.dp(22.0f);
                                host.setLayoutParams(lp);
                            }
                            forceUnifiedGlass(level);
                        }

                        // Merge Eye comfort into row1 and hide row2 (Extra brightness).
                        View adaptiveCol = (View) adaptive.getParent();
                        View darkCol = (View) dark.getParent();
                        View eyeCol = (View) eyeComfort.getParent();
                        LinearLayout row1 = (LinearLayout) adaptiveCol.getParent();
                        LinearLayout row2 = (LinearLayout) eyeCol.getParent();

                        detach(eyeCol);
                        row2.setVisibility(View.GONE);
                        row1.addView(eyeCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
                        if (row1.getLayoutParams() instanceof LinearLayout.LayoutParams rowLp) {
                            rowLp.topMargin = panel.dp(32.0f);
                            row1.setLayoutParams(rowLp);
                        }

                        for (View col : new View[]{adaptiveCol, darkCol, eyeCol}) {
                            styleActionColumnText(col, panel);
                        }
                    }

                    forceUnifiedGlass(adaptive);
                    forceUnifiedGlass(dark);
                    forceUnifiedGlass(eyeComfort);
                    if (level != null) forceUnifiedGlass(level);
                    if (state.brightnessTitle != null) {
                        state.brightnessTitle.setText(panel.word("brightness", new Object[0]));
                    }
                    if (state.brightnessToast != null) {
                        state.brightnessToast.setVisibility(View.INVISIBLE);
                    }
                }
            });

            // Live brightness percentage while dragging.
            XposedHelpers.findAndHookMethod(sheetCls, "newStep5", float.class, boolean.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    boolean fromUser = (boolean) param.args[1];
                    if (!fromUser) return;
                    Object sheet = param.thisObject;
                    SheetState state = stateOf(sheet);
                    Panel panel = (Panel) XposedHelpers.getObjectField(sheet, "this$0");
                    if (state.brightnessTitle == null) return;
                    float f = (float) param.args[0];
                    state.brightnessTitle.setText(Math.round(Logic.clamp(f) * 100.0f) + "%");
                    if (state.brightnessTitleReset != null) {
                        state.brightnessTitle.removeCallbacks(state.brightnessTitleReset);
                    }
                    state.brightnessTitleReset = () -> {
                        if (state.brightnessTitle != null) {
                            state.brightnessTitle.setText(panel.word("brightness", new Object[0]));
                        }
                    };
                    state.brightnessTitle.postDelayed(state.brightnessTitleReset, 900L);
                }
            });

            // Brightness toggle toasts (Auto brightness, Dark mode, Eye comfort).
            XposedHelpers.findAndHookMethod(sheetCls, "newStep7", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    SheetState state = stateOf(param.thisObject);
                    boolean on = XposedHelpers.getBooleanField(param.thisObject, "adaptiveOn");
                    Runnable[] slot = new Runnable[]{state.brightnessToastHide};
                    showToast(state.brightnessToast, slot, on ? "Auto brightness on" : "Auto brightness off");
                    state.brightnessToastHide = slot[0];
                }
            });
            XposedHelpers.findAndHookMethod(sheetCls, "newStep9", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    SheetState state = stateOf(param.thisObject);
                    boolean on = XposedHelpers.getBooleanField(param.thisObject, "darkOn");
                    Runnable[] slot = new Runnable[]{state.brightnessToastHide};
                    showToast(state.brightnessToast, slot, on ? "Dark mode on" : "Dark mode off");
                    state.brightnessToastHide = slot[0];
                }
            });
            XposedHelpers.findAndHookMethod(sheetCls, "toggleEyeComfort", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    SheetState state = stateOf(param.thisObject);
                    boolean wasOn = XposedHelpers.getBooleanField(param.thisObject, "eyeComfortOn");
                    Runnable[] slot = new Runnable[]{state.brightnessToastHide};
                    showToast(state.brightnessToast, slot, !wasOn ? "Eye comfort on" : "Eye comfort off");
                    state.brightnessToastHide = slot[0];
                }
            });

            // Restyle Volume long-press popup to ColorOS 17:
            // Top toast -> dynamic speaker/earbuds icon -> device name (live % on drag) ->
            // single 108x264 capsule -> circular Silent mode + DND (+ ANC & Transparency when earphones connected).
            XposedHelpers.findAndHookMethod(sheetCls, "openVolumes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object sheet = param.thisObject;
                    Panel panel = (Panel) XposedHelpers.getObjectField(sheet, "this$0");
                    SheetState state = stateOf(sheet);
                    Context ctx = ((View) sheet).getContext();

                    detectAudioOutput(ctx, state);

                    LinearLayout volumes = (LinearLayout) XposedHelpers.getObjectField(sheet, "volumes");
                    ImageView loudIcon = (ImageView) XposedHelpers.getObjectField(sheet, "loudIcon");
                    TextView loudHeading = (TextView) XposedHelpers.getObjectField(sheet, "loudHeading");
                    Slider loud = (Slider) XposedHelpers.getObjectField(sheet, "loud");
                    View silent = (View) XposedHelpers.getObjectField(sheet, "silent");
                    View dndDisc = (View) XposedHelpers.getObjectField(sheet, "dndDisc");

                    if (!state.volumeRestyled && volumes != null && loudIcon != null && loudHeading != null && loud != null) {
                        state.volumeRestyled = true;
                        volumes.removeAllViews();
                        volumes.setOrientation(LinearLayout.VERTICAL);
                        volumes.setGravity(Gravity.CENTER_HORIZONTAL);
                        volumes.setClipChildren(false);

                        TextView toast = new TextView(ctx);
                        toast.setTextSize(13.0f);
                        toast.setTextColor(0xCCFFFFFF);
                        toast.setGravity(Gravity.CENTER);
                        toast.setVisibility(View.INVISIBLE);
                        toast.setIncludeFontPadding(false);
                        LinearLayout.LayoutParams toastLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        toastLp.bottomMargin = panel.dp(8.0f);
                        volumes.addView(toast, toastLp);
                        state.volumeToast = toast;

                        detach(loudIcon);
                        loudIcon.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
                        volumes.addView(loudIcon, new LinearLayout.LayoutParams(panel.dp(44.0f), panel.dp(44.0f)));

                        detach(loudHeading);
                        loudHeading.setTextSize(17.0f);
                        loudHeading.setTextColor(0xFFFFFFFF);
                        loudHeading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                        loudHeading.setGravity(Gravity.CENTER);
                        loudHeading.setMaxLines(1);
                        loudHeading.setEllipsize(TextUtils.TruncateAt.END);
                        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        headLp.topMargin = panel.dp(8.0f);
                        volumes.addView(loudHeading, headLp);

                        detach(loud);
                        loud.setIcon(null);
                        forceUnifiedGlass(loud);
                        LinearLayout.LayoutParams sliderLp = new LinearLayout.LayoutParams(
                                panel.dp(108.0f), panel.dp(264.0f));
                        sliderLp.topMargin = panel.dp(22.0f);
                        volumes.addView(Panel.host(ctx, loud), sliderLp);

                        LinearLayout row = new LinearLayout(ctx);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_HORIZONTAL);
                        row.setClipChildren(false);
                        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        rowLp.topMargin = panel.dp(32.0f);
                        volumes.addView(row, rowLp);
                        state.volumeRow = row;

                        TextView silentSub = (TextView) silent.getTag();
                        state.silentCol = buildLabeledCircleColumn(ctx, panel, silent, "Silent mode", silentSub);
                        row.addView(state.silentCol);

                        TextView dndSub = (TextView) dndDisc.getTag();
                        state.dndCol = buildLabeledCircleColumn(ctx, panel, dndDisc, "Do Not Disturb", dndSub);
                        row.addView(state.dndCol);

                        // Single cycling Noise control circular button (Off -> ANC -> Transparency -> Off),
                        // shown only when earphones/headphones are connected.
                        state.noiseGlass = new Glass(-1.0f, Panel.glassIdle(), -83886081, 0.5f, 0.5f);
                        state.noiseBtn = new FrameLayout(ctx);
                        state.noiseBtn.setBackground(state.noiseGlass);
                        state.noiseBtn.setClickable(true);
                        state.noiseIcon = new ImageView(ctx);
                        state.noiseIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        state.noiseIcon.setImageDrawable(Icons.of(ICON_ANC));
                        state.noiseBtn.addView(state.noiseIcon, new FrameLayout.LayoutParams(panel.dp(22.0f), panel.dp(22.0f), Gravity.CENTER));
                        state.noiseSub = new TextView(ctx);
                        state.noiseSub.setText("Off");
                        state.noiseBtn.setOnClickListener(v -> {
                            panel.feel(v);
                            GlassEffects.ensureLoaded(ctx);
                            boolean hasCustom = getAppLabel(ctx, GlassEffects.earbudsAppPkg) != null;
                            if (!hasCustom && isSamsungBudsActive(ctx)) {
                                state.noiseMode = (state.noiseMode + 1) % 3;
                                sendSamsungNoiseControl(ctx, state.noiseMode);
                                updateNoiseButton(ctx, state);
                                String msg = state.noiseMode == 1 ? "Noise cancellation"
                                        : (state.noiseMode == 2 ? "Transparency mode" : "Noise control off");
                                Runnable[] slot = new Runnable[]{state.volumeToastHide};
                                showToast(state.volumeToast, slot, msg);
                                state.volumeToastHide = slot[0];
                            } else {
                                openEarbudsCompanion(panel, ctx);
                            }
                        });
                        state.noiseBtn.setOnLongClickListener(v -> {
                            openEarbudsCompanion(panel, ctx);
                            return true;
                        });
                        state.noiseCol = buildLabeledCircleColumn(ctx, panel, state.noiseBtn, "Noise control", state.noiseSub);
                        row.addView(state.noiseCol);
                    }

                    if (loudIcon != null) {
                        loudIcon.setImageDrawable(state.earphonesConnected ? Icons.of(ICON_EARBUDS) : Icons.speaker());
                        boolean silentOn = XposedHelpers.getIntField(panel, "shownRingerSlot") == 2;
                        loudIcon.setAlpha(silentOn ? 0.55f : 1.0f);
                        if (!state.earphonesConnected && loudIcon.getDrawable() != null) {
                            float vol = 0.0f;
                            try {
                                Object loudSlider = XposedHelpers.getObjectField(sheet, "loud");
                                if (loudSlider != null) {
                                    vol = XposedHelpers.getFloatField(loudSlider, "value");
                                }
                            } catch (Throwable ignored) {
                            }
                            int levelVal = (silentOn || vol <= 0.001f) ? 0 : Math.max(1500, Math.round(Logic.clamp(vol) * 10000.0f));
                            loudIcon.getDrawable().setLevel(levelVal);
                        }
                    }
                    if (loudHeading != null) {
                        loudHeading.setText(state.activeOutputName);
                    }
                    if (state.noiseCol != null) {
                        state.noiseCol.setVisibility(state.earphonesConnected ? View.VISIBLE : View.GONE);
                    }
                    if (state.silentCol != null && state.dndCol != null) {
                        if (state.earphonesConnected) {
                            for (View c : new View[]{state.silentCol, state.dndCol, state.noiseCol}) {
                                if (c != null) {
                                    c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));
                                }
                            }
                        } else {
                            state.silentCol.setLayoutParams(new LinearLayout.LayoutParams(panel.dp(104.0f), ViewGroup.LayoutParams.WRAP_CONTENT));
                            state.dndCol.setLayoutParams(new LinearLayout.LayoutParams(panel.dp(104.0f), ViewGroup.LayoutParams.WRAP_CONTENT));
                        }
                    }
                    updateNoiseButton(ctx, state);
                    forceUnifiedGlass(silent);
                    forceUnifiedGlass(dndDisc);
                    if (loud != null) forceUnifiedGlass(loud);
                    if (state.volumeToast != null) {
                        state.volumeToast.setVisibility(View.INVISIBLE);
                    }
                }
            });

            XposedHelpers.findAndHookMethod(sheetCls, "newStep3", float.class, boolean.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    stateOf(param.thisObject).volumeDragging = (boolean) param.args[1];
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    stateOf(param.thisObject).volumeDragging = false;
                }
            });

            XposedHelpers.findAndHookMethod(sheetCls, "showLoudness", float.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object sheet = param.thisObject;
                    SheetState state = stateOf(sheet);
                    try {
                        if (!state.earphonesConnected) {
                            ImageView loudIcon = (ImageView) XposedHelpers.getObjectField(sheet, "loudIcon");
                            Panel panel = (Panel) XposedHelpers.getObjectField(sheet, "this$0");
                            boolean silentOn = panel != null && XposedHelpers.getIntField(panel, "shownRingerSlot") == 2;
                            if (loudIcon != null && loudIcon.getDrawable() != null) {
                                float f = (float) param.args[0];
                                int levelVal = (silentOn || f <= 0.001f) ? 0 : Math.max(1500, Math.round(Logic.clamp(f) * 10000.0f));
                                loudIcon.getDrawable().setLevel(levelVal);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    TextView loudHeading = (TextView) XposedHelpers.getObjectField(sheet, "loudHeading");
                    if (loudHeading == null) return;
                    if (state.volumeDragging) {
                        float f = (float) param.args[0];
                        loudHeading.setText(Math.round(Logic.clamp(f) * 100.0f) + "%");
                        if (state.volumeTitleReset != null) {
                            loudHeading.removeCallbacks(state.volumeTitleReset);
                        }
                        state.volumeTitleReset = () -> loudHeading.setText(state.activeOutputName);
                        loudHeading.postDelayed(state.volumeTitleReset, 900L);
                    } else {
                        loudHeading.setText(state.activeOutputName);
                    }
                }
            });

            XposedHelpers.findAndHookMethod(sheetCls, "toggleSilent", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object sheet = param.thisObject;
                    Panel panel = (Panel) XposedHelpers.getObjectField(sheet, "this$0");
                    SheetState state = stateOf(sheet);
                    boolean silentOn = XposedHelpers.getIntField(panel, "shownRingerSlot") == 2;
                    ImageView loudIcon = (ImageView) XposedHelpers.getObjectField(sheet, "loudIcon");
                    if (loudIcon != null) {
                        loudIcon.setAlpha(silentOn ? 0.55f : 1.0f);
                        if (!state.earphonesConnected && loudIcon.getDrawable() != null) {
                            float vol = 0.0f;
                            try {
                                Object loudSlider = XposedHelpers.getObjectField(sheet, "loud");
                                if (loudSlider != null) {
                                    vol = XposedHelpers.getFloatField(loudSlider, "value");
                                }
                            } catch (Throwable ignored) {
                            }
                            int levelVal = (silentOn || vol <= 0.001f) ? 0 : Math.max(1500, Math.round(Logic.clamp(vol) * 10000.0f));
                            loudIcon.getDrawable().setLevel(levelVal);
                        }
                    }
                    Runnable[] slot = new Runnable[]{state.volumeToastHide};
                    showToast(state.volumeToast, slot, silentOn ? "Silent mode on" : "Silent mode off");
                    state.volumeToastHide = slot[0];
                }
            });

            XposedHelpers.findAndHookMethod(sheetCls, "toggleDnd", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object sheet = param.thisObject;
                    SheetState state = stateOf(sheet);
                    boolean dndOn = false;
                    try {
                        dndOn = (boolean) XposedHelpers.callMethod(sheet, "dndOn");
                    } catch (Throwable ignored) {
                    }
                    Runnable[] slot = new Runnable[]{state.volumeToastHide};
                    showToast(state.volumeToast, slot, dndOn ? "Do Not Disturb on" : "Do Not Disturb off");
                    state.volumeToastHide = slot[0];
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void hookMediaArtTintCorner() {
        try {
            Class<?> artTint = XposedHelpers.findClassIfExists("dev.colorcc.Panel$ArtTint", Panel.class.getClassLoader());
            if (artTint == null) return;
            XposedHelpers.findAndHookMethod(artTint, "draw", Canvas.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    RectF box = (RectF) XposedHelpers.getObjectField(param.thisObject, "box");
                    if (box != null && !box.isEmpty()) {
                        XposedHelpers.setFloatField(param.thisObject, "corner", Glass.pillRadius(box.width(), box.height()));
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void hookPanelSubmenuBlur() {
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "scrim", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(new GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{0x4A000000, 0x34000000, 0x4A000000}));
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "backdrop", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object panel = param.thisObject;
                    float sheetBack = XposedHelpers.getFloatField(panel, "sheetBack");
                    float playerBack = XposedHelpers.getFloatField(panel, "playerBack");
                    View content = (View) XposedHelpers.getObjectField(panel, "content");
                    if (content == null) return;
                    float f = Math.max(0.0f, Math.min(1.0f, Math.max(sheetBack, playerBack)));
                    content.setAlpha(Math.max(0.0f, 1.0f - Math.max(sheetBack * 1.25f, playerBack * 1.15f)));
                    float density = content.getResources().getDisplayMetrics().density;
                    int r = Math.round(28.0f * density * f);
                    Integer prev = CONTENT_BLUR.get(content);
                    if (prev == null || prev != r) {
                        CONTENT_BLUR.put(content, r);
                        content.setRenderEffect(r >= 1
                                ? RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                                : null);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static boolean isWideCard(View card, View texts) {
        if (card.getWidth() > 0 && card.getHeight() > 0) {
            return card.getWidth() > card.getHeight() * 1.3f;
        }
        return texts == null || texts.getVisibility() == View.VISIBLE;
    }

    private static void openSettingsOrApp(Object panelObj, Object tile, View view) {
        if (!(panelObj instanceof Panel panel) || tile == null) return;
        if (TileLongPressHelper.handleLongPress(panel, tile, view)) {
            return;
        }
        try {
            Object intentObj = XposedHelpers.callMethod(tile, "getLongClickIntent", new Object[0]);
            if (intentObj instanceof Intent intent) {
                panel.startSettings(new Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            String spec = String.valueOf(XposedHelpers.callMethod(tile, "getTileSpec", new Object[0])).toLowerCase();
            if (spec.contains("wifi")) {
                panel.startSettings(new Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (spec.contains("bluetooth") || "bt".equals(spec)) {
                panel.startSettings(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (spec.contains("data") || spec.contains("mobile")) {
                panel.startSettings(new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hookWideTileInteractions() {
        try {
            Class<?> cardCls = XposedHelpers.findClassIfExists("dev.colorcc.Panel$Card", Panel.class.getClassLoader());
            if (cardCls != null) {
                XposedHelpers.findAndHookMethod(cardCls, "bind", Object.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        final View card = (View) param.thisObject;
                        final Object panel = XposedHelpers.getObjectField(card, "this$0");
                        final View disc = (View) XposedHelpers.getObjectField(card, "disc");
                        final View texts = (View) XposedHelpers.getObjectField(card, "texts");
                        final Object tile = param.args[0];
                        if (panel == null || disc == null || tile == null) return;

                        boolean wide = isWideCard(card, texts);
                        disc.setClickable(wide);
                        disc.setLongClickable(wide);

                        disc.setOnClickListener(v -> {
                            if (isWideCard(card, texts)) {
                                XposedHelpers.callMethod(panel, "guard", (Runnable) () ->
                                        XposedHelpers.callMethod(tile, "click", (Object) null));
                            }
                        });
                        disc.setOnLongClickListener(v -> {
                            if (!isWideCard(card, texts)) return false;
                            XposedHelpers.callMethod(panel, "guard", (Runnable) () ->
                                    openSettingsOrApp(panel, tile, card));
                            return true;
                        });
                        card.setOnClickListener(v -> XposedHelpers.callMethod(panel, "guard", (Runnable) () -> {
                            if (isWideCard(card, texts)) {
                                String spec = String.valueOf(XposedHelpers.callMethod(tile, "getTileSpec", new Object[0]));
                                if (Logic.menu(spec) != 0) {
                                    Object sheet = XposedHelpers.getObjectField(panel, "sheet");
                                    if (sheet != null) {
                                        XposedHelpers.callMethod(sheet, "open", tile, card);
                                        return;
                                    }
                                }
                                openSettingsOrApp(panel, tile, card);
                            } else {
                                XposedHelpers.callMethod(tile, "click", (Object) null);
                            }
                        }));
                        card.setOnLongClickListener(v -> {
                            XposedHelpers.callMethod(panel, "guard", (Runnable) () -> {
                                if (isWideCard(card, texts)) {
                                    openSettingsOrApp(panel, tile, card);
                                } else {
                                    String spec = String.valueOf(XposedHelpers.callMethod(tile, "getTileSpec", new Object[0]));
                                    if (Logic.menu(spec) != 0) {
                                        Object sheet = XposedHelpers.getObjectField(panel, "sheet");
                                        if (sheet != null) {
                                            XposedHelpers.callMethod(sheet, "open", tile, card);
                                            return;
                                        }
                                    }
                                    openSettingsOrApp(panel, tile, card);
                                }
                            });
                            return true;
                        });
                    }
                });
            }
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "wireTileStep76", Object.class, View.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    View view = (View) param.args[1];
                    if (view != null && view.getWidth() > view.getHeight() * 1.3f) {
                        openSettingsOrApp(param.thisObject, param.args[0], view);
                        param.setResult(null);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static boolean isKeyguardLocked(View view) {
        try {
            KeyguardManager km = (KeyguardManager) view.getContext().getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void hookNotifTopPadding(ClassLoader classLoader) {
        try {
            Class<?> nssl = XposedHelpers.findClassIfExists(
                    "com.android.systemui.statusbar.notification.stack.NotificationStackScrollLayout",
                    classLoader);
            if (nssl == null) return;
            XposedBridge.hookAllMethods(nssl, "setTopPadding", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args == null || param.args.length < 1 || !(param.args[0] instanceof Integer top)) return;
                    View stack = (View) param.thisObject;
                    if (isKeyguardLocked(stack)) return;
                    int desired = StatusBarTransitionHelper.getDesiredStackTopPadding(stack);
                    if (desired > 0 && top > desired) {
                        param.args[0] = desired;
                    }
                }
            });
            XposedBridge.hookAllMethods(nssl, "updateTopPadding", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View stack = (View) param.thisObject;
                    if (isKeyguardLocked(stack)) return;
                    int desired = StatusBarTransitionHelper.getDesiredStackTopPadding(stack);
                    if (desired <= 0) return;
                    try {
                        int cur = (Integer) XposedHelpers.callMethod(stack, "getTopPadding");
                        if (cur > desired + 2) {
                            XposedHelpers.callMethod(stack, "setTopPadding", desired, false);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            XposedBridge.hookAllMethods(nssl, "onLayout", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View stack = (View) param.thisObject;
                    if (isKeyguardLocked(stack)) return;
                    int desired = StatusBarTransitionHelper.getDesiredStackTopPadding(stack);
                    if (desired <= 0) return;
                    try {
                        int cur = (Integer) XposedHelpers.callMethod(stack, "getTopPadding");
                        if (cur > desired + 2) {
                            XposedHelpers.callMethod(stack, "setTopPadding", desired, false);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void hookNoSliderOpenJump() {
        try {
            XposedHelpers.findAndHookMethod(Panel.class, "openNow", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    lastPanelOpenAt = SystemClock.uptimeMillis();
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Slider.class, "setValue", float.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    View slider = (View) param.thisObject;
                    if (slider.isPressed()) return;
                    float f = (float) param.args[0];
                    try {
                        Object fillObj = XposedHelpers.getObjectField(slider, "fill");
                        boolean recentlyOpened = (SystemClock.uptimeMillis() - lastPanelOpenAt) < 500L;
                        float curFill = fillObj != null ? (float) XposedHelpers.callMethod(fillObj, "value") : 0.0f;
                        if (recentlyOpened || (curFill <= 0.001f && f > 0.01f)) {
                            float clamped = Logic.clamp(f);
                            XposedHelpers.setFloatField(slider, "value", clamped);
                            if (fillObj != null) XposedHelpers.callMethod(fillObj, "snap", clamped);
                            Object lagObj = XposedHelpers.getObjectField(slider, "surfaceLag");
                            if (lagObj != null) XposedHelpers.callMethod(lagObj, "snap", 0.0f);
                            XposedHelpers.callMethod(slider, "updateA11y");
                            slider.invalidate();
                            param.setResult(null);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static final class ModernSpeakerDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path body = new Path();
        private final RectF arc = new RectF();
        private int color = 0xFFFFFFFF;

        ModernSpeakerDrawable() {
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            clearPaint.setStyle(Paint.Style.STROKE);
            clearPaint.setStrokeCap(Paint.Cap.ROUND);
            clearPaint.setStrokeWidth(3.4f);

            // Sleek rounded speaker body (capsule + smooth cone)
            body.moveTo(3.2f, 9.6f);
            body.quadTo(3.2f, 8.2f, 4.6f, 8.2f);
            body.lineTo(7.4f, 8.2f);
            body.lineTo(11.8f, 4.7f);
            body.quadTo(13.0f, 3.8f, 13.0f, 5.2f);
            body.lineTo(13.0f, 18.8f);
            body.quadTo(13.0f, 20.2f, 11.8f, 19.3f);
            body.lineTo(7.4f, 15.8f);
            body.lineTo(4.6f, 15.8f);
            body.quadTo(3.2f, 15.8f, 3.2f, 14.4f);
            body.close();
        }

        @Override
        public int getIntrinsicWidth() { return 72; }

        @Override
        public int getIntrinsicHeight() { return 72; }

        @Override
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }

        @Override
        protected boolean onLevelChange(int level) {
            invalidateSelf();
            return true;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            int layer = canvas.saveLayer(b.left, b.top, b.right, b.bottom, null);
            canvas.translate(b.left, b.top);
            canvas.scale(b.width() / 24.0f, b.height() / 24.0f);

            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(body, paint);

            int lvl = getLevel();
            if (lvl <= 10) {
                canvas.drawLine(3.8f, 3.8f, 20.2f, 20.2f, clearPaint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(2.0f);
                paint.setAlpha(color >>> 24);
                canvas.drawLine(3.8f, 3.8f, 20.2f, 20.2f, paint);
            } else {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(1.9f);
                float norm = Math.max(0.0f, Math.min(1.0f, lvl / 10000.0f));
                float waves = norm * 3.0f;
                int baseAlpha = color >>> 24;
                for (int i = 0; i < 3; i++) {
                    float w = Math.max(0.0f, Math.min(1.0f, waves - i));
                    if (w <= 0.02f) break;
                    paint.setAlpha(Math.round(baseAlpha * (0.35f + 0.65f * w)));
                    float r = 4.2f + (i * 2.8f);
                    arc.set(12.2f - r, 12.0f - r, 12.2f + r, 12.0f + r);
                    canvas.drawArc(arc, -42.0f, 84.0f, false, paint);
                }
            }
            canvas.restoreToCount(layer);
        }

        @Override
        public void setTintList(ColorStateList tint) {
            if (tint != null) {
                color = tint.getDefaultColor();
                invalidateSelf();
            }
        }

        @Override
        public void setAlpha(int alpha) {
            color = (alpha << 24) | (color & 0x00FFFFFF);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }
    }

    private static void hookModernSpeakerIcon() {
        try {
            XposedHelpers.findAndHookMethod(Icons.class, "speaker", new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) {
                    return new ModernSpeakerDrawable();
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void restylePlayerTree(View v) {
        if (v == null) return;
        if (v.getBackground() instanceof Glass) {
            forceUnifiedGlass(v);
        }
        if (v instanceof ViewGroup vg) {
            for (int i = 0; i < vg.getChildCount(); i++) {
                restylePlayerTree(vg.getChildAt(i));
            }
        }
    }

    private static void hookExpandedPlayerCorner() {
        try {
            Class<?> playerCls = XposedHelpers.findClassIfExists("dev.colorcc.Panel$Player", Panel.class.getClassLoader());
            if (playerCls == null) return;
            XposedBridge.hookAllMethods(playerCls, "open", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!(param.thisObject instanceof View playerView)) return;
                    try {
                        GlassEffects.ensureLoaded(playerView.getContext());
                        View card = (View) XposedHelpers.getObjectField(playerView, "card");
                        View cover = (View) XposedHelpers.getObjectField(playerView, "cover");
                        if (card != null) {
                            restylePlayerTree(card);
                            if (card.getBackground() instanceof Glass g) {
                                g.invalidateSelf();
                            }
                            card.setClipToOutline(true);
                            card.setOutlineProvider(new android.view.ViewOutlineProvider() {
                                @Override
                                public void getOutline(View v, android.graphics.Outline outline) {
                                    float pr = Glass.pillRadius(v.getWidth(), v.getHeight());
                                    float fromH = 0.0f;
                                    float fromS = 1.0f;
                                    float grown = 1.0f;
                                    try {
                                        fromH = XposedHelpers.getFloatField(playerView, "fromHeight");
                                        fromS = XposedHelpers.getFloatField(playerView, "fromScale");
                                        grown = XposedHelpers.getFloatField(playerView, "grown");
                                    } catch (Throwable ignored) {
                                    }
                                    int h = Math.max(1, Math.round(fromH + ((v.getHeight() - fromH) * grown)));
                                    float scale = Math.max(0.05f, fromS + ((1.0f - fromS) * grown));
                                    outline.setRoundRect(0, 0, v.getWidth(), h, pr / scale);
                                }
                            });
                            card.invalidateOutline();
                        }
                        if (cover != null) {
                            float density = cover.getResources().getDisplayMetrics().density;
                            cover.setClipToOutline(true);
                            cover.setOutlineProvider(new android.view.ViewOutlineProvider() {
                                @Override
                                public void getOutline(View v, android.graphics.Outline outline) {
                                    float r = NotifCards.radius <= 0 ? 0.0f
                                            : Math.max(0.0f, Glass.pillRadius(v.getWidth(), v.getHeight()) - (6.0f * density));
                                    outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                                }
                            });
                            cover.invalidateOutline();
                            if (cover.getForeground() instanceof GradientDrawable gd) {
                                float r = NotifCards.radius <= 0 ? 0.0f
                                        : Math.max(0.0f, Glass.pillRadius(cover.getWidth(), cover.getHeight()) - (6.0f * density));
                                gd.setCornerRadius(r);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }
}
