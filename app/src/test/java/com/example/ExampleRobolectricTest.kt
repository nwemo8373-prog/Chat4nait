package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.QrCodec
import com.example.data.generateVeraUserCode
import com.example.data.sanitizeUsername
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesVeraNegm() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("VERA NEGM", context.getString(R.string.app_name))
    }

    @Test
    fun generatedUserCodeMatchesFormat() {
        val code = generateVeraUserCode()
        assertTrue("Expected VN-xxxxxx format, got $code", code.matches(Regex("^VN-[0-9]{6}$")))
    }

    @Test
    fun sanitizeUsernameStripsInvalidChars() {
        assertEquals("negm_2026", sanitizeUsername("  @Negm_2026!! "))
    }

    @Test
    fun qrCodecGeneratesValidBitmap() {
        val bmp = QrCodec.generateQrBitmap("veranegm://qr-login/test_session", sizePx = 180)
        assertEquals(180, bmp.width)
        assertEquals(180, bmp.height)
    }
}
