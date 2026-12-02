package com.mamm.mammapps.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamm.mammapps.data.logger.Logger
import com.mamm.mammapps.domain.usecases.pin.ChangeParentalPinUseCase
import com.mamm.mammapps.ui.model.uistate.UIState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ParentalPinViewModel @Inject constructor(
    private val changeParentalPinUseCase: ChangeParentalPinUseCase,
    private val logger: Logger
) : ViewModel() {

    companion object {
        private const val TAG = "ParentalPinViewModel"
    }

    private val _uiState = MutableStateFlow<UIState<Unit>>(UIState.Idle)
    val uiState: StateFlow<UIState<Unit>> = _uiState.asStateFlow()

    fun isValidPin(pin: String): Boolean = changeParentalPinUseCase.isValid(pin)

    fun changePin(pin: String, repeatedPin: String) {
        if (_uiState.value == UIState.Loading) return
        viewModelScope.launch {
            _uiState.value = UIState.Loading
            _uiState.value = changeParentalPinUseCase(pin, repeatedPin).fold(
                onSuccess = { UIState.Success(Unit) },
                onFailure = { error ->
                    logger.error(TAG, "changePin error: $error")
                    UIState.Error(throwable = error)
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = UIState.Idle
    }
}
