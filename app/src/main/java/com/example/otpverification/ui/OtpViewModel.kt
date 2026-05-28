package com.example.otpverification.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.otpverification.OtpRepository
import kotlinx.coroutines.launch

class OtpViewModel(private val repository: OtpRepository) : ViewModel() {

    private val _otpState = MutableLiveData<UiState>(UiState.Idle)
    val otpState: LiveData<UiState> = _otpState

    fun verifyOtp(email: String, otp: String) {
        _otpState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val response = repository.verifyOtp(email, otp)
                if (response.status == "success") {
                    _otpState.value = UiState.Success(response.message)
                } else {
                    _otpState.value = UiState.Error(response.message)
                }
            } catch (exception: Exception) {
                _otpState.value = UiState.Error("Could not verify the code right now.")
            }
        }
    }

    fun resendOtp(email: String) {
        _otpState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val response = repository.sendOtp(email)
                if (response.status == "success") {
                    _otpState.value = UiState.Success(response.message)
                } else {
                    _otpState.value = UiState.Error(response.message)
                }
            } catch (exception: Exception) {
                _otpState.value = UiState.Error("Resend code failed.")
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    class Factory(private val repository: OtpRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OtpViewModel(repository) as T
        }
    }
}
