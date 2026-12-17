package app.lockjaw

import app.lockjaw.vpn.DnsPacket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DnsPacketTest {
    private fun dnsQuery(name: String, id: Int = 0x1234): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        out.write(byteArrayOf((id shr 8).toByte(), id.toByte(), 0x01, 0x00, 0, 1, 0, 0, 0, 0, 0, 1))
        for (label in name.split('.')) {
            out.write(label.length)
            out.write(label.toByteArray())
        }
        out.write(0)
        out.write(byteArrayOf(0, 1, 0, 1)) // A, IN
        out.write(byteArrayOf(0, 0, 41, 4, 0, 0, 0, 0, 0, 0, 0)) // EDNS OPT record
        return out.toByteArray()
    }

    private fun ipUdp(dns: ByteArray, dstPort: Int = 53): ByteArray {
        val total = 28 + dns.size
        val p = ByteArray(total)
        p[0] = 0x45; p[2] = (total shr 8).toByte(); p[3] = total.toByte(); p[8] = 64; p[9] = 17
        byteArrayOf(10, 111, 222.toByte(), 1).copyInto(p, 12)
        byteArrayOf(10, 111, 222.toByte(), 2).copyInto(p, 16)
        p[20] = 0xC3.toByte(); p[21] = 0x50 // source port 50000
        p[22] = (dstPort shr 8).toByte(); p[23] = dstPort.toByte()
        p[24] = ((8 + dns.size) shr 8).toByte(); p[25] = (8 + dns.size).toByte()
        dns.copyInto(p, 28)
        return p
    }

    @Test fun parsesQuery() {
        val packet = ipUdp(dnsQuery("www.Ebay.com"))
        val q = DnsPacket.parse(packet, packet.size)
        assertNotNull(q)
        q!!
        assertEquals("www.ebay.com", q.name)
        assertEquals(50000, q.srcPort)
        assertEquals(53, q.dstPort)
    }

    @Test fun ignoresNonDns() {
        val packet = ipUdp(dnsQuery("ebay.com"), dstPort = 443)
        assertNull(DnsPacket.parse(packet, packet.size))
        assertNull(DnsPacket.parse(ByteArray(10), 10))
    }

    @Test fun blockedResponseIsNxdomainWithSameIdAndQuestion() {
        val query = dnsQuery("ebay.com", id = 0xBEEF)
        val r = DnsPacket.blockedResponse(query)
        assertEquals(0xBE.toByte(), r[0]); assertEquals(0xEF.toByte(), r[1])
        assertEquals(0x81.toByte(), r[2]) // response + recursion desired
        assertEquals(3, r[3].toInt() and 0x0F) // NXDOMAIN
        assertEquals(1, r[5].toInt()) // one question
        assertEquals(0, r[11].toInt()) // no additional records
        assertEquals(12 + 10 + 4, r.size) // header + "\u0004ebay\u0003com\u0000" + type/class
        assertEquals("ebay.com", run { val copy = r.copyOf(); copy[2] = 1; copy[3] = 0; DnsPacket.questionName(copy) })
    }

    @Test fun replyGoesBackToSenderWithValidChecksum() {
        val packet = ipUdp(dnsQuery("ebay.com"))
        val q = DnsPacket.parse(packet, packet.size)!!
        val answer = byteArrayOf(1, 2, 3)
        val r = DnsPacket.reply(q, answer)
        assertArrayEquals(q.dstIp, r.copyOfRange(12, 16))
        assertArrayEquals(q.srcIp, r.copyOfRange(16, 20))
        assertEquals(53, ((r[20].toInt() and 0xFF) shl 8) or (r[21].toInt() and 0xFF))
        assertEquals(50000, ((r[22].toInt() and 0xFF) shl 8) or (r[23].toInt() and 0xFF))
        assertEquals(0, DnsPacket.checksum(r, 0, 20)) // a correct header sums to zero
        assertArrayEquals(answer, r.copyOfRange(28, r.size))
    }
}
