/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

/** Settings in memory, which also remember the order of the writes. */
class FakeSettingStore : SettingStore {
    val values = mutableMapOf<SettingKey, String>()
    val writes = mutableListOf<SettingKey>()

    override fun get(key: SettingKey): String? = values[key]

    override fun put(key: SettingKey, value: String?): Boolean {
        writes += key
        if (value == null) values.remove(key) else values[key] = value
        return true
    }
}
