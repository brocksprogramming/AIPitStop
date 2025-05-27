/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SearchView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.FragmentTopRatedBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
const val FREELANCERLIMIT: Int = 10000
class TopFreelancerFragment : Fragment() {
    private lateinit var binding: FragmentTopRatedBinding
    private lateinit var freelancerAdapter: TopFreelancersAdapter
    private val viewModel = TopFreelancerViewModel()
    private val errorAndValidation = ErrorAndValidation()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentTopRatedBinding.inflate(inflater, container, false)
        isLoggedIn()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if(userId != null) {
            // Check if the user has made a user profile.
            viewModel.getUser(userId).observe(viewLifecycleOwner){ user ->
                if(user == null){
                    Toast.makeText(context, "Sorry, you must create a profile.", Toast.LENGTH_SHORT).show()
                    backToDiscoverFragment()
                }
            }
        }
        val freelancerLoadingIndicator: TextView = view.findViewById(R.id.freelancerLoadingIndicator)

        // When back arrow is pressed navigate to the DiscoverFragment
        binding.btnArrowleft.setOnClickListener {
            navigateToDiscoverFragment()
        }

        freelancerAdapter = TopFreelancersAdapter(emptyList()) { freelancerId ->
            navigateToChatFragment(freelancerId)
        }
        binding.recyclerTopRated.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = freelancerAdapter
        }
        viewModel.viewModelScope.launch {
            viewModel.fetchFreelancersFromFirebase(FREELANCERLIMIT)
        }


        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show()
        }

        // Assuming you have a SearchView in your layout with the id "searchView"
        val searchView = view.findViewById<SearchView>(R.id.freelancerSearchBar)

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                // This method is called when the user submits the query
                query?.let {
                    // Perform the search operation with the submitted query
                    lifecycleScope.launch {
                        viewModel.searchFreelancers(it)
                    }
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // This method is called when the user types or modifies the query
                newText?.let {
                    // TODO I need to make it so that the freelancers are paginated
                    // Perform any real-time search or filtering operation with the new text
                    lifecycleScope.launch {
                        viewModel.fetchFreelancersFromFirebase(FREELANCERLIMIT)
                    }
                }
                return true
            }
        })
        viewModel.searchResults.observe(viewLifecycleOwner) { searchResults ->
            freelancerAdapter.updateData(searchResults)
        }
        viewModel.freelancers.observe(viewLifecycleOwner) { freelancers ->
            freelancerAdapter.updateData(freelancers)
        }
    }

    private fun navigateToChatFragment(freelancerId: String) {
        val chatFragment = ChatFragment(freelancerId)
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, chatFragment)
            .commit()
    }
    private fun navigateToDiscoverFragment() {
        if (isAdded) { // Check that fragment is currently added to its activity
            val discoverFragment = DiscoverFragment()
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, discoverFragment)
                commit()
            }
        } else {
            Log.e("LoginFragment", "Attempt to navigate to DiscoverFragment when not added to an activity.")
        }
    }
    private fun backToDiscoverFragment() {
        // User is not logged in, navigate to the login fragment
        // Create an instance of the LoginFragment
        val discoverFragment = DiscoverFragment()
        // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
        // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, discoverFragment)
            commit()
        }
    }
    fun isLoggedIn() {
        if (FirebaseAuth.getInstance().currentUser == null) {
            // User is not logged in, navigate to the login fragment
            // Create an instance of the LoginFragment
            val loginFragment = LoginFragment()
            // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
            // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, loginFragment)
                commit()
            }
        } else {
            errorAndValidation.checkCodeForError { Throwable("User was not logged in.") }
            MainActivity().finish()
        }
    }
}
