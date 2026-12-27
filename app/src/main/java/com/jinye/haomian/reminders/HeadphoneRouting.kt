package com.jinye.haomian.reminders

import android.media.AudioDeviceInfo

/**
 * Chooses the listening device reminder audio should follow while headphones are connected.
 * Reminder audio uses the alarm stream (needed for reliable background delivery on Android 17),
 * and the system keeps alarm audio on the speaker even when headphones are plugged in, so the
 * player explicitly prefers the connected headphone-like output instead.
 */
internal object HeadphoneRouting {

    // Direct connections first when several listening devices are connected at once.
    private val PRIORITY_TYPES = listOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    )

    /** Type of the most preferred headphone-like output among [availableTypes], or null if none. */
    fun pickType(availableTypes: Collection<Int>): Int? =
        PRIORITY_TYPES.firstOrNull { it in availableTypes }

    /** Connected headphone-like output device to route reminder audio to, or null if none. */
    fun pickDevice(devices: List<AudioDeviceInfo>): AudioDeviceInfo? {
        val sinks = devices.filter { it.isSink }
        val type = pickType(sinks.map { it.type }) ?: return null
        return sinks.firstOrNull { it.type == type }
    }
}
