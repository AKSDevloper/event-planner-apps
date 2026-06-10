package com.example.eventadmin

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.*
import java.util.ArrayList

class CompletedActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var masterBookingsContainer: LinearLayout
    private val globalCloudServices = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_completed)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootAdminDetailsLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        masterBookingsContainer = findViewById(R.id.masterBookingsContainer)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val passedServices = intent.getStringArrayListExtra("CLOUD_SERVICES")
        if (passedServices != null) globalCloudServices.addAll(passedServices)

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference
        streamCompletedBookingsOnly()
    }

    private fun streamCompletedBookingsOnly() {
        databaseReference.child("bookings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                masterBookingsContainer.removeAllViews()

                if (snapshot.exists() && snapshot.hasChildren()) {
                    val inflater = LayoutInflater.from(this@CompletedActivity)

                    for (bookingSnapshot in snapshot.children) {
                        val status = bookingSnapshot.child("status").getValue(String::class.java) ?: "pending"

                        if (status.lowercase() != "vendor_accepted" && status.lowercase() != "approved" && status.lowercase() != "completed") {
                            continue
                        }

                        val bookingId = bookingSnapshot.key ?: continue
                        val eventName = bookingSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                        val clientUser = bookingSnapshot.child("username").getValue(String::class.java) ?: "-"
                        val totalPrice = bookingSnapshot.child("price").getValue()?.toString() ?: "0"

                        // Fetch metrics matching exact Firebase keys
                        val date = bookingSnapshot.child("eventDate").getValue(String::class.java) ?: "-"
                        val location = bookingSnapshot.child("eventLocation").getValue(String::class.java) ?: "-"
                        val guests = bookingSnapshot.child("expectedGuests").getValue()?.toString() ?: bookingSnapshot.child("guests").getValue()?.toString() ?: "-"
                        val budget = bookingSnapshot.child("budgetRange").getValue(String::class.java) ?: "-"
                        val phone = bookingSnapshot.child("clientPhone").getValue(String::class.java) ?: "-"
                        val email = bookingSnapshot.child("clientEmail").getValue(String::class.java) ?: "-"
                        val theme = bookingSnapshot.child("theme").getValue(String::class.java) ?: "-"

                        val viewItem = inflater.inflate(R.layout.item_booking_card, masterBookingsContainer, false)

                        // Base view mapping configurations
                        val txtEventName = viewItem.findViewById<TextView>(R.id.cardEventName)
                        val txtHeaderStatus = viewItem.findViewById<TextView>(R.id.cardHeaderStatus)
                        val txtBookingId = viewItem.findViewById<TextView>(R.id.cardBookingId)
                        val txtClientUsername = viewItem.findViewById<TextView>(R.id.cardClientUsername)
                        val txtTotalPrice = viewItem.findViewById<TextView>(R.id.cardTotalPrice)
                        val cardStatusBadge = viewItem.findViewById<CardView>(R.id.cardStatusBadge)
                        val cardBtnAction = viewItem.findViewById<TextView>(R.id.cardBtnAction)

                        // Map target labels matching the true booking card XML structure layout
                        val txtEventDate = viewItem.findViewById<TextView>(R.id.cardEventDate)
                        val txtEventLocation = viewItem.findViewById<TextView>(R.id.cardEventLocation)
                        val txtGuests = viewItem.findViewById<TextView>(R.id.cardGuests)
                        val txtBudget = viewItem.findViewById<TextView>(R.id.cardBudget)
                        val txtPhone = viewItem.findViewById<TextView>(R.id.cardPhone)
                        val txtEmail = viewItem.findViewById<TextView>(R.id.cardEmail)
                        val txtTheme = viewItem.findViewById<TextView>(R.id.cardTheme)

                        // 🛠️ GET SERVICES CONTAINER VIEW FROM LAYOUT
                        val cardServicesContainer = viewItem.findViewById<LinearLayout>(R.id.cardServicesContainer)

                        // Assign strings directly into views
                        txtEventName.text = eventName.uppercase()
                        txtBookingId.text = bookingId
                        txtClientUsername.text = clientUser
                        txtTotalPrice.text = "Total: ₹$totalPrice"

                        txtEventDate.text = date
                        txtEventLocation.text = location
                        txtGuests.text = guests
                        txtBudget.text = budget
                        txtPhone.text = "Phone: $phone"
                        txtEmail.text = "Email: $email"
                        txtTheme.text = "Theme: $theme"

                        // 🚀 LOOP AND INJECT SERVICES INTO THE GRAY VIEW CONTAINER
                        if (cardServicesContainer != null) {
                            cardServicesContainer.removeAllViews()
                            val allottedVendorsSnapshot = bookingSnapshot.child("allottedVendors")

                            if (allottedVendorsSnapshot.exists() && allottedVendorsSnapshot.hasChildren()) {
                                for (serviceChild in allottedVendorsSnapshot.children) {
                                    val serviceCategory = serviceChild.key ?: "Service"
                                    val assignedVendor = serviceChild.getValue(String::class.java) ?: "None"

                                    // Create a clean layout text row for each assigned vendor task
                                    val txtServiceRow = TextView(this@CompletedActivity).apply {
                                        text = "$serviceCategory: $assignedVendor"
                                        textSize = 12f
                                                setTextColor(Color.parseColor("#424242"))
                                        setTypeface(null, Typeface.BOLD)
                                        setPadding(4, 4, 4, 4)
                                    }
                                    cardServicesContainer.addView(txtServiceRow)
                                }
                            } else {
                                // Fallback line if no vendors are assigned yet
                                val txtNoServices = TextView(this@CompletedActivity).apply {
                                    text = "No services assigned"
                                    textSize = 12f
                                            setTextColor(Color.parseColor("#9E9E9E"))
                                    setPadding(4, 4, 4, 4)
                                }
                                cardServicesContainer.addView(txtNoServices)
                            }
                        }

                        // Allotted Status Badge Layout Style Configs
                        txtHeaderStatus.text = "✓ ALLOTTED"
                        txtHeaderStatus.setTextColor(Color.parseColor("#2E7D32"))
                        cardStatusBadge.setCardBackgroundColor(Color.parseColor("#E8F5E9"))

                        cardBtnAction.text = "ALLOW CHANGES / EDIT ALLOTMENTS"
                        cardBtnAction.setBackgroundColor(Color.parseColor("#00796B"))

                        cardBtnAction.setOnClickListener {
                            val intent = Intent(this@CompletedActivity, AllotmentActivity::class.java).apply {
                                putExtra("BOOKING_ID", bookingId)
                                putStringArrayListExtra("CLOUD_SERVICES", globalCloudServices)
                            }
                            startActivity(intent)
                        }
                        masterBookingsContainer.addView(viewItem)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}