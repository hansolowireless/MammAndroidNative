package com.mamm.mammapps.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mamm.mammapps.data.logger.Logger
import com.mamm.mammapps.domain.model.exception.SetPinException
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

    fun changePin(pin: String, repeatedPin: String) {
        if (_uiState.value == UIState.Loading) return
        // Los datos mal escritos se avisan sin llamar al servidor
        validate(pin, repeatedPin)?.let { error ->
            _uiState.value = UIState.Error(throwable = error)
            return
        }
        viewModelScope.launch {
            _uiState.value = UIState.Loading
            _uiState.value = changeParentalPinUseCase(pin).fold(
                onSuccess = { UIState.Success(Unit) },
                onFailure = { error ->
                    logger.error(TAG, "changePin error: $error")
                    UIState.Error(throwable = error)
                }
            )
        }
    }

    /** Comprueba el formulario en el orden de los campos; null si está bien. */
    private fun validate(pin: String, repeatedPin: String): SetPinException? = when {
        !changeParentalPinUseCase.isValidFormat(pin) -> SetPinException.InvalidFormat
        pin != repeatedPin -> SetPinException.PinMismatch
        else -> null
    }

    fun resetState() {
        _uiState.value = UIState.Idle
    }
}
