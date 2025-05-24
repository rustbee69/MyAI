package com.myai.ui.auth

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.myai.R

/**
 * Helper class for handling Google Sign-In
 */
class GoogleAuthHelper(private val context: Context) {

    private val TAG = "GoogleAuthHelper"
    private lateinit var googleSignInClient: GoogleSignInClient

    /**
     * Initializes the Google Sign-In client
     */
    fun initGoogleSignIn() {
        try {
            Log.d(TAG, "Initializing Google Sign-In")
            
            // Get the web client ID string
            val webClientId = context.getString(R.string.default_web_client_id)
            Log.d(TAG, "Web Client ID: $webClientId")
            
            // Check if web client ID is a placeholder
            if (webClientId == "placeholder_web_client_id") {
                Log.e(TAG, "Web Client ID is still placeholder. google-services.json may be missing or not properly applied")
            }
            
            // Configure Google Sign-In
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            
            Log.d(TAG, "Google Sign-In options configured successfully")
            
            // Build Google Sign-In client
            googleSignInClient = GoogleSignIn.getClient(context, gso)
            Log.d(TAG, "Google Sign-In client created successfully")
            
            // Check for existing signed in account
            val account = GoogleSignIn.getLastSignedInAccount(context)
            if (account != null) {
                Log.d(TAG, "Found existing Google Sign-In account: ${account.email}")
            } else {
                Log.d(TAG, "No existing Google Sign-In account found")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Google Sign-In: ${e.message}", e)
        }
    }

    /**
     * Starts the Google Sign-In flow
     * @param launcher ActivityResultLauncher to handle the sign-in result
     */
    fun signIn(launcher: ActivityResultLauncher<Intent>) {
        try {
            Log.d(TAG, "Starting Google Sign-In flow")
            
            // Sign out first to ensure clean state and force account chooser
            googleSignInClient.signOut().addOnCompleteListener {
                Log.d(TAG, "Signed out previous Google account (if any)")
                
                // Create sign-in intent
                val signInIntent = googleSignInClient.signInIntent
                Log.d(TAG, "Launching Google Sign-In intent")
                launcher.launch(signInIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Google Sign-In: ${e.message}", e)
        }
    }

    /**
     * Handles the result from Google Sign-In
     * @param data Intent with sign-in result
     * @return Task with GoogleSignInAccount
     */
    fun handleSignInResult(data: Intent?): Task<GoogleSignInAccount> {
        Log.d(TAG, "Handling Google Sign-In result")
        if (data == null) {
            Log.e(TAG, "Sign-in intent data is null")
        }
        return GoogleSignIn.getSignedInAccountFromIntent(data)
    }

    /**
     * Process the sign-in task and extract the account
     * @param completedTask Task returned from handleSignInResult
     * @return GoogleSignInAccount if successful, null otherwise
     */
    fun getSignedInAccountFromTask(completedTask: Task<GoogleSignInAccount>): GoogleSignInAccount? {
        return try {
            val account = completedTask.getResult(ApiException::class.java)
            Log.d(TAG, "Successfully got Google account: ${account.email}, ID Token exists: ${account.idToken != null}")
            account
        } catch (e: ApiException) {
            // Log the error with status code
            Log.e(TAG, "Failed to get Google account, status code: ${e.statusCode}, message: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error getting Google account: ${e.message}", e)
            null
        }
    }

    /**
     * Signs out the current Google user
     */
    fun signOut() {
        try {
            Log.d(TAG, "Signing out Google user")
            googleSignInClient.signOut().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Google Sign-Out successful")
                } else {
                    Log.e(TAG, "Google Sign-Out failed: ${task.exception?.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during Google Sign-Out: ${e.message}", e)
        }
    }
}
