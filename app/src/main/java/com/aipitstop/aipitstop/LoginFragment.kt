package com.aipitstop.aipitstop

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.aipitstop.aipitstop.databinding.FragmentLoginBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import java.lang.Error

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var signInLauncher: ActivityResultLauncher<Intent>
    private lateinit var email: EditText
    private lateinit var password: EditText
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(requireContext())

        // Configure Google Sign-In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso)


        // Initialize the Activity Result Launcher
        signInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    val account = task.getResult(ApiException::class.java)
                    firebaseAuthWithGoogle(account.idToken!!)
                    navigateToDiscoverFragment()
            } else {
                ErrorAndValidation().checkCodeForError { Throwable("A problem happened in the LoginFragment") }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)

        // Set click listener for Google sign-in
        binding.imageSocial.setOnClickListener {
            signIn()
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnLogin.setOnClickListener {
            email = view.findViewById(R.id.txtLoginEmail)
            password = view.findViewById(R.id.txtLoginPassword)

            if (email.text.isNotEmpty() && password.text.isNotEmpty()) {
                if (isValidEmail(email.text.toString())) {
                    if (isNetworkAvailable()) {
                        Log.d("GotThisFar", "GotThisFar")
                        auth.signInWithEmailAndPassword(email.text.toString(), password.text.toString())
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    // Sign-in successful, navigate to the desired screen
                                    navigateToDiscoverFragment()
                                }
                            }
                    } else {
                        context?.let {
                            Toast.makeText(
                                it,
                                "No internet connection",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                } else {
                    context?.let {
                        Toast.makeText(
                            it,
                            "Email and password cannot be empty",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        // When the back button is pressed do this
        activity?.onBackPressedDispatcher?.addCallback(
            viewLifecycleOwner,
            onBackPressedCallback
        )
        // Take user to the forgot password fragment if they click the forgotPassword TextView
        binding.forgotPassword?.setOnClickListener {
            val forgotPasswordFragment = ForgotPasswordFragment()
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, forgotPasswordFragment)
                commit()
            }
        }
        // Navigate to the registration fragment if the user presses the back arrow
        binding.backToRegisterFromLogin?.setOnClickListener {
            val registrationFragment = RegisterFragment()
            val bundle = Bundle()
            bundle.putBoolean("BACKBUTTONPRESSED", true)
            registrationFragment.arguments = bundle
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, registrationFragment)
                commit()
            }
        }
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

    private fun signIn() {
        if (isNetworkAvailable()) {
            val signInIntent = googleSignInClient.signInIntent
            signInLauncher.launch(signInIntent)
        } else {
            context?.let {
                Toast.makeText(it, "No internet connection", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }
    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                navigateToDiscoverFragment()
            } else {
                context?.let {
                    Toast.makeText(it, "Problem signing in", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }
    // A function to check whether the network is available to avoid a fatal exception when a user tries to login while offline
    private fun isNetworkAvailable(): Boolean {
        context?.let {
            val connectivityManager = it.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork = connectivityManager.activeNetwork
            return activeNetwork != null && connectivityManager.getNetworkCapabilities(activeNetwork) != null
        }
        return false
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            // Define your custom back button behavior here
            // For example, show a dialog, navigate to a specific fragment, or perform any other action
            requireActivity().finish()
        }
    }
    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}