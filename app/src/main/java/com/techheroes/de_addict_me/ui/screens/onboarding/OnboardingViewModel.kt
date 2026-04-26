package com.techheroes.de_addict_me.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
) : ViewModel() {

    fun finishOnboarding() {
        viewModelScope.launch { prefs.setOnboardingDone(true) }
    }
}
