package com.samev1ultra.driveos.core.settings

enum class BuiltInShortcut(
    val id: String,
    val label: String,
    val subtitle: String
) {
    OBD2("builtin:obd2", "OBD2", "ELM327 adapter & live ECU gauges"),
    VEHICLE("builtin:vehicle", "Vehicle", "Vehicle profiles, fuel & service log"),
    CONTROLS("builtin:controls", "System Controls", "Brightness, Wi-Fi, Bluetooth & audio"),
    DIAGNOSTICS("builtin:diagnostics", "Diagnostics", "Headunit hardware & system status"),
    DRIVING("builtin:driving", "Driving Cluster", "Full-screen digital gauges & trips"),
    WEATHER("builtin:weather", "Weather", "Local forecast & conditions")
}

object QuickAccessLogic {
    const val SLOT_COUNT = 4
    private const val APP_PREFIX = "app:"

    val DEFAULT_SLOTS: List<String> = listOf(
        BuiltInShortcut.OBD2.id,
        BuiltInShortcut.VEHICLE.id,
        BuiltInShortcut.CONTROLS.id,
        BuiltInShortcut.DIAGNOSTICS.id
    )

    fun appSlotId(packageName: String): String = "$APP_PREFIX${packageName.trim()}"

    fun extractAppPackage(slotId: String): String? {
        if (!slotId.startsWith(APP_PREFIX)) return null
        return slotId.removePrefix(APP_PREFIX).takeIf { it.isNotBlank() }
    }

    fun resolveBuiltIn(slotId: String): BuiltInShortcut? {
        return BuiltInShortcut.entries.firstOrNull { it.id == slotId }
    }

    fun parseSlots(raw: String?): List<String> {
        if (raw == null) return DEFAULT_SLOTS
        val parts = raw.split("|", limit = SLOT_COUNT)
        val seen = HashSet<String>()
        return List(SLOT_COUNT) { idx ->
            val candidate = parts.getOrNull(idx)?.trim().orEmpty()
            if (candidate.isBlank()) {
                ""
            } else {
                val validId = resolveBuiltIn(candidate) != null || extractAppPackage(candidate) != null
                if (validId && seen.add(candidate)) candidate else ""
            }
        }
    }

    fun serializeSlots(slots: List<String>): String {
        val normalized = normalize(slots)
        return normalized.joinToString("|")
    }

    fun assignSlot(slots: List<String>, slotIndex: Int, targetId: String): List<String> {
        val normalized = normalize(slots).toMutableList()
        if (slotIndex !in 0 until SLOT_COUNT) return normalized
        val trimmed = targetId.trim()
        if (trimmed.isBlank()) {
            normalized[slotIndex] = ""
            return normalized
        }
        val existingIdx = normalized.indexOf(trimmed)
        if (existingIdx != -1 && existingIdx != slotIndex) {
            // Prevent assigning the same app or shortcut to multiple Home positions
            return normalized
        }
        normalized[slotIndex] = trimmed
        return normalized
    }

    fun removeSlot(slots: List<String>, slotIndex: Int): List<String> {
        val normalized = normalize(slots).toMutableList()
        if (slotIndex in 0 until SLOT_COUNT) {
            normalized[slotIndex] = ""
        }
        return normalized
    }

    fun resetDefaults(): List<String> = DEFAULT_SLOTS

    fun normalize(slots: List<String>): List<String> {
        val seen = HashSet<String>()
        return List(SLOT_COUNT) { idx ->
            val value = slots.getOrNull(idx)?.trim().orEmpty()
            if (value.isNotBlank() && seen.add(value)) value else ""
        }
    }
}
