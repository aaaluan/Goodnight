package com.jinye.haomian.reminders

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadphoneRoutingTest {

    @Test
    fun speakerOnly_returnsNull() {
        assertNull(
            HeadphoneRouting.pickType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE),
            ),
        )
    }

    @Test
    fun emptyList_returnsNull() {
        assertNull(HeadphoneRouting.pickType(emptyList()))
    }

    @Test
    fun wiredHeadsetChosenOverSpeaker() {
        assertEquals(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            HeadphoneRouting.pickType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_WIRED_HEADSET),
            ),
        )
    }

    @Test
    fun bluetoothChosenWhenNoWiredDevice() {
        assertEquals(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            HeadphoneRouting.pickType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP),
            ),
        )
    }

    @Test
    fun wiredPreferredOverUsbAndBluetooth() {
        assertEquals(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            HeadphoneRouting.pickType(
                listOf(
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_USB_DEVICE,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                ),
            ),
        )
    }

    @Test
    fun usbHeadsetsChosenAsWiredSubstitute() {
        assertEquals(
            AudioDeviceInfo.TYPE_USB_DEVICE,
            HeadphoneRouting.pickType(
                listOf(
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_USB_DEVICE,
                ),
            ),
        )
    }

    @Test
    fun bleHeadsetPreferredOverA2dp() {
        assertEquals(
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            HeadphoneRouting.pickType(
                listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET),
            ),
        )
    }

    @Test
    fun scoHeadsetChosenAsLastResort() {
        assertEquals(
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            HeadphoneRouting.pickType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_SCO),
            ),
        )
    }
}
