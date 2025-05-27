package com.aipitstop.aipitstop

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.RatingBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider

class GigCompletionFragment : Fragment() {
    private lateinit var viewModel: GigCompletionViewModel
    private var score: Double = 0.0
    private var magnitude: Double = 0.0


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.gig_completion_layout, container, false)
        viewModel = ViewModelProvider(this).get(GigCompletionViewModel::class.java)

        val userId = arguments?.getString("userId")
        val userName = arguments?.getString("userName")



        view.findViewById<Button>(R.id.btn_submit_review).setOnClickListener {
            val rating = view.findViewById<RatingBar>(R.id.rb_gig_rating).rating
            val rawComment = view.findViewById<EditText>(R.id.et_review_comment).text.toString()
            val validatedComment = ErrorAndValidation().validateInput("General Text", rawComment)
            val comment = ErrorAndValidation().sanitizeString(rawComment)
            if (userId != null && userName != null) {
                SentimentAnalyzer().analyzeSentiment(comment) { sentiment ->
                    if (sentiment != null) {
                        score = sentiment.score
                        magnitude = sentiment.magnitude
                        if (score >= -0.5 && magnitude <= 1.5) {
                            if (validatedComment) {
                                viewModel.submitReview(
                                    userId,
                                    userName,
                                    rating,
                                    comment
                                ) { success ->
                                    if (success) {
                                        Toast.makeText(
                                            context,
                                            "You have submitted a review successfully.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Something entered as a comment wasn't accepted. Letters, Numbers, Special Characters only.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            Toast.makeText(context, "This comment was flagged for improper sentiment.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        return view
    }
}