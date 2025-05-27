/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.widget.Toast
import com.google.firebase.firestore.FirebaseFirestore

class ErrorAndValidation {
    // A function to wrap catchError() so that I can use the private function inside another class
    fun checkCodeForError(checkedCode: () -> Unit) {
        catchError(checkedCode)
    }
    // catchError uses a lamda expression to perform operations on a block of code
    private fun catchError(checkedCode: () -> Unit) {
        try {
            checkedCode()
        } catch (e: Exception) {
            Toast.makeText(MainActivity(), "An error occurred: ${e.message}", Toast.LENGTH_SHORT)
                .show()

            // Log the error to Firebase Firestore
            val db = FirebaseFirestore.getInstance()
            val errorLog = hashMapOf(
                "error_message" to e.message,
                "timestamp" to System.currentTimeMillis()
            )

            // Assuming you have an "errors" collection and want to create a new document for each error
            db.collection("errors").add(errorLog)
                .addOnSuccessListener { documentReference ->
                    // Successfully logged error to Firestore
                }
                .addOnFailureListener { e ->
                    // Failed to log error to Firestore
                    Toast.makeText(
                        MainActivity(),
                        "Failed to log error to Firestore: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    logErrorToFirebase(e.message ?: "Unknown error")
                }
        }
    }

    fun validateInput(inputType: String, inputValue: String): Boolean {
        val regexPattern = when (inputType) {
            "Username" -> "^[a-zA-Z0-9_]{3,15}$" // Username: 3-15 characters, letters, numbers, and underscores
            "E-mail" -> "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$" // Standard email pattern
            "Password" -> "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{8,}$" // Password: Min 8 chars, 1 digit, 1 lower, 1 upper, 1 special char, no spaces
            "First Name", "Last Name" -> "^[a-zA-Z]{2,25}$" // First and Last Name: 2-25 characters, letters only
            "Search Query" -> "^[a-zA-Z0-9 ]{0,100}$" // Search Query: 0-100 characters, letters, numbers, and spaces
            "Number" -> "^[0-9]{1,100}$" // Title text characters, letter numbers, and spaces from 1-50
            "Title" -> "^[\\d\\s\\w\\W]{10,100}$" // Title text characters, letter numbers, and spaces up to 50 characters
            "General Text" -> "^[\\d\\s\\w\\W]{10,500}$" // General text characters, letters, numbers, and spaces up to 500 characters
            "Chat Text" -> "^[\\d\\s\\w\\W]{1,5000}$" // Chat message must have at least one character
            "Profile Image URL" -> "^https?://.*\\.(?:png|jpg|jpeg|gif|bmp)$" // Profile image URL pattern
            "Double" -> "^[-+]?[0-9]*\\.?[0-9]+([eE][-+]?[0-9]+)?$"
            else -> return false // Unknown input type
        }
        val regex = Regex(regexPattern)
        return regex.matches(inputValue)
    }

    // Log errors to Firebase Firestore
    private fun logErrorToFirebase(errorMessage: String) {
        val db = FirebaseFirestore.getInstance()
        val errorLog = hashMapOf(
            "error_message" to errorMessage,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("errors").add(errorLog)
            .addOnSuccessListener {
                // Optionally handle success, e.g., logging to console or no operation
            }
            .addOnFailureListener { e ->
                Toast.makeText(MainActivity(), "Failed to log error to Firestore: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    // Function to sanitize strings
    fun sanitizeString(input: String): String {
        // Remove leading and trailing whitespace
        var sanitizedString = input.trim()

        // Remove any HTML tags
        sanitizedString = sanitizedString.replace("<.*?>".toRegex(), "")

        // Remove any backslashes
        sanitizedString = sanitizedString.replace("\\", "")

        // Remove any single quotes
        sanitizedString = sanitizedString.replace("'", "")

        // Remove any double quotes
        sanitizedString = sanitizedString.replace("\"", "")

        // Remove any semicolons
        sanitizedString = sanitizedString.replace(";", "")

        // Remove any SQL keywords
        val sqlKeywords = arrayOf("SELECT", "INSERT", "UPDATE", "DELETE", "DROP", "ALTER", "CREATE", "TABLE", "FROM", "WHERE")
        for (keyword in sqlKeywords) {
            sanitizedString = sanitizedString.replace(keyword, "", ignoreCase = true)
        }

        return sanitizedString
    }

}