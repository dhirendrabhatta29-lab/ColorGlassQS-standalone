package dev.colorcc.unified;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import dev.colorcc.Glass;
import dev.colorcc.Hook;
import dev.colorcc.compat.XposedBridge;
import dev.colorcc.compat.callbacks.XC_LoadPackage;
import io.github.libxposed.api.XposedInterface;

public final class Start {
    private static final String SUI = "com.android.systemui";
    private static boolean started;

    private Start() {
    }

    public static synchronized void systemUi(XposedInterface xposedInterface, ClassLoader classLoader) {
        if (started) {
            return;
        }
        started = true;
        try {
            String processName = Application.getProcessName();
            if (processName == null || SUI.equals(processName)) {
                XposedInterface xposedInterfaceWrap = Report.wrap(xposedInterface);
                Report.begin(xposedInterfaceWrap, processName == null ? SUI : processName);
                XposedBridge.init(xposedInterfaceWrap);
                Control.preSyncFromModule(xposedInterfaceWrap);
                XC_LoadPackage.LoadPackageParam loadPackageParam = new XC_LoadPackage.LoadPackageParam();
                loadPackageParam.packageName = SUI;
                loadPackageParam.processName = processName == null ? SUI : processName;
                loadPackageParam.classLoader = classLoader;
                new Hook().handleLoadPackage(loadPackageParam);
                xposedInterfaceWrap.log(4, "ColorCC", "control centre started in " + loadPackageParam.processName);
                if (SUI.equals(loadPackageParam.processName)) {
                    Control.install(xposedInterfaceWrap);
                    NotificationBlurFix.install(xposedInterfaceWrap, classLoader);
                    ShadeBlurFix.install(xposedInterfaceWrap, classLoader);
                    NotificationFooterHold.install(xposedInterfaceWrap, classLoader);
                    dev.colorcc.PanelRuntimePatches.install(classLoader);
                    try {
                        Class.forName("dev.colorcc.glyphbar.GlyphbarHook")
                                .getMethod("install", ClassLoader.class)
                                .invoke(null, classLoader);
                    } catch (Throwable t) {
                        xposedInterfaceWrap.log(6, "ColorCC", "glyphbar not installed", t);
                    }
                    new Handler(Looper.getMainLooper()).postDelayed(Glass::prewarm, 1500L);
                }
            }
        } catch (Throwable th) {
            xposedInterface.log(6, "ColorCC", "control centre not started", th);
        }
    }
}
