package com.aipitstop.aipitstop

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.aipitstop.aipitstop.databinding.FragmentRegisterBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var signInLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()

        // Check if the user is already registered or logged in
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // Get the arguments passed from the login fragment
            val backButtonPressed = arguments?.getBoolean("BACKBUTTONPRESSED") ?: false
            // User is already registered or logged in, navigate to LoginFragment
            if(!backButtonPressed) {
                navigateToLoginFragment()
            }
        }
        FirebaseApp.initializeApp(requireContext())

        // Configure Google Sign-In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso)
        auth = FirebaseAuth.getInstance()

        // Initialize the Activity Result Launcher
        signInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                   val account = task.getResult(ApiException::class.java)
                   firebaseAuthWithGoogle(account.idToken!!)
                    navigateToDiscoverFragment()
            } else {
                Log.d("STATUSCODE", result.resultCode.toString())
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)

        // Set click listener for Google sign-in
        binding.imageSocial.setOnClickListener {
            signIn()
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!isInternetAvailable()) {
            Toast.makeText(requireContext(), "No internet connection", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnForgotPassword.setOnClickListener {
            navigateToForgotPassword()
        }
        binding.txtCredit?.setOnClickListener {
            // Send the users to the credit activity
            val intent = Intent(context, Credit::class.java)
            startActivity(intent)
        }
        // Set click listener for the registration process
        binding.btnRegisterSubmit?.setOnClickListener {
            val email = binding.txtEmail.text.toString()
            val password = binding.txtPassword.text.toString()

            // Check if email and password are not empty
            if (email.isNotEmpty() && password.isNotEmpty()) {
                // Register the user
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(requireContext(), "Registration was successful", Toast.LENGTH_SHORT).show()
                            navigateToDiscoverFragment()
                        } else {
                            // Registration failed, show error message
                            Toast.makeText(requireContext(), "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                            Log.d("configure?", task.exception?.message.toString())
                        }
                    }
            } else {
                Toast.makeText(requireContext(), "Email and password cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
    }
    // A method definition to navigate the user to the DiscoverFragment
    private fun navigateToDiscoverFragment() {
        val discoverFragment = DiscoverFragment()
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, discoverFragment) // Use the ID of your container
            commit()
        }
    }
    private fun navigateToLoginFragment() {
        val loginFragment = LoginFragment()
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, loginFragment) // Use the ID of your container
            commit()
        }
    }
    private fun signIn() {
        if (!isInternetAvailable()) {
            Toast.makeText(requireContext(), "No internet connection", Toast.LENGTH_SHORT).show()
            return
        }

        val signInIntent = googleSignInClient.signInIntent
        signInLauncher.launch(signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                navigateToDiscoverFragment()
            } else {
                Toast.makeText(requireContext(), "Problem signing in", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun navigateToForgotPassword() {
            val forgotPasswordFragment = ForgotPasswordFragment()
            requireActivity().supportFragmentManager.beginTransaction().apply {
                replace(R.id.fragment_container, forgotPasswordFragment)
                commit()
            }
    }
    private fun isInternetAvailable(): Boolean {
        val connectivityManager =
            requireContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCapabilities = connectivityManager.activeNetwork ?: return false
        val actNw = connectivityManager.getNetworkCapabilities(networkCapabilities) ?: return false
        return actNw.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
