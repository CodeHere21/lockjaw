package app.lockjaw

import app.lockjaw.data.Password
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordTest {
    @Test fun verifiesOnlyTheRightPassword() {
        val stored = Password.hash("hunter22")
        assertTrue(Password.verify("hunter22", stored))
        assertFalse(Password.verify("hunter23", stored))
        assertFalse(Password.verify("", stored))
        assertFalse(stored.contains("hunter22"))
    }

    @Test fun saltsEachHash() {
        assertNotEquals(Password.hash("same"), Password.hash("same"))
    }

    @Test fun rejectsGarbage() {
        assertFalse(Password.verify("x", "nonsense"))
        assertFalse(Password.verify("x", "1:!!:!!"))
    }
}
