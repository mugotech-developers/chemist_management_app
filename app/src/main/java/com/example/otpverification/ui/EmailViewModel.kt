package com.example.otpverification.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.otpverification.OtpRepository
import kotlinx.coroutines.launch

class EmailViewModel(private val repository: OtpRepository) : ViewModel() {

    private val _emailState = MutableLiveData<UiState>(UiState.Idle)
    val emailState: LiveData<UiState> = _emailState

    fun sendOtp(email: String) {
        _emailState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val response = repository.sendOtp(email)
                if (response.status == "success") {
                    _emailState.value = UiState.Success(response.message)
                } else {
                    _emailState.value = UiState.Error(response.message)
                }
            } catch (exception: Exception) {
                _emailState.value = UiState.Error("Could not generate a code. Please try again.")
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    class Factory(private val repository: OtpRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EmailViewModel(repository) as T
        }
    }
}
