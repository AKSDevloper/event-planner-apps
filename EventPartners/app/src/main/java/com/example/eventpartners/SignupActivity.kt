package com.example.eventpartners

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class SignupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        // FIXED: Pointing directly to your active live database instance URL path
        val databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("partners")

        val signupUsername = findViewById<EditText>(R.id.signupUsername)
        val signupPassword = findViewById<EditText>(R.id.signupPassword)
        val signupButton = findViewById<Button>(R.id.signupButton)
        val loginRedirect = findViewById<TextView>(R.id.loginRedirect)

        signupButton.setOnClickListener {
            val username = signupUsername.text.toString().trim()
            val password = signupPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userPayload = HashMap<String, Any>().apply {
                put("username", username)
                put("password", password)
                put("portfolioCompleted", false)
                put("adminApproved", false)
            }

            // FIXED: Checking first if username already exists to prevent overriding accounts
            databaseReference.child(username).get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    Toast.makeText(this, "Username already exists. Please choose another.", Toast.LENGTH_SHORT).show()
                } else {
                    // FIXED: Replaced .push() with .child(username) to create a clean, predictable data tree path
                    databaseReference.child(username).setValue(userPayload).addOnSuccessListener {
                        Toast.makeText(this, "Account Created! Please complete your portfolio.", Toast.LENGTH_SHORT).show()

                        // Pass username directly to PortfolioActivity
                        val intent = Intent(this, PortfolioActivity::class.java)
                        intent.putExtra("USER_NAME", username)
                        startActivity(intent)
                        finish()
                    }.addOnFailureListener {
                        Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }.addOnFailureListener {
                Toast.makeText(this, "Database Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }

        loginRedirect.setOnClickListener {
            finish()
        }
    }
}