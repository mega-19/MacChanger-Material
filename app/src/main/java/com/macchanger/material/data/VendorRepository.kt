package com.macchanger.material.data

import android.content.Context

data class VendorOui(val prefix: String, val name: String)

object VendorRepository {

    private var cache: List<VendorOui>? = null
    private var byPrefix: Map<String, String>? = null

    fun load(context: Context): List<VendorOui> {
        cache?.let { return it }
        val loaded = context.applicationContext.assets.open("oui.txt").bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                val split = line.indexOf('\t')
                if (split <= 0) return@mapNotNull null
                val hex = line.substring(0, split).trim().uppercase()
                val name = line.substring(split + 1).trim()
                if (hex.length != 6 || name.isEmpty()) return@mapNotNull null
                VendorOui(hex.chunked(2).joinToString(":"), name)
            }.toList()
        }
        cache = loaded
        byPrefix = loaded.associate { it.prefix to it.name }
        return loaded
    }

    fun nameFor(bssid: String): String {
        val prefix = bssid.take(8).uppercase()
        return byPrefix?.get(prefix) ?: ""
    }
}
