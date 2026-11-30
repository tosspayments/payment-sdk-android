package com.tosspayments.paymentsdk.activity

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LaunchTicketsTest {
    @Test
    fun `intent the SDK prepared is admitted`() {
        assertTrue(LaunchTickets.admits(LaunchTickets.attach(Intent()), restored = false))
    }

    @Test
    fun `intent without a ticket is not admitted`() {
        assertFalse(LaunchTickets.admits(Intent(), restored = false))
        assertFalse(LaunchTickets.admits(null, restored = false))
    }

    @Test
    fun `intent with a ticket the SDK did not issue is not admitted`() {
        val intent = Intent().putExtra("extraTossPaymentsLaunchTicket", "00000000-0000-0000-0000-000000000000")

        assertFalse(LaunchTickets.admits(intent, restored = false))
    }

    @Test
    fun `ticket admits once`() {
        val intent = LaunchTickets.attach(Intent())

        assertTrue(LaunchTickets.admits(intent, restored = false))
        assertFalse(LaunchTickets.admits(Intent(intent), restored = false))
    }

    @Test
    fun `each prepared intent gets its own ticket`() {
        val first = LaunchTickets.attach(Intent())
        val second = LaunchTickets.attach(Intent())

        assertTrue(LaunchTickets.admits(first, restored = false))
        assertTrue(LaunchTickets.admits(second, restored = false))
    }

    @Test
    fun `restored activity is admitted with its used ticket`() {
        val intent = LaunchTickets.attach(Intent())
        LaunchTickets.admits(intent, restored = false)

        assertTrue(LaunchTickets.admits(intent, restored = true))
    }
}
