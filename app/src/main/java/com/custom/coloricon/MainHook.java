package com.custom.coloricon;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        try {
            Class<?> statusBarIconViewClass = XposedHelpers.findClass(
                    "com.android.systemui.statusbar.StatusBarIconView",
                    lpparam.classLoader
            );

            XposedBridge.hookAllMethods(statusBarIconViewClass, "set", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length == 0 || param.args[0] == null) return;

                    Object statusBarIcon = param.args[0];
                    ImageView iconView = (ImageView) param.thisObject;

                    try {
                        String pkgName = (String) XposedHelpers.getObjectField(statusBarIcon, "pkg");
                        if (pkgName == null || "com.android.systemui".equals(pkgName) || "android".equals(pkgName)) {
                            return;
                        }

                        Context context = iconView.getContext();
                        PackageManager pm = context.getPackageManager();
                        Drawable appIcon = pm.getApplicationIcon(pkgName);

                        if (appIcon != null) {
                            iconView.clearColorFilter();
                            iconView.setImageTintList(null);
                            iconView.setImageDrawable(appIcon);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });

            XposedBridge.hookAllMethods(statusBarIconViewClass, "updateIconColor", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        Object statusBarIcon = XposedHelpers.getObjectField(param.thisObject, "mIcon");
                        if (statusBarIcon != null) {
                            String pkgName = (String) XposedHelpers.getObjectField(statusBarIcon, "pkg");
                            if (pkgName != null && !"com.android.systemui".equals(pkgName) && !"android".equals(pkgName)) {
                                ImageView iconView = (ImageView) param.thisObject;
                                iconView.clearColorFilter();
                                iconView.setImageTintList(null);
                                param.setResult(null);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });

        } catch (Throwable t) {
            XposedBridge.log("ColorStatusIcon Hook Error: " + t.getMessage());
        }
    }
}
