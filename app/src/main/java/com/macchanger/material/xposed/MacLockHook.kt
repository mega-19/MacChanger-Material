package com.macchanger.material.xposed

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.Collections

/**
 * LSPosed entry point.
 *
 * Android's Wi-Fi HAL writes a MAC address whenever Wi-Fi starts or reconnects,
 * which overwrites the value set by `ip link`. This hook skips those HAL calls so
 * the address applied by MacChanger stays active. It is the same behaviour as
 * MACsposed's "Override MAC Randomization" tile, built into this app.
 */
class MacLockHook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "android" && lpparam.packageName != "system_server") return

        XposedBridge.log("MacChanger: MAC lock loaded in ${lpparam.processName}")

        // Hook immediately when the system class loader already has WifiVendorHal.
        hookVendorHal(lpparam.classLoader)

        // On Samsung, WifiVendorHal is loaded later from WifiService's own
        // PathClassLoader. MACsposed hooks SystemServiceManager.loadClassFromLoader
        // (NOT startService) to get that loader - do the same here.
        hookSystemServiceManager(lpparam.classLoader)
    }

    private fun hookSystemServiceManager(classLoader: ClassLoader) {
        try {
            val clazz = XposedHelpers.findClass(SYSTEM_SERVICE_MANAGER_CLASS, classLoader)
            val method = clazz.declaredMethods.firstOrNull {
                it.name == LOAD_CLASS_METHOD &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0] == String::class.java
            }

            if (method == null) {
                XposedBridge.log("MacChanger: loadClassFromLoader not found on $classLoader")
                return
            }

            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (param.args.getOrNull(0) == WIFI_SERVICE_CLASS) {
                        val wifiLoader = param.args.getOrNull(1) as? ClassLoader
                        if (wifiLoader != null) {
                            XposedBridge.log("MacChanger: caught WifiService class loader")
                            hookVendorHal(wifiLoader)
                        }
                    }
                }
            })
            XposedBridge.log("MacChanger: hooked SystemServiceManager.$LOAD_CLASS_METHOD")
        } catch (t: Throwable) {
            XposedBridge.log("MacChanger: could not hook SystemServiceManager: ${t.message}")
        }
    }

    private fun hookVendorHal(classLoader: ClassLoader) {
        val key = System.identityHashCode(classLoader).toString()
        if (!hookedLoaders.add(key)) return

        try {
            val clazz = XposedHelpers.findClass(WIFI_VENDOR_HAL_CLASS, classLoader)
            val replacement = object : XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam?): Any? = true
            }

            var hooked = 0
            clazz.declaredMethods.forEach { method ->
                if (method.name in MAC_METHODS && method.parameterTypes.size == 2) {
                    try {
                        XposedBridge.hookMethod(method, replacement)
                        hooked++
                    } catch (t: Throwable) {
                        XposedBridge.log("MacChanger: failed to hook ${method.name}: ${t.message}")
                    }
                }
            }

            if (hooked > 0) {
                XposedBridge.log("MacChanger: locked $hooked Wi-Fi MAC setter(s) in $clazz")
            } else {
                XposedBridge.log("MacChanger: WifiVendorHal found but no MAC setter methods matched")
            }
        } catch (t: Throwable) {
            XposedBridge.log("MacChanger: WifiVendorHal not available yet: ${t.message}")
        }
    }

    private companion object {
        const val SYSTEM_SERVICE_MANAGER_CLASS = "com.android.server.SystemServiceManager"
        const val LOAD_CLASS_METHOD = "loadClassFromLoader"
        const val WIFI_SERVICE_CLASS = "com.android.server.wifi.WifiService"
        const val WIFI_VENDOR_HAL_CLASS = "com.android.server.wifi.WifiVendorHal"
        val MAC_METHODS = setOf("setStaMacAddress", "setApMacAddress")
        val hookedLoaders: MutableSet<String> = Collections.synchronizedSet(HashSet<String>())
    }
}
