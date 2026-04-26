package com.techheroes.de_addict_me.ui.screens.active

import androidx.lifecycle.ViewModel
import com.techheroes.de_addict_me.domain.model.JammerState
import com.techheroes.de_addict_me.service.blocker.SessionController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ActiveSessionViewModel @Inject constructor(
    sessionController: SessionController,
) : ViewModel() {
    val state: StateFlow<JammerState> = sessionController.state
}
