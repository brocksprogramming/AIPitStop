package com.aipitstop.aipitstop

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.SearchView
import android.widget.Spinner
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.FragmentDiscoverBinding
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch

const val LIMIT: Long = 10000
class DiscoverFragment : Fragment() {
    private lateinit var navigateToWhichFrag: Fragment
    private var userHasInteracted = false
    private var userHasInteractedWithCategorySpinner = false
    private lateinit var category: String
    private lateinit var userViewModel: UserViewModel
    private var showMyGigs = false
    private var isSortDescending = false
    private var currentRotation = 0f
    private val errorAndValidation: ErrorAndValidation = ErrorAndValidation()
    // Initialize the adapter with the gig list
    private var discoverAdapter = DiscoverGigAdapter(emptyList())
    private lateinit var notificationSpinner: Spinner
    private lateinit var allGigsScrollListener: RecyclerView.OnScrollListener
    private lateinit var filteredGigsScrollListener: RecyclerView.OnScrollListener
    private val viewModel: DiscoverViewModel by viewModels {
        object: ViewModelProvider.Factory {
            override fun <T: ViewModel> create(modelClass: Class<T>): T {
                    return DiscoverViewModel() as T
            }
        }
    }

    private lateinit var binding : FragmentDiscoverBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize the onScrollListener variables
        // Initialize allGigsScrollListener
        allGigsScrollListener = object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                // Placeholder implementation
            }
        }

        // Initialize filteredGigsScrollListener
        filteredGigsScrollListener = object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                // Placeholder implementation
            }
        }
        // Check if the user is logged in
        isLoggedIn()
        // TODO maybe try to use the user repository instead of the view model
        userViewModel = ViewModelProvider(this).get(UserViewModel::class.java)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentDiscoverBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // When the back button is pressed do this
        activity?.onBackPressedDispatcher?.addCallback(
            viewLifecycleOwner,
            onBackPressedCallback
        )
        userHasInteracted = false
        // Set a click listener on btnSort to make the gigs descending or ascending
        binding.btnSort.setOnClickListener {
            isSortDescending = !isSortDescending
            // Rotate the sort button
            rotateSortButton()
            updateGigList()
        }
        // Set the adapter and layout manager for the RecyclerView
        binding.recyclerDiscover.apply {
            this.adapter = discoverAdapter
            layoutManager = LinearLayoutManager(context) // Use context from the fragment
            // Optionally, you can add item decorations, item animations, etc.
        }

        val categorySpinner: Spinner = view.findViewById(R.id.cat_spinner)

        categorySpinner.setSelection(0)
        ArrayAdapter.createFromResource(
            requireContext(),
            R.array.spinner_items,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_item)
            categorySpinner.adapter = adapter
        }
        val navigationSpinner: Spinner = view.findViewById(R.id.spinnerNav)

        navigationSpinner.setSelection(0, false)
        navigationSpinner.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                userHasInteracted = true
                v.performClick()
            }
            false
        }
        // Check if the user has interacted with the category spinner
        categorySpinner.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                userHasInteractedWithCategorySpinner = true
                v.performClick()
            }
            false
        }
        // Listen for selections to the navigation spinner.
        navigationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (userHasInteracted) {
                    navigateToWhichFrag = when (position) {
                        0 -> DiscoverFragment()
                        1 -> AddGigFragment()
                        2 -> UserFragment()
                        3 -> TopFreelancerFragment()
                        4 -> ChatGPTFragment()
                        else -> DiscoverFragment()
                    }
                    if (position == 4){
                        requireActivity().supportFragmentManager.beginTransaction().apply {
                            replace(R.id.fragment_container, navigateToWhichFrag)
                            addToBackStack(null)
                            commit()
                        }
                    }
                    requireActivity().supportFragmentManager.beginTransaction().apply {
                        replace(R.id.fragment_container, navigateToWhichFrag)
                        commit()
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // Optional: Code for no selection
            }
        }

        category = if (categorySpinner.selectedItem.toString() == "All Categories") {
            ""
        } else {
            categorySpinner.selectedItem.toString()
        }


        // Check if the user is authenticated
        val currentUser: FirebaseUser? = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            // Get the profile name
            userViewModel.getUser(currentUser.uid).observe(viewLifecycleOwner) { user ->
                user?.let{
                    // Set the username to their profile username
                    binding.txtProfileName.text = user.name
                    // If they don't have a profile image set their image to the anonymous default
                    if (it.profileImageUrl.isEmpty() || it.profileImageUrl == "anonymous") {
                        binding.discoverProfileImage.setImageResource(R.drawable.anonymous)
                    } else {
                        // Load the image from URI (e.g., using Glide or Picasso)
                        Glide.with(binding.discoverProfileImage.context)
                            .load(it.profileImageUrl)
                            .into(binding.discoverProfileImage)
                    }
                }
            }
            // User is authenticated
            // Proceed with fetching the gigs and setting up the RecyclerView
            viewModel.fetchAllGigs(orderBy = "startDate", direction = Query.Direction.ASCENDING, limit = LIMIT)
        } else {
            // User is not authenticated
            // Handle the case when the user is not authenticated
            // For example, redirect the user to the login screen or show an error message
            navigateToLoginFragment()
        }
        setupCategorySpinner()


        binding.usersGigs.setOnClickListener {
            // Set showMyGigs to true so that the adapter will display only the user's gigs
            showMyGigs = !showMyGigs
            updateGigList()
        }
        binding.swipeRefreshLayout.setOnRefreshListener {
            discoverAdapter.setShowMyGigs(showMyGigs)
            // Quit showing the user gigs
            showMyGigs = false
            // Start showing all the gigs
            updateGigList()
        }

        // This is to kick things off with the query search the onScroll will keep the ball going
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let {
                    lifecycleScope.launch {
                        viewModel.searchGigs(errorAndValidation.sanitizeString(it), LIMIT)
                    }
                }
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    viewModel.fetchAllGigs("startDate", Query.Direction.ASCENDING, LIMIT)
                } else {
                    newText.let {
                        lifecycleScope.launch {
                            viewModel.searchGigs(errorAndValidation.sanitizeString((it)), LIMIT)
                        }
                    }
                }
                return true
            }
        })

        notificationSpinner = view.findViewById(R.id.notificationSpinner)

        notificationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (view != null) {
                    // Handle the item selection when view is not null
                    // ...
                } else {
                    // Handle the case when view is null
                    // You can log an error message or take appropriate action
                    Log.e(TAG, "View is null in onItemSelected")
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                TODO("Not yet implemented")
            }
        }
        // Fetch notifications
        viewModel.fetchNotifications()
        // Observe the gigs
        viewModel.gigList.observe(viewLifecycleOwner) { gigList ->
            discoverAdapter.updateData(gigList)
            // Stop the refresh animation
            binding.swipeRefreshLayout.isRefreshing = false
        }
        // Observe notifications LiveData
        viewModel.notifications.observe(viewLifecycleOwner) { notifications ->
            val adapter = NotificationSpinnerAdapter(requireContext(), notifications, viewModel)
            notificationSpinner.adapter = adapter
        }
        // Observe any emission from filteredGigs
        viewModel.filteredGigs.observe(viewLifecycleOwner) { filterResults ->
            discoverAdapter.updateData(filterResults)
        }
        // Observe any emission from userGigs
        viewModel.userGigs.observe(viewLifecycleOwner) { gigs ->
            discoverAdapter.updateData(gigs)
        }
        viewModel.searchResults.observe(viewLifecycleOwner) { searchResults ->
            discoverAdapter.updateData(searchResults)
        }
    }
    private fun updateGigList() {
        val direction = if(isSortDescending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null && showMyGigs) {
            val userId = currentUser.uid
            viewModel.fetchUserGigs(userId = userId, orderBy = "startDate", direction = direction, limit = LIMIT)
        } else {
            viewModel.fetchAllGigs(orderBy = "startDate", direction = direction, limit = LIMIT)
        }
        discoverAdapter.setShowMyGigs(showMyGigs)
    }
    private fun setupCategorySpinner() {
        val categorySpinner: Spinner? = view?.findViewById(R.id.cat_spinner)

        categorySpinner?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (userHasInteractedWithCategorySpinner) {
                    val selectedCategory = parent?.getItemAtPosition(position).toString()
                    viewModel.filterGigsByCategory(selectedCategory, LIMIT)

                    if (selectedCategory != "All Categories") {
                                    viewModel.filterGigsByCategory(selectedCategory, LIMIT)
                                }
                            }
                        }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                TODO("Not yet implemented")
            }
                }
                userHasInteractedWithCategorySpinner = false
            }

    private fun navigateToLoginFragment() {
        val loginFragment = LoginFragment()
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, loginFragment) // Use the ID of your container
            addToBackStack(null) // Optional, if you want this transaction added to back stack
            commit()
        }
    }
    override fun onResume() {
        super.onResume()
        val navSpinner: Spinner = requireView().findViewById(R.id.spinnerNav)
        navSpinner.setSelection(0) // Assuming 0 is a default or placeholder position
        // This is to set the cat spinner to 0 each time
        val catSpinner: Spinner = requireView().findViewById((R.id.cat_spinner))
        catSpinner.setSelection(0)
        super.onResume()
    }
    private fun rotateSortButton() {
        val rotation = if (isSortDescending) 180f else 0f
        binding.imageVector.animate()
            .rotation(rotation)
            .setDuration(300)
            .start()
        currentRotation = rotation
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            // Define your custom back button behavior here
            // For example, show a dialog, navigate to a specific fragment, or perform any other action
            requireActivity().finish()
        }
    }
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
            errorAndValidation.checkCodeForError { Throwable("User was not logged in.") }
            MainActivity().finish()
        }
    }
}