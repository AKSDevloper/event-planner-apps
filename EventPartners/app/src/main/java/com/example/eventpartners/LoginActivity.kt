package com.example.eventpartners

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.eventpartners.databinding.ActivityLoginBinding
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var databaseReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Pointing directly to your active live database instance URL path
        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("partners")

        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val isLoggedIn = sharedPreferences.getBoolean("IS_LOGGED_IN", false)

        // Auto-login if session exists, skipping the approval block entirely
        if (isLoggedIn) {
            val savedUsername = sharedPreferences.getString("USER_NAME", "") ?: ""
            if (savedUsername.isNotEmpty()) {
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("USER_NAME", savedUsername)
                startActivity(intent)
                finish()
                return
            }
        }

        binding.loginButton.setOnClickListener {
            val username = binding.loginUsername.text.toString().trim()
            val password = binding.loginPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            } else {
                loginUser(username, password)
            }
        }

        binding.signupRedirect.setOnClickListener {
            val intent = Intent(this, SignupActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginUser(username: String, password: String) {
        // Look up the specific partner child directly by their username
        databaseReference.child(username).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val dbPassword = snapshot.child("password").getValue(String::class.java)

                    if (dbPassword == password) {
                        val portfolioCompleted = snapshot.child("portfolioCompleted").getValue(Boolean::class.java) ?: false

                        if (!portfolioCompleted) {
                            // If they skipped their portfolio layout setup during signup, send them back to complete it
                            saveUserSession(username)
                            val intent = Intent(this@LoginActivity, PortfolioActivity::class.java)
                            intent.putExtra("USER_NAME", username)
                            startActivity(intent)
                            finish()
                        } else {
                            // WORKALONG: Login is completely successful! They enter the dashboard immediately.
                            Toast.makeText(this@LoginActivity, "Login Successful", Toast.LENGTH_SHORT).show()
                            saveUserSession(username)

                            val intent = Intent(this@LoginActivity, MainActivity::class.java)
                            intent.putExtra("USER_NAME", username)
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        Toast.makeText(this@LoginActivity, "Incorrect Password", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@LoginActivity, "User does not exist", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@LoginActivity, "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun saveUserSession(username: String) {
        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        sharedPreferences.edit().apply {
            putBoolean("IS_LOGGED_IN", true)
            putString("USER_NAME", username)
            apply()
        }
    }
}