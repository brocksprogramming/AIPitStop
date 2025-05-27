package com.aipitstop.aipitstop

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.aipitstop.aipitstop.databinding.GigAcceptanceLayoutBinding

class GigAcceptanceFragment : Fragment() {
    private lateinit var viewModel: GigAcceptanceViewModel
    private lateinit var binding: GigAcceptanceLayoutBinding
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = GigAcceptanceLayoutBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(this).get(GigAcceptanceViewModel::class.java)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPreferences = requireContext().getSharedPreferences("GigPreferences", Context.MODE_PRIVATE)
        val gigId = sharedPreferences.getString("gigId", null)
        val gigDescription = sharedPreferences.getString("gigDescription", null)
        val gigTitle = sharedPreferences.getString("gigTitle", null)
        if (gigId != null && gigDescription != null && gigTitle != null) {
            binding.gigTitle.text = gigTitle
            binding.gigDescription.text = gigDescription
        Log.d("GigId", "Title: " + gigTitle + "ID: " + gigId)
            binding.btnAcceptGig.setOnClickListener {
                viewModel.acceptGig(gigId)
            }
        }
    }
}