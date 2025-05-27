/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.FragmentProfileBinding
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class UserFragment : Fragment() {
    private lateinit var viewModel: UserViewModel
    private lateinit var binding: FragmentProfileBinding
    private lateinit var editProfileUsername: EditText
    private lateinit var editBioDescription: EditText
    private lateinit var editProfileImageUrl: EditText
    private lateinit var editRate: EditText
    private lateinit var editEmail: EditText
    private val errorAndValidation = ErrorAndValidation()
    private var desiredEdit: Boolean = false
    val currentUser = FirebaseAuth.getInstance().currentUser
    private var starRating: Double = 0.0
    private lateinit var authStateListener: FirebaseAuth.AuthStateListener
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this).get(UserViewModel::class.java)
    }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        // Check if the user is logged in
        // Set up the AuthStateListener
        authStateListener = FirebaseAuth.AuthStateListener { auth ->
            val currentUser = auth.currentUser
            if (currentUser == null && savedInstanceState == null) {
                // User is not logged in and it's not a configuration change, navigate to the login fragment
                val loginFragment = LoginFragment()
                requireActivity().supportFragmentManager.beginTransaction().apply {
                    replace(R.id.fragment_container, loginFragment)
                    addToBackStack(null)
                    commit()
                }
            }
        }


        binding = FragmentProfileBinding.inflate(inflater, container, false)
        // Cast the fields as edit text to be able to use .text and .setText
        editProfileUsername = binding.editProfileUsername as EditText
        editBioDescription = binding.editBioDescription as EditText
        editProfileImageUrl = binding.profileImageUrl as EditText
        editRate = binding.rate as EditText
        editEmail = binding.editTextEmailAddress as EditText



        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val profileImageResource = view.findViewById<ImageView>(R.id.profileImage)
        val profileImageUrlResource = view.findViewById<EditText>(R.id.profileImageUrl)
        val reviewsRecyclerView: RecyclerView? = binding.reviewsRecyclerView
        reviewsRecyclerView?.layoutManager = LinearLayoutManager(requireContext())
        currentUser?.let { user ->
            val userId = user.uid
            viewModel.getUserProfile(userId).observe(viewLifecycleOwner) { userProfile ->
                userProfile?.let {
                    val reviews = userProfile.reviews
                    val reviewAdapter = ReviewAdapter(reviews)
                    reviewsRecyclerView?.adapter = reviewAdapter
                    // Populate the UI with the user profile data
                    binding.editProfileUsername.setText(errorAndValidation.sanitizeString(userProfile.name))
                    binding.editBioDescription.setText(errorAndValidation.sanitizeString(userProfile.bioDescription))
                    binding.completionTimeProfile?.text = errorAndValidation.sanitizeString(userProfile.completionTimeProfile.toString())
                    binding.rate.setText(errorAndValidation.sanitizeString((userProfile.rate.toString())))
                    binding.editTextEmailAddress.setText(errorAndValidation.sanitizeString((userProfile.email)))
                    if(userProfile.profileImageUrl != "anonymous" || userProfile.profileImageUrl.isEmpty()) {
                        Log.d("UserFragment","Got inside the profileImageUrl conditional")
                        profileImageUrlResource?.visibility = View.GONE
                        profileImageResource?.visibility = View.VISIBLE
                        // Assuming 'imageView' is your ImageView and 'imageUrl' is your URL
                        Glide.with(this)
                            .load(userProfile.profileImageUrl)
                            .into(profileImageResource)

                    } else {
                        // Hide the profileImageURL
                        profileImageUrlResource.visibility = View.GONE
                        binding.profileImage?.setImageResource(R.drawable.anonymous)
                    }
                    binding.projectsCompletedProfile.text = errorAndValidation.sanitizeString(userProfile.projectsCompleted.toString())
                    binding.numberOfReviews.text = errorAndValidation.sanitizeString(reviews.size.toString())
                }
            }
        }

        // Save the user's profile
        binding.pencil?.setOnClickListener {
            saveUserProfile()
        }


        currentUser?.let { user ->
            val userId = user.uid
            viewModel.getUserProfile(userId).observe(viewLifecycleOwner) { userProfile ->
                viewModel.getReviewsForUser(userId).observe(viewLifecycleOwner) { reviews ->
                    if (reviews.isEmpty()) {
                        // Show a message when there are no reviews
                        binding.noReviewsMessage?.visibility = View.VISIBLE
                        binding.reviewsRecyclerView?.visibility = View.GONE
                    } else {
                        // Show the RecyclerView when there are reviews
                        binding.noReviewsMessage?.visibility = View.GONE
                        binding.reviewsRecyclerView?.visibility = View.VISIBLE
                        val reviewAdapter = ReviewAdapter(reviews)
                        binding.reviewsRecyclerView?.adapter = reviewAdapter
                    }
                    binding.numberOfReviews.text = reviews.size.toString()
                }
            }
        }

        // Add the user to freelancers database
        binding.switchFreelancer?.setOnClickListener {
            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null) {
                viewModel.getUserProfile(userId).observe(viewLifecycleOwner) { userProfile ->
                    userProfile?.let {
                        val freelancerData = validateAndSanitizeFreelancerData(userProfile)
                        if (freelancerData != null) {
                            addFreelancer(userId, freelancerData)
                        }
                    }
                }
            }
        }



        binding.btnArrowleft.setOnClickListener {
            navigateToDiscoverFragment()
        }
    }
    private fun addFreelancer(userId: String, freelancerData: TopFreelancerModel) {
        lifecycleScope.launch {
            viewModel.getFreelancerById(userId)
            viewModel.freelancer.observe(viewLifecycleOwner) { existingFreelancer ->
                if (existingFreelancer == null) {
                    viewModel.addFreelancer(
                        freelancerData.name,
                        freelancerData.completionTime,
                        freelancerData.projectsCompleted,
                        freelancerData.reviewsAmount,
                        freelancerData.rating,
                        freelancerData.profileImageUrl,
                        freelancerData.rate,
                        freelancerData.email)
                    showToast("You've been successfully added as a freelancer.")
                } else {
                    Toast.makeText(
                        requireContext(),
                        "This freelancer is already in the database.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    private fun validateAndSanitizeFreelancerData(userProfile: UserModel): TopFreelancerModel? {
        val validatedName = errorAndValidation.validateInput("Username", userProfile.name)
        val validatedProjectsCompleted = errorAndValidation.validateInput("Number", userProfile.projectsCompleted.toString())
        val validatedBioDescription = errorAndValidation.validateInput("Chat Text", userProfile.bioDescription)
        val validatedRate = errorAndValidation.validateInput("Number", userProfile.rate.toString())

        if (validatedName == true && validatedProjectsCompleted == true && validatedBioDescription == true && validatedRate == true) {
            return TopFreelancerModel(
                name = userProfile.name,
                completionTime = userProfile.completionTimeProfile,
                projectsCompleted = userProfile.projectsCompleted,
                reviewsAmount = userProfile.numberOfReviews,
                rating = userProfile.rating,
                profileImageUrl = userProfile.profileImageUrl,
                rate = userProfile.rate.toDouble(),
                email = userProfile.email
            )
        }
        return null
    }
    override fun onStop() {
        super.onStop()
        // Remove the AuthStateListener when the fragment stops
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
    }
    private fun saveUserProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        currentUser?.let { user ->
            viewModel.getUserProfile(user.uid).observe(viewLifecycleOwner) { userProfile ->
                var anonymous: String? = null
                // Input Validation
                val userNameResourceId: EditText? = view?.findViewById(R.id.editProfileUsername)
                val validatedUserName = errorAndValidation.validateInput(
                    "Username",
                    userNameResourceId?.text.toString()
                )
                val emailResourceId: EditText? =
                    view?.findViewById(R.id.editTextEmailAddress)
                val validatedEmail =
                    errorAndValidation.validateInput("E-mail", emailResourceId?.text.toString())
                val profileImageURLResourceId: EditText? =
                    view?.findViewById(R.id.profileImageUrl)
                // TODO get the URL when the user clicks on the image.
                val validatedProfileImageURL = errorAndValidation.validateInput(
                    "Profile Image URL",
                    profileImageURLResourceId?.text.toString()
                )
                val bioDescriptionResourceId: EditText? =
                    view?.findViewById(R.id.editBioDescription)
                val validatedBioDescription = errorAndValidation.validateInput(
                    "General Text",
                    bioDescriptionResourceId?.text.toString()
                )
                val rateResourceId: EditText? = view?.findViewById((R.id.rate))
                val validatedRate =
                    errorAndValidation.validateInput("Number", rateResourceId?.text.toString())
                val userId = user.uid
                val completionTimeProfile =
                    errorAndValidation.sanitizeString(binding.completionTimeProfile?.text.toString())
                val completionTime = if (completionTimeProfile.isNotEmpty()) {
                    val numericValue = completionTimeProfile.replace("\\D".toRegex(), "")
                    numericValue.toIntOrNull() ?: 0
                } else {
                    0
                }
                val numberOfReviewsProfile =
                    errorAndValidation.sanitizeString(binding.numberOfReviews?.text.toString())
                val numberOfReviews = if (numberOfReviewsProfile.isNotEmpty()) {
                    val numericValue = numberOfReviewsProfile.replace("\\D".toRegex(), "")
                    numericValue.toIntOrNull() ?: 0
                } else {
                    0
                }
                lifecycleScope.launch {
                    viewModel.getFreelancerRating(userId)
                }
                viewModel.userRating.observe(viewLifecycleOwner) { averageRating ->
                    starRating = averageRating
                }
                if(userProfile?.profileImageUrl == "" || binding.profileImageUrl.text.toString() == "anonymous" || userProfile?.profileImageUrl == "anonymous"){
                    anonymous = "anonymous"
                }
                val tokens = viewModel.getTokensFromRepository(userId)
                if (validatedUserName || userProfile?.name != "") {
                    if (validatedEmail || userProfile?.email != "") {
                        if (validatedProfileImageURL || anonymous != null) {
                            if (validatedBioDescription || userProfile?.bioDescription != "") {
                                if (validatedRate) {
                                    val rate =
                                        errorAndValidation.sanitizeString(rateResourceId?.text.toString())
                                            .toInt()
                                    // TODO find out what the entity ID should be and if it gets the firebase results as well
                                    // TODO get the numberOfReviews, completionTime from actual data received from the process of work.
                                    // TODO these should be computed values from the freelancer or volunteer from a method performing operations on firebase info
                                    val userProfile = UserModel(
                                        name = errorAndValidation.sanitizeString(
                                            editProfileUsername.text.toString()
                                        ),
                                        email = errorAndValidation.sanitizeString(
                                            binding.editTextEmailAddress?.text.toString()
                                        ),
                                        profileImageUrl = anonymous ?: errorAndValidation.sanitizeString(
                                            editProfileImageUrl.text.toString()
                                        ), // Set the actual profile image URL
                                        projectsCompleted = errorAndValidation.sanitizeString(
                                            binding.projectsCompletedProfile.text.toString()
                                        )
                                            .toInt(),
                                        numberOfReviews = numberOfReviews,
                                        bioDescription = errorAndValidation.sanitizeString(
                                            editBioDescription.text.toString()
                                        ),
                                        completionTimeProfile = completionTime,
                                        rate = rate,
                                        rating = starRating,
                                        gptTokens = tokens
                                    )
                                    Log.d("UserFragment", "Made it to the inner clause.")
                                    // Check if the profile has been updated
                                        viewModel.saveUserProfile(userProfile)
                                        desiredEdit = false

                                    viewModel.getUserProfile(userId).observe(viewLifecycleOwner) { userProfile ->
                                        // Check if the user is a freelancer and update the freelancer profile
                                        lifecycleScope.launch {
                                            viewModel.getFreelancerById(userId)
                                            // The code will have to be moved out of the observer because it's only going to get passed it if a freelancer is found and in order for one to be found the code needs to run.
                                            viewModel.freelancer.observe(viewLifecycleOwner) { existingFreelancer ->
                                                if (existingFreelancer != null) {
                                                    // Update the freelancer profile with the updated user information
                                                    val updatedFreelancer =
                                                        userProfile?.let {
                                                            existingFreelancer.copy(
                                                                name = it.name,
                                                                completionTime = userProfile.completionTimeProfile,
                                                                projectsCompleted = userProfile.projectsCompleted,
                                                                reviewsAmount = userProfile.numberOfReviews,
                                                                rating = userProfile.rating,
                                                                profileImageUrl = anonymous
                                                                    ?: userProfile.profileImageUrl,
                                                                rate = userProfile.rate.toDouble(),
                                                                email = userProfile.email
                                                            )
                                                        }
                                                    lifecycleScope.launch {
                                                        if (updatedFreelancer != null) {
                                                            viewModel.updateFreelancerInFirebase(
                                                                updatedFreelancer
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            // The profile has been updated
                                            showToast("Profile saved successfully")
                                        }
                                    }
                                } else {
                                    Toast.makeText(
                                        requireContext(),
                                        "Rate must be a valid number.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    requireContext(),
                                    "The Bio may be 10-500 characters and numbers long.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                requireContext(),
                                "Type anonymous for profile image or use png, jpg, jpeg, gif, bmp.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "You must enter a proper E-mail address. Remember this is your paypal address.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Username must be 3-15 characters letters and numbers",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
    private fun navigateToDiscoverFragment() {
        // Navigate back to the discover fragment
        val discoverFragment = DiscoverFragment()
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, discoverFragment) // Use the ID of your container
            commit()
        }
    }
}
