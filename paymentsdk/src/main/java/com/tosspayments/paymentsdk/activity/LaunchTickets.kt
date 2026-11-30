package com.tosspayments.paymentsdk.activity

import android.content.Intent
import java.util.Collections
import java.util.UUID

internal object LaunchTickets {
    private const val EXTRA_TICKET = "extraTossPaymentsLaunchTicket"

    private val issued: MutableSet<String> = Collections.synchronizedSet(HashSet())

    fun attach(intent: Intent): Intent {
        val ticket = UUID.randomUUID().toString()
        issued.add(ticket)
        return intent.putExtra(EXTRA_TICKET, ticket)
    }

    fun admits(intent: Intent?, restored: Boolean): Boolean {
        val ticket = intent?.getStringExtra(EXTRA_TICKET)
        return restored || (ticket != null && issued.remove(ticket))
    }
}
