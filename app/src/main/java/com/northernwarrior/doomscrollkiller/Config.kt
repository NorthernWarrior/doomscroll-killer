package com.northernwarrior.doomscrollkiller

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat

class Config : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey)
    }
}