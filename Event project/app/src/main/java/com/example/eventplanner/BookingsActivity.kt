package com.example.eventplanner

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.database.*

class BookingsActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var activeBookingsContainer: LinearLayout
    private lateinit var completedBookingsContainer: LinearLayout
    private var currentUsername = "User"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bookings)

        activeBookingsContainer = findViewById(R.id.activeBookingsContainer)
        completedBookingsContainer = findViewById(R.id.completedBookingsContainer)

        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        currentUsername = sharedPreferences.getString("USER_NAME", "User") ?: "User"

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        loadAndFilterUserBookings()
    }

    private fun loadAndFilterUserBookings() {
        databaseReference.child("bookings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                activeBookingsContainer.removeAllViews()
                completedBookingsContainer.removeAllViews()

                if (snapshot.exists() && snapshot.hasChildren()) {
                    val inflater = LayoutInflater.from(this@BookingsActivity)

                    databaseReference.child("vendor_bookings").addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(vendorBookingsSnapshot: DataSnapshot) {

                            for (bookingSnapshot in snapshot.children) {
                                val username = bookingSnapshot.child("username").getValue(String::class.java) ?: ""
                                if (username != currentUsername) continue

                                val bookingId = bookingSnapshot.key ?: continue
                                val eventName = bookingSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                                val date = bookingSnapshot.child("eventDate").getValue(String::class.java) ?: "-"
                                val location = bookingSnapshot.child("eventLocation").getValue(String::class.java) ?: "-"
                                val totalPrice = bookingSnapshot.child("price").getValue()?.toString() ?: "0"
                                val globalStatus = bookingSnapshot.child("status").getValue(String::class.java) ?: "pending"

                                val allottedVendorsNode = bookingSnapshot.child("allottedVendors")
                                val expectedVendorsCount = allottedVendorsNode.childrenCount
                                var actualCompletedCount = 0

                                if (expectedVendorsCount > 0L) {
                                    for (serviceChild in allottedVendorsNode.children) {
                                        val serviceName = serviceChild.key ?: ""
                                        val assignedVendor = serviceChild.getValue(String::class.java) ?: ""
                                        val uniqueTaskKey = "${bookingId}_${serviceName}"

                                        val taskStatus = vendorBookingsSnapshot.child(assignedVendor)
                                            .child(uniqueTaskKey)
                                            .child("vendorAcceptanceStatus")
                                            .getValue(String::class.java) ?: "pending"

                                        if (taskStatus.lowercase().trim() == "completed" || globalStatus.lowercase() == "completed") {
                                            actualCompletedCount++
                                        }
                                    }
                                }

                                val isEventFullyCompleted = (expectedVendorsCount > 0L && actualCompletedCount >= expectedVendorsCount) || globalStatus.lowercase() == "completed"

                                val cardItemView = inflater.inflate(R.layout.item_client_booking_card, null)
                                val txtEventName = cardItemView.findViewById<TextView>(R.id.clientCardEventName)
                                val txtStatusText = cardItemView.findViewById<TextView>(R.id.clientCardStatusText)
                                val txtLogistics = cardItemView.findViewById<TextView>(R.id.clientCardLogisticsSubhead)
                                val txtPrice = cardItemView.findViewById<TextView>(R.id.clientCardPrice)
                                val clientStatusBadge = cardItemView.findViewById<CardView>(R.id.clientStatusBadge)
                                val clientCardPartnersContainer = cardItemView.findViewById<LinearLayout>(R.id.clientCardPartnersContainer)

                                txtEventName.text = eventName.lowercase()
                                txtLogistics.text = "$date | $location"
                                txtPrice.text = "Total Cost: ₹$totalPrice"

                                clientCardPartnersContainer.removeAllViews()
                                if (allottedVendorsNode.exists()) {
                                    for (vendorChild in allottedVendorsNode.children) {
                                        val serviceType = vendorChild.key ?: "Service"
                                        val vendorName = vendorChild.getValue(String::class.java) ?: "-"
                                        val txtPartnerRow = TextView(this@BookingsActivity).apply {
                                            text = "👤 Scope: Admin Assigned: $serviceType Field\n   Team: $vendorName"
                                            textSize = 12.5f
                                            setTextColor(Color.parseColor("#424242"))
                                            setPadding(0, 4, 0, 8)
                                        }
                                        clientCardPartnersContainer.addView(txtPartnerRow)
                                    }
                                }

                                if (isEventFullyCompleted) {
                                    txtStatusText.text = "COMPLETED"
                                    txtStatusText.setTextColor(Color.parseColor("#2E7D32"))
                                    clientStatusBadge.setCardBackgroundColor(Color.parseColor("#E8F5E9"))

                                    if (globalStatus.lowercase() != "completed") {
                                        databaseReference.child("bookings").child(bookingId).child("status").setValue("completed")
                                    }
                                    completedBookingsContainer.addView(cardItemView)
                                } else {
                                    txtStatusText.text = globalStatus.uppercase()
                                    txtStatusText.setTextColor(Color.parseColor("#E65100"))
                                    clientStatusBadge.setCardBackgroundColor(Color.parseColor("#FFF3E0"))

                                    cardItemView.setOnClickListener {
                                        val targetIntent = Intent(this@BookingsActivity, BookingActivity::class.java)
                                        targetIntent.putExtra("BOOKING_ID", bookingId)
                                        this@BookingsActivity.startActivity(targetIntent)
                                    }
                                    activeBookingsContainer.addView(cardItemView)
                                }
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {}
                    })
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}