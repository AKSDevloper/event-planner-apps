package com.example.eventplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.eventplanner.databinding.ActivityLoginBinding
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

        // Ensure this matches the path used in SignupActivity ("users")
        // If your database is not in the US region, use: 
        // FirebaseDatabase.getInstance("YOUR_DATABASE_URL").getReference("users")
        databaseReference = FirebaseDatabase.getInstance().getReference("users")

        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val isLoggedIn = sharedPreferences.getBoolean("IS_LOGGED_IN", false)

        if (isLoggedIn) {
            val savedUsername = sharedPreferences.getString("USER_NAME", "")
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("USER_NAME", savedUsername)
            startActivity(intent)
            finish()
            return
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
            val intent = Intent(this, SignupAcitivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginUser(username: String, password: String) {
        databaseReference.orderByChild("username").equalTo(username)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(dataSnapshot: DataSnapshot) {
                    if (dataSnapshot.exists()) {
                        var found = false
                        for (userSnapshot in dataSnapshot.children) {
                            val dbPassword = userSnapshot.child("password").getValue(String::class.java)

                            if (dbPassword == password) {
                                found = true
                                Toast.makeText(this@LoginActivity, "Login Successful", Toast.LENGTH_SHORT).show()

                                val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                                val editor = sharedPreferences.edit()
                                editor.putBoolean("IS_LOGGED_IN", true)
                                editor.putString("USER_NAME", username)
                                editor.apply()

                                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                                intent.putExtra("USER_NAME", username)
                                startActivity(intent)
                                finish()
                                break
                            }
                        }
                        if (!found) {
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
}
