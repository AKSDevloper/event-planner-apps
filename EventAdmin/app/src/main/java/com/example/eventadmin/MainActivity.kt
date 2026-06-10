package com.example.eventadmin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.*
import java.util.ArrayList

class MainActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var bookingListView: ListView

    private val bookingIdList = ArrayList<String>()
    private val displayList = ArrayList<String>()
    private lateinit var listAdapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val mainRootView = findViewById<View>(R.id.rootMainLayout)
        if (mainRootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainRootView) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        bookingListView = findViewById(R.id.bookingListView)
        listAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        bookingListView.adapter = listAdapter

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        // Step 1: Query the entire live entries folder node path branch
        fetchAllBookingsList()

        // Step 2: Forward explicit row token parameters directly into your Details screen layout intent
        bookingListView.setOnItemClickListener { _, _, position, _ ->
            val selectedBookingId = bookingIdList[position]
            val intent = Intent(this, AdminActivity::class.java).apply {
                putExtra("TARGET_BOOKING_ID", selectedBookingId)
            }
            startActivity(intent)
        }
    }

    private fun fetchAllBookingsList() {
        databaseReference.child("bookings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                bookingIdList.clear()
                displayList.clear()

                if (snapshot.exists() && snapshot.hasChildren()) {
                    for (bookingSnapshot in snapshot.children) {
                        val key = bookingSnapshot.key ?: continue
                        val clientName = bookingSnapshot.child("username").getValue(String::class.java) ?: "Client"
                        val eventType = bookingSnapshot.child("eventName").getValue(String::class.java) ?: "Event"

                        bookingIdList.add(key)
                        displayList.add("${eventType.uppercase()} — ($clientName)\nID: $key")
                    }
                    listAdapter.notifyDataSetChanged()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Cloud pipeline dropped: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}