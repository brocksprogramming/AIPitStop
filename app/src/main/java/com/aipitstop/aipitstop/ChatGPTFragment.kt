package com.aipitstop.aipitstop

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.ChatgptChatLayoutBinding
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.google.firebase.auth.FirebaseAuth

class ChatGPTFragment : Fragment() {
    private lateinit var viewModel: ChatGPTViewModel
    private lateinit var adapter: ChatGPTMessageAdapter
    private lateinit var billingClient: BillingClient
    private val productIds = listOf("one_million_tokens", "two_million_tokens")
    private lateinit var binding: ChatgptChatLayoutBinding
    private val errorAndValidation = ErrorAndValidation()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = ChatgptChatLayoutBinding.inflate(inflater, container, false)
        val view = binding.root
        viewModel = ChatGPTViewModel(requireContext())
        isLoggedIn()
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
        val recyclerView = view.findViewById<RecyclerView>(R.id.tv_chat_messages)
        adapter = ChatGPTMessageAdapter(emptyList())
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        viewModel.chatMessagesLiveData.observe(viewLifecycleOwner) { messages ->
            adapter.setMessages(messages)
            recyclerView.scrollToPosition(adapter.itemCount - 1)
        }

        view.findViewById<Button>(R.id.btn_send).setOnClickListener {
            val message = view.findViewById<EditText>(R.id.et_message).text.toString()
            val maxPotentialTokenAmount: Long = estimateGptTokens(message).toLong() + 4000
            viewModel.fetchTokenAmount().observe(viewLifecycleOwner) { currentTokensInUserAccount ->
                if (message.isNotEmpty()) {
                    // Compares the current tokens with the maximum amount of tokens it would take for the message and response
                    if (currentTokensInUserAccount >= maxPotentialTokenAmount) {
                        viewModel.sendMessage(message)
                    } else {
                        Toast.makeText(context, "You do not have enough tokens", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "The prompt must not be empty.", Toast.LENGTH_SHORT).show()
                }
            }
            view.findViewById<EditText>(R.id.et_message).setText("")
        }

        // Initialize the BillingClient
        billingClient = BillingClient.newBuilder(requireContext())
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases()
            .build()

        // Start the billing connection
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {
                // Handle billing service disconnected
            }

            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    // Billing client is ready, query available products
                    queryAvailableProducts()
                }
            }
        })

        return view
    }

    private fun queryAvailableProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productIds.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).build() })
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && productDetailsList.isNotEmpty()) {
                // Map products to their IDs for easier access
                val productMap = productDetailsList.associateBy { it.productId }

                // Set up click listeners with the correct product
                binding.btnTokenOneMil.setOnClickListener {
                    productMap["one_million_tokens"]?.let { details ->
                        launchPurchaseFlow(details)
                    }
                }

                binding.btnTokenTwoMil.setOnClickListener {
                    productMap["two_million_tokens"]?.let { details ->
                        launchPurchaseFlow(details)
                    }
                }
            }
        }
        }

    private fun launchPurchaseFlow(productDetails: ProductDetails) {
        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .build()
        )
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()
        billingClient.launchBillingFlow(requireActivity(), billingFlowParams)
    }

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            // Handle user cancellation
        } else {
            // Handle other error cases
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            if (!purchase.isAcknowledged) {
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        // Grant the user the purchased tokens
                        for (productId in purchase.products) {
                            val tokensToAdd = getTokensForProduct(productId)
                            addTokensToUser(tokensToAdd)
                        }
                        // Consume the purchase (for consumable products)
                        consumePurchase(purchase)
                    }
                }
            }
        }
    }

    private fun consumePurchase(purchase: Purchase) {
        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.consumeAsync(consumeParams) { billingResult, purchaseToken ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                // Purchase consumed successfully
            }
        }
    }

    private fun getTokensForProduct(productId: String): Int {
        return when (productId) {
            "one_million_tokens" -> 1000000
            "two_million_tokens" -> 2000000
            // Add more cases for each product ID and its corresponding token count
            else -> 0
        }
    }

    private fun addTokensToUser(tokensToAdd: Int) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        currentUser?.let { user ->
            val userId = user.uid
            viewModel.addTokensToUser(userId, tokensToAdd)
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        // End the billing connection when the fragment is destroyed
        billingClient.endConnection()
    }

    fun estimateGptTokens(text: String): Int {
        // Average token length in characters (approximation)
        val avgTokenLength = 4.0

        // Estimate the number of tokens
        val estimatedTokens = text.length / avgTokenLength

        // Return the estimated token count as an integer
        return Math.ceil(estimatedTokens).toInt()
    }
    private fun backToDiscoverFragment() {
        // User is not logged in, navigate to the login fragment
        // Create an instance of the LoginFragment
        val discoverFragment = DiscoverFragment()
        // Use the supportFragmentManager to begin a transaction, replace the current fragment with LoginFragment
        // Make sure this code is executed within an activity context. If you're in a fragment, use requireActivity().supportFragmentManager
        requireActivity().supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, discoverFragment)
            addToBackStack(null) // Optional: Add this transaction to the back stack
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
                addToBackStack(null) // Optional: Add this transaction to the back stack
                commit()
            }
        } else {
            errorAndValidation.checkCodeForError { Throwable("User was not logged in.") }
            MainActivity().finish()
        }
    }
}