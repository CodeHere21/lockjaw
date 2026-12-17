package app.lockjaw

import app.lockjaw.data.Domains
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainsTest {
    @Test fun normalizesWhatPeopleType() {
        assertEquals("ebay.com", Domains.normalize("ebay.com"))
        assertEquals("ebay.com", Domains.normalize("  https://www.eBay.com/deals?x=1 "))
        assertEquals("amazon.com", Domains.normalize("amazon"))
        assertEquals("amazon.co.uk", Domains.normalize("www.amazon.co.uk/"))
        assertEquals("shop.example.org", Domains.normalize("shop.example.org:443"))
    }

    @Test fun rejectsNonsense() {
        assertNull(Domains.normalize(""))
        assertNull(Domains.normalize("not a site"))
        assertNull(Domains.normalize("192.168.1.1"))
        assertNull(Domains.normalize("-bad-.com"))
    }

    @Test fun blocksSubdomainsButNotLookalikes() {
        val list = setOf("ebay.com")
        assertTrue(Domains.isBlocked("ebay.com", list))
        assertTrue(Domains.isBlocked("www.ebay.com", list))
        assertTrue(Domains.isBlocked("M.EBAY.COM.", list))
        assertFalse(Domains.isBlocked("notebay.com", list))
        assertFalse(Domains.isBlocked("ebay.com.evil.net", list))
        assertFalse(Domains.isBlocked("ebay.com", emptySet()))
    }
}
