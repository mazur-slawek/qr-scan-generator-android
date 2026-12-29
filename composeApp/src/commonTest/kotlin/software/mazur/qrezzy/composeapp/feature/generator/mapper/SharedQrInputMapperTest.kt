package software.mazur.qrezzy.composeapp.feature.generator.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedWifiEncryption
import software.mazur.qrezzy.domain.qr.model.QrType

class SharedQrInputMapperTest {
    @Test
    fun `should map qr inputs to qr types`() {
        assertEquals(QrType.TEXT, SharedQrInput.Text().toQrType())
        assertEquals(QrType.URL, SharedQrInput.Url().toQrType())
        assertEquals(QrType.PHONE, SharedQrInput.Phone().toQrType())
        assertEquals(QrType.EMAIL, SharedQrInput.Email().toQrType())
        assertEquals(QrType.WIFI, SharedQrInput.Wifi().toQrType())
        assertEquals(QrType.CONTACT, SharedQrInput.Contact().toQrType())
        assertEquals(QrType.SMS, SharedQrInput.Sms().toQrType())
        assertEquals(QrType.GEO_LOCATION, SharedQrInput.GeoLocation().toQrType())
    }

    @Test
    fun `should map text input to trimmed content`() {
        val input = SharedQrInput.Text(text = "  Hello QREZZY  ")
        assertEquals("Hello QREZZY", input.toQrContent())
    }

    @Test
    fun `should map url input to trimmed content`() {
        val input = SharedQrInput.Url(url = "  https://qrezzy.app  ")
        assertEquals("https://qrezzy.app", input.toQrContent())
    }

    @Test
    fun `should map phone input to tel content`() {
        val input = SharedQrInput.Phone(phoneNumber = "  +48123456789  ")
        assertEquals("tel:+48123456789", input.toQrContent())
    }

    @Test
    fun `should return empty content for blank phone input`() {
        val input = SharedQrInput.Phone(phoneNumber = "   ")
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should map email input to MATMSG content`() {
        val input = SharedQrInput.Email(email = " contact@qrezzy.app ", subject = " Hello ", body = " Body ")
        assertEquals("MATMSG:TO:contact@qrezzy.app;SUB:Hello;BODY:Body;;", input.toQrContent())
    }

    @Test
    fun `should escape special characters in email subject and body`() {
        val input = SharedQrInput.Email(email = "a@b.com", subject = """Re: a;b\c""", body = "Line: 1;2")
        assertEquals("""MATMSG:TO:a@b.com;SUB:Re\: a\;b\\c;BODY:Line\: 1\;2;;""", input.toQrContent())
    }

    @Test
    fun `should return empty content for blank email input`() {
        val input = SharedQrInput.Email(email = " ")
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should map email input with empty subject and body`() {
        val input = SharedQrInput.Email(email = " contact@test.com ", subject = " ", body = " ")
        assertEquals("MATMSG:TO:contact@test.com;SUB:;BODY:;;", input.toQrContent())
    }

    @Test
    fun `should map wifi input with WPA encryption`() {
        val input = SharedQrInput.Wifi(
            ssid = " TEST ",
            password = " password ",
            encryption = SharedWifiEncryption.WPA,
            hidden = false
        )
        assertEquals("WIFI:T:WPA;S:TEST;P:password;H:false;;", input.toQrContent())
    }

    @Test
    fun `should map wifi input with WEP encryption`() {
        val input = SharedQrInput.Wifi(
            ssid = " Home ",
            password = " 12345 ",
            encryption = SharedWifiEncryption.WEP,
            hidden = false
        )
        assertEquals("WIFI:T:WEP;S:Home;P:12345;H:false;;", input.toQrContent())
    }

    @Test
    fun `should map wifi input without password for none encryption`() {
        val input = SharedQrInput.Wifi(
            ssid = "TEST",
            password = "password",
            encryption = SharedWifiEncryption.NONE,
            hidden = true
        )
        assertEquals("WIFI:T:nopass;S:TEST;H:true;;", input.toQrContent())
    }

    @Test
    fun `should map wifi input with NONE encryption without password`() {
        val input = SharedQrInput.Wifi(
            ssid = " Net work ",
            password = " ignored ",
            encryption = SharedWifiEncryption.NONE,
            hidden = false
        )
        assertEquals("WIFI:T:nopass;S:Net work;H:false;;", input.toQrContent())
    }

    @Test
    fun `should escape special characters in wifi content`() {
        val input = SharedQrInput.Wifi(
            ssid = " Home;WiFi:Main ",
            password = """ pa\ss;word:123 """,
            encryption = SharedWifiEncryption.WPA,
            hidden = true
        )
        assertEquals("""WIFI:T:WPA;S:Home\;WiFi\:Main;P:pa\\ss\;word\:123;H:true;;""", input.toQrContent())
    }

    @Test
    fun `should return empty content for blank wifi ssid`() {
        val input = SharedQrInput.Wifi(ssid = " ")
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should return empty content for empty contact input`() {
        val input = SharedQrInput.Contact()
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should map contact input with first name and last name`() {
        val input = SharedQrInput.Contact(firstName = " Sławek ", lastName = " Mazur ")
        assertEquals(
            """
        BEGIN:VCARD
        VERSION:3.0
        N:Mazur;Sławek
        FN:Sławek Mazur
        END:VCARD

            """.trimIndent(),
            input.toQrContent()
        )
    }

    @Test
    fun `should map contact input with only phone`() {
        val input = SharedQrInput.Contact(phone = " +48123456789 ")
        assertEquals(
            """
        BEGIN:VCARD
        VERSION:3.0
        N:;
        FN:
        TEL:+48123456789
        END:VCARD

            """.trimIndent(),
            input.toQrContent()
        )
    }

    @Test
    fun `should map sms input with message`() {
        val input = SharedQrInput.Sms(phoneNumber = " +48123456789 ", message = " TEST ")
        assertEquals("sms:+48123456789?body=TEST", input.toQrContent())
    }

    @Test
    fun `should map sms input without message`() {
        val input = SharedQrInput.Sms(phoneNumber = "+48123456789", message = " ")
        assertEquals("sms:+48123456789", input.toQrContent())
    }

    @Test
    fun `should return empty content for blank sms phone`() {
        val input = SharedQrInput.Sms(phoneNumber = " ")
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should encode sms body with spaces and special characters`() {
        val input = SharedQrInput.Sms(
            phoneNumber = " +48123456789 ",
            message = " QREZZY TEST? a=1&b=2 "
        )
        assertEquals("sms:+48123456789?body=QREZZY+TEST%3F+a%3D1%26b%3D2", input.toQrContent())
    }

    @Test
    fun `should encode sms body with utf8 non ascii characters`() {
        val input = SharedQrInput.Sms(
            phoneNumber = "+48123456789",
            message = "Zażółć"
        )
        assertEquals("sms:+48123456789?body=Za%C5%BC%C3%B3%C5%82%C4%87", input.toQrContent())
    }

    @Test
    fun `should map geo location input`() {
        val input = SharedQrInput.GeoLocation(latitude = " 52.4064 ", longitude = " 16.9252 ")
        assertEquals("geo:52.4064,16.9252", input.toQrContent())
    }

    @Test
    fun `should return empty content when geo latitude is blank`() {
        val input = SharedQrInput.GeoLocation(latitude = " ", longitude = "16.9252")
        assertEquals("", input.toQrContent())
    }

    @Test
    fun `should return empty content when geo longitude is blank`() {
        val input = SharedQrInput.GeoLocation(latitude = "52.4064", longitude = " ")
        assertEquals("", input.toQrContent())
    }
}
