package com.example.eventplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var editProfileUsername: EditText
    private lateinit var editProfilePassword: EditText
    private lateinit var btnUpdateProfile: Button
    private lateinit var btnProfileLogout: Button

    private var sessionUserKey = "" // Unique child reference ID of the user inside DB

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Setup master data reference directory pointers branch
        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("users")

        editProfileUsername = findViewById(R.id.editProfileUsername)
        editProfilePassword = findViewById(R.id.editProfilePassword)
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile)
        btnProfileLogout = findViewById(R.id.btnProfileLogout)

        // Read active account username context value parameters from local storage
        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUsernameSession = sharedPreferences.getString("USER_NAME", "") ?: ""

        if (currentUsernameSession.isNotEmpty()) {
            editProfileUsername.setText(currentUsernameSession)
            fetchCurrentAccountSecretDetails(currentUsernameSession)
        }

        // Action Trigger to submit changed settings to cloud
        btnUpdateProfile.setOnClickListener {
            performCloudAccountUpdate(currentUsernameSession)
        }

        // Action Trigger to clear device traces and log out
        btnProfileLogout.setOnClickListener {
            val editor = sharedPreferences.edit()
            editor.putBoolean("IS_LOGGED_IN", false)
            editor.putString("USER_NAME", "")
            editor.apply()

            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    private fun fetchCurrentAccountSecretDetails(username: String) {
        databaseReference.orderByChild("username").equalTo(username)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists() && snapshot.hasChildren()) {
                        for (userChild in snapshot.children) {
                            sessionUserKey = userChild.key ?: ""
                            val currentPassword = userChild.child("password").getValue(String::class.java) ?: ""
                            editProfilePassword.setText(currentPassword)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun performCloudAccountUpdate(oldUsername: String) {
        val updatedUsername = editProfileUsername.text.toString().trim()
        val updatedPassword = editProfilePassword.text.toString().trim()

        if (updatedUsername.isEmpty() || updatedPassword.isEmpty()) {
            Toast.makeText(this, "Fields cannot be left blank", Toast.LENGTH_SHORT).show()
            return
        }

        if (sessionUserKey.isEmpty()) {
            Toast.makeText(this, "Session invalid. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }

        val updates = HashMap<String, Any>()
        updates["username"] = updatedUsername
        updates["password"] = updatedPassword

        // Push updates to the specific user node inside Firebase Realtime Database
        databaseReference.child(sessionUserKey).updateChildren(updates)
            .addOnSuccessListener {
                // Update local session preferences matching changes
                val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                sharedPreferences.edit().putString("USER_NAME", updatedUsername).apply()

                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Failed to update database profile: ${error.message}", Toast.LENGTH_SHORT).show()
            }
    }
}