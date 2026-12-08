package com.example

import com.example.data.CountryCatalog
import com.example.model.countryCodeToFlagEmoji
import com.example.vpn.DnsPacketParser
import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsPacketParserTest {

    @Test
    fun parseAndBuildUdpDnsPacket_roundTripsCorrectly() {
        val fakeDnsQuery = byteArrayOf(0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00)
        val ipTotalLen = 20 + 8 + fakeDnsQuery.size
        val pkt = ByteBuffer.allocate(ipTotalLen)
        pkt.put(0x45.toByte())
        pkt.put(0x00.toByte())
        pkt.putShort(ipTotalLen.toShort())
        pkt.putShort(0)
        pkt.putShort(0)
        pkt.put(64.toByte())
        pkt.put(17.toByte()) // UDP
        pkt.putShort(0)
        pkt.put(byteArrayOf(10, 8, 0, 2))
        pkt.put(byteArrayOf(10, 8, 0, 1))
        pkt.putShort(51234.toShort())
        pkt.putShort(53.toShort())
        pkt.putShort((8 + fakeDnsQuery.size).toShort())
        pkt.putShort(0)
        pkt.put(fakeDnsQuery)

        val parsed = DnsPacketParser.parseUdpDnsQuery(pkt.array(), ipTotalLen)
        assertNotNull(parsed)
        assertEquals(51234, parsed!!.sourcePort)
        assertEquals(53, parsed.destinationPort)
        assertArrayEquals(fakeDnsQuery, parsed.dnsPayload)

        val fakeDnsResp = byteArrayOf(0x12, 0x34, 0x81.toByte(), 0x80.toByte())
        val responsePacket = DnsPacketParser.buildUdpDnsResponse(parsed, fakeDnsResp)
        assertEquals(20 + 8 + fakeDnsResp.size, responsePacket.size)
        // Verify swapped IP addresses: src = 10.8.0.1, dst = 10.8.0.2
        assertArrayEquals(byteArrayOf(10, 8, 0, 1), responsePacket.copyOfRange(12, 16))
        assertArrayEquals(byteArrayOf(10, 8, 0, 2), responsePacket.copyOfRange(16, 20))
    }

    @Test
    fun countryCatalog_coversGlobalRegionsAndFlagEmojis() {
        val servers = CountryCatalog.defaultServers(setOf("TR", "DE"))
        assertTrue(servers.size >= 60)
        val turkey = servers.firstOrNull { it.countryCode == "TR" }
        assertNotNull(turkey)
        assertTrue(turkey!!.isFavorite)
        assertEquals("\uD83C\uDDF9\uD83C\uDDF7", countryCodeToFlagEmoji("TR"))
    }
}
