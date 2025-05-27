package com.aipitstop.aipitstop

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.View.GONE
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.aipitstop.aipitstop.databinding.FragmentAddGigBinding
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import java.util.UUID
const val TAG = "UUID"
class AddGigFragment : Fragment() {
    private var _binding: FragmentAddGigBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AddGigViewModel by viewModels()
    private lateinit var spinner: Spinner
    private var count = 0
    private var userHasInteracted = false
    private var titleScore: Double = 0.0
    private var titleMagnitude: Double = 0.0
    private var descriptionScore: Double = 0.0
    private var descriptionMagnitude: Double = 0.0
    private val errorAndValidation = ErrorAndValidation()
    private fun isLoggedIn() {
        if (FirebaseAuth.getInstance().currentUser == null) {
            // User is not logged in, navigate to the login fragment
            // Create an instance of the LoginFragment
            val loginFragment = LoginFragment()
            // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
            // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, loginFragment)
                addToBackStack(null) // Optional: Add this transaction to the back stack
                commit()
            }
        } else {
            // Finish the activity if the user is not logged in
            errorAndValidation.checkCodeForError { Throwable("The user was not logged in.") }
            MainActivity().finish()
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        isLoggedIn()
        _binding = FragmentAddGigBinding.inflate(inflater, container, false)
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
        binding.gigBackArrow.setOnClickListener {
            // Navigate back to the discover fragment
            backToDiscoverFragment()
        }
        setupObservers()
        // Hide the catTag views and set the catTags to ""
        with(binding) {
            catTagOne?.let {
                it.visibility = GONE
                it.text = ""
            }
            catTagTwo?.let {
                it.visibility = GONE
                it.text = ""
            }
            catTagThree?.let {
                it.visibility = GONE
                it.text = ""
            }
            catTagFour?.let {
                it.visibility = GONE
                it.text = ""
            }
        }
        spinner = view.findViewById(R.id.spinnerAddGig)
        // Set up the spinner with the array of items from strings in resource directory
        spinner.setSelection(0)
        ArrayAdapter.createFromResource(
            requireContext(),
            R.array.spinner_items,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }
        spinner.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                userHasInteracted = true
                v.performClick()
            }
            false
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>,
                view: View,
                position: Int,
                id: Long
            ) {
                val spinnerItem = spinner.selectedItem.toString()
                if (count in 0..3 && userHasInteracted) {
                    when (count) {
                        0 -> {
                            binding.catTagOne?.text = spinnerItem
                            binding.catTagOne?.visibility = View.VISIBLE
                        }

                        1 -> {
                            binding.catTagTwo?.text = spinnerItem
                            binding.catTagTwo?.visibility = View.VISIBLE
                        }

                        2 -> {
                            binding.catTagThree?.text = spinnerItem
                            binding.catTagThree?.visibility = View.VISIBLE
                        }

                        3 -> {
                            binding.catTagFour?.text = spinnerItem
                            binding.catTagFour?.visibility = View.VISIBLE
                        }
                    }
                    val amountLeft: Int = 3 - count
                    count++
                    Toast.makeText(
                        context,
                        String.format(
                            "%s%d%s",
                            "You may have up to four catagory tags. You have : ",
                            amountLeft,
                            " remaining.",
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                    userHasInteracted = false
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {

            }
        }
        binding.btnSubmitGig.setOnClickListener {
            val errorAndValidation = ErrorAndValidation()
            // Validate and clean strings
            val validatedTitle =
                errorAndValidation.validateInput("Title", binding.editTextGigTitle.text.toString())
            val validatedDescription = errorAndValidation.validateInput(
                "General Text",
                binding.editTextGigDescription.text.toString()
            )
            val validatedEstimatedCompletion = errorAndValidation.validateInput(
                "Number",
                binding.editTextEstimatedCompletion.text.toString()
            )
            val validatedBudget =
                errorAndValidation.validateInput("Number", binding.editTextRate.text.toString())
            val sanitizedEstimatedCompletion =
                errorAndValidation.sanitizeString(binding.editTextEstimatedCompletion.text.toString())
                    .toIntOrNull() ?: 0
            val sanitizedBudget =
                errorAndValidation.sanitizeString(binding.editTextRate.text.toString())
                    .toIntOrNull() ?: 0
            if (!validatedTitle || !validatedDescription) {
                Toast.makeText(
                    requireContext(),
                    "Title: 10-50 Description: 10-5000 characters, numbers, and special characters. ",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                if (!validatedEstimatedCompletion || !validatedBudget) {
                    // Show an error message
                    Toast.makeText(
                        requireContext(),
                        "Completion time and Budget 0-100 numbers with no commas or decimals",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    // Minimum and maxmimum duration of the project
                    if (sanitizedEstimatedCompletion in 0..90) {
                        // Fair wage
                        if (sanitizedBudget >= 8) {
                            SentimentAnalyzer().analyzeSentiment(binding.editTextGigTitle.text.toString(), ({ sentiment: Sentiment? ->
                                if (sentiment != null) {
                                    // Process the sentiment analysis on the gig title
                                    titleScore = sentiment.score
                                    titleMagnitude = sentiment.magnitude

                                    // Use the score and magnitude as needed
                                    // ...
                                } else {
                                    ErrorAndValidation().checkCodeForError { Throwable("An error has occured processing the title sentiment.") }
                                }
                            }))
                            if(titleScore >= -0.5 && titleMagnitude <= 1.5) {
                                SentimentAnalyzer().analyzeSentiment(binding.editTextGigDescription.text.toString(), ({ sentiment: Sentiment? ->
                                    if (sentiment != null) {
                                        // Process the sentiment anaylsis on the gig description
                                        descriptionScore = sentiment.score
                                        descriptionMagnitude = sentiment.magnitude
                                    } else {
                                        ErrorAndValidation().checkCodeForError { Throwable("An error has occured processing the description sentiment.") }
                                    }
                                }))
                                if(descriptionScore >= -0.5 && titleMagnitude <= 1.5) {
                                    submitGig()
                                } else {
                                    Toast.makeText(requireContext(), "Sorry, description has been flagged for imporper sentiment", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(requireContext(), "Sorry, the title has been flagged for improper sentiment", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(
                                requireContext(),
                                "Please enter in a fair wage at or above $8. Just a number no extra symbols",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            context,
                            "estimated completion must be between 0 and 90 days",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun setupObservers() {
        viewModel.gigAddedEvent.observe(viewLifecycleOwner) { isAdded: Boolean ->
            if (isAdded) {
                // Navigate back or show a success message
                Toast.makeText(requireContext(), "Gig added successfully", Toast.LENGTH_SHORT).show()
                viewModel.onGigAddedComplete()
                activity?.supportFragmentManager?.popBackStack()
            }
        }
    }

    private fun submitGig() {
        val errorAndValidation = ErrorAndValidation()
        // Clean the strings
        val sanitizedUserId = FirebaseAuth.getInstance().currentUser?.uid?.let { errorAndValidation.sanitizeString(it) } ?: ""
        val sanitizedTitle = errorAndValidation.sanitizeString(binding.editTextGigTitle.text.toString())
        val sanitizedDescription = errorAndValidation.sanitizeString(binding.editTextGigDescription.text.toString())
        val sanitizedEstimatedCompletion = errorAndValidation.sanitizeString(binding.editTextEstimatedCompletion.text.toString()).toIntOrNull() ?: 0
        val sanitizedStartDate = Timestamp.now()
        val sanitizedTimeForRating = System.currentTimeMillis()
        val sanitizedBudget = errorAndValidation.sanitizeString(binding.editTextRate.text.toString()).toIntOrNull() ?: 0
        val sanitizedCatTagOne = errorAndValidation.sanitizeString(binding.catTagOne?.text.toString())
        val sanitizedCatTagTwo = errorAndValidation.sanitizeString(binding.catTagTwo?.text.toString())
        val sanitizedCatTagThree = errorAndValidation.sanitizeString(binding.catTagThree?.text.toString())
        val sanitizedCatTagFour = errorAndValidation.sanitizeString(binding.catTagFour?.text.toString())
        val id = UUID.randomUUID().toString()
        val gig = Gig(
            id = id,
            userId = sanitizedUserId,
            title = sanitizedTitle,
            description = sanitizedDescription,
            estimatedCompletionTime = sanitizedEstimatedCompletion,
            startDate = sanitizedStartDate,
            timeForRating = sanitizedTimeForRating,
            gigBudget = sanitizedBudget,
            catTagOne = sanitizedCatTagOne,
            catTagTwo = sanitizedCatTagTwo,
            catTagThree = sanitizedCatTagThree,
            catTagFour = sanitizedCatTagFour,
            acceptedBy = emptyList()
        )
        Log.d(TAG, id)
        viewModel.addGig(gig)
    }
    override fun onResume() {
        super.onResume()
        val spinner: Spinner = requireView().findViewById(R.id.spinnerAddGig)
        spinner.setSelection(0) // Assuming 0 is a default or placeholder position
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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
}
