package com.aipitstop.aipitstop

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class GigAcceptanceViewModel : ViewModel() {
    private val gigController = GigAcceptanceController()
    private val _gigLiveData = MutableLiveData<Gig>()
    val gigLiveData: LiveData<Gig> = _gigLiveData

    fun fetchGigDetails(gigId: String) {
        gigController.getGigDetails(gigId) { gig ->
            _gigLiveData.postValue(gig)
        }
    }

    fun acceptGig(gigId: String) {
        gigController.acceptGig(gigId) {
            // Handle success or failure
        }
    }
}