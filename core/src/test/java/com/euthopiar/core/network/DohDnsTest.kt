package com.euthopiar.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DohDnsTest {

    private val dohDns = DohDns()

    @Test
    fun parseDnsJson_extractsIpv4ARecordsWithoutReflection() {
        val payload = """
            {
              "Status": 0,
              "Answer": [
                { "name": "image.tmdb.org.", "type": 5, "TTL": 300, "data": "tmdb.cdn.net." },
                { "name": "tmdb.cdn.net.", "type": 1, "TTL": 300, "data": "104.16.61.155" },
                { "name": "tmdb.cdn.net.", "type": 1, "TTL": 300, "data": "104.16.62.155" }
              ]
            }
        """.trimIndent()

        val addresses = dohDns.parseDnsJson(payload, "image.tmdb.org")
        assertEquals(2, addresses.size)
        assertEquals("image.tmdb.org", addresses[0].hostName)
        assertEquals("104.16.61.155", addresses[0].hostAddress)
        assertEquals("104.16.62.155", addresses[1].hostAddress)
    }

    @Test
    fun parseDnsJson_returnsEmptyOnNonZeroStatusOrMalformedPayload() {
        val nxdomain = """{"Status":3,"Answer":[]}"""
        assertTrue(dohDns.parseDnsJson(nxdomain, "missing.invalid").isEmpty())
        assertTrue(dohDns.parseDnsJson("not-json", "missing.invalid").isEmpty())
    }

    @Test
    fun testLoopbackAddressesBypassDoh() {
        val localhostIps = dohDns.lookup("localhost")
        assertTrue("localhost must return loopback", localhostIps.any { it.isLoopbackAddress })

        val v4Loopback = dohDns.lookup("127.0.0.1")
        assertEquals(1, v4Loopback.size)
        assertEquals("127.0.0.1", v4Loopback[0].hostAddress)

        val v6Loopback = dohDns.lookup("::1")
        assertEquals(1, v6Loopback.size)
        assertTrue("::1 must be loopback", v6Loopback[0].isLoopbackAddress)

        val v6Bracketed = dohDns.lookup("[::1]")
        assertEquals(1, v6Bracketed.size)
        assertTrue("[::1] must be loopback", v6Bracketed[0].isLoopbackAddress)
    }

    @Test
    fun testBootstrapIpMapping() {
        val cfPrimary = dohDns.lookup("1.1.1.1")
        assertEquals("1.1.1.1", cfPrimary[0].hostAddress)

        val cfSecondary = dohDns.lookup("1.0.0.1")
        assertEquals("1.0.0.1", cfSecondary[0].hostAddress)

        val googlePrimary = dohDns.lookup("8.8.8.8")
        assertEquals("8.8.8.8", googlePrimary[0].hostAddress)

        val googleSecondary = dohDns.lookup("8.8.4.4")
        assertEquals("8.8.4.4", googleSecondary[0].hostAddress)

        val cfHost = dohDns.lookup("cloudflare-dns.com")
        assertEquals("1.1.1.1", cfHost[0].hostAddress)

        val googleHost = dohDns.lookup("dns.google")
        assertEquals("8.8.8.8", googleHost[0].hostAddress)
    }
}
