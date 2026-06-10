package com.example.eventpartners

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class PortfolioActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portfolio)

        // Get username passed from Signup or from session storage parameters
        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        var currentUsername = intent.getStringExtra("USER_NAME")

        if (currentUsername.isNullOrEmpty()) {
            currentUsername = sharedPreferences.getString("USER_NAME", "")
        }

        // FIXED: Explicitly targeting your correct live database server cluster instance URL
        val databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("partners")

        val etBusinessName = findViewById<EditText>(R.id.portfolioBusinessName)
        val etServices = findViewById<EditText>(R.id.portfolioServices)
        val etPhone = findViewById<EditText>(R.id.portfolioPhone)
        val etLocation = findViewById<EditText>(R.id.portfolioLocation)
        val btnSave = findViewById<Button>(R.id.btnSavePortfolio)

        btnSave.setOnClickListener {
            val businessName = etBusinessName.text.toString().trim()
            val services = etServices.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val location = etLocation.text.toString().trim()

            if (businessName.isEmpty() || services.isEmpty() || phone.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (currentUsername.isNullOrEmpty()) {
                Toast.makeText(this, "Session error. Please sign up again.", Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            val profileData = HashMap<String, Any>().apply {
                put("businessName", businessName)
                put("services", services)
                put("phone", phone)
                put("location", location)
                put("portfolioCompleted", true)
                put("adminApproved", false) // Reset/Set to false until Admin acts
            }

            // FIXED: Direct node targeting instead of complex child property index query filtering
            databaseReference.child(currentUsername).updateChildren(profileData)
                .addOnSuccessListener {
                    Toast.makeText(this, "Portfolio Saved! Please wait for Admin Approval.", Toast.LENGTH_LONG).show()

                    // Clear premature login state and return to Login route safely
                    sharedPreferences.edit().putBoolean("IS_LOGGED_IN", false).apply()

                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { exception ->
                    // Helps track exactly why the network connection or database rules fail
                    Toast.makeText(this, "Database update failed: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
}