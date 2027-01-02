/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.os.UserManager
import android.widget.ImageView
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settings.users.UserSettings
import com.android.settingslib.Utils
import com.android.settingslib.utils.ThreadUtils

/**
 * The card with the name and picture of the user, which One UI has at the top of the first page.
 * It opens the page where both can be changed.
 */
class AccountCardPreference(context: Context) : Preference(context) {

    private var name: CharSequence? = null
    private var picture: Drawable? = null

    init {
        layoutResource = R.layout.look_account_card
        setTitle(R.string.look_account_title)
        fragment = UserSettings::class.java.name
    }

    override fun onAttached() {
        super.onAttached()
        val users = context.getSystemService(UserManager::class.java) ?: return
        ThreadUtils.postOnBackgroundThread {
            val user = users.getUserInfo(UserHandle.myUserId()) ?: return@postOnBackgroundThread
            val icon = Utils.getUserIcon(context, users, user)
            ThreadUtils.postOnMainThread {
                name = user.name
                picture = icon
                notifyChanged()
            }
        }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.requireViewById<TextView>(R.id.look_account_name).text =
            if (name.isNullOrBlank()) title else name
        holder.itemView.requireViewById<ImageView>(R.id.look_account_picture)
            .setImageDrawable(picture)
    }

    companion object {
        private const val PLAY_SERVICES = "com.google.android.gms"

        /**
         * Whether the card has something to open. With the services of Google their own account
         * card is at the same place.
         */
        fun isUseful(context: Context): Boolean =
            UserManager.supportsMultipleUsers() &&
                try {
                    !context.packageManager.getApplicationInfo(PLAY_SERVICES, 0).enabled
                } catch (e: PackageManager.NameNotFoundException) {
                    true
                }
    }
}
