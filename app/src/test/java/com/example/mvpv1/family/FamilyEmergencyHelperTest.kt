package com.example.mvpv1.family

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FamilyEmergencyHelperTest {
    @Test fun familyContactRedactsPhoneInToString() {
        val contact = FamilyContact("09012345678", FamilyContact.METHOD_SMS)
        assertTrue(contact.hasNumber())
        assertFalse(contact.toString().contains("5678"))
        assertFalse(FamilyContact(null, FamilyContact.METHOD_LINE).hasNumber())
        assertFalse(FamilyContact("   ", FamilyContact.METHOD_LINE).hasNumber())
    }

    @Test fun dialSpecUsesActionDialAndTelScheme() {
        val spec = FamilyEmergencyHelper.buildDialSpec("+819012345678")
        assertEquals(Intent.ACTION_DIAL, spec.action)
        assertEquals("tel", spec.uriScheme)
        assertEquals("+819012345678", spec.uriPart)
        assertNull(spec.targetPackage)
        assertFalse(spec.toString().contains("5678"))
    }

    @Test fun messageSpecsTargetLineSmsAndWhatsAppWithoutWebUrls() {
        val text = "check message"
        val line = FamilyEmergencyHelper.buildMessageSpec(FamilyContact.METHOD_LINE, "09012345678", text)
        assertEquals(Intent.ACTION_SEND, line.action)
        assertEquals(FamilyEmergencyHelper.LINE_PACKAGE, line.targetPackage)
        assertEquals("text/plain", line.mimeType)
        assertEquals(Intent.EXTRA_TEXT, line.extraKey)
        assertEquals(text, line.extraText)

        val sms = FamilyEmergencyHelper.buildMessageSpec(FamilyContact.METHOD_SMS, "09012345678", text)
        assertEquals(Intent.ACTION_SENDTO, sms.action)
        assertEquals("smsto", sms.uriScheme)
        assertEquals("09012345678", sms.uriPart)
        assertEquals(FamilyEmergencyHelper.SMS_BODY_EXTRA, sms.extraKey)
        assertEquals(text, sms.extraText)

        val wa = FamilyEmergencyHelper.buildMessageSpec(FamilyContact.METHOD_WHATSAPP, "09012345678", text)
        assertEquals(Intent.ACTION_SEND, wa.action)
        assertEquals(FamilyEmergencyHelper.WHATSAPP_PACKAGE, wa.targetPackage)
        assertEquals("text/plain", wa.mimeType)
        assertEquals(Intent.EXTRA_TEXT, wa.extraKey)
        assertEquals(text, wa.extraText)

        val unknown = FamilyEmergencyHelper.buildMessageSpec(99, "09012345678", text)
        assertEquals(FamilyEmergencyHelper.LINE_PACKAGE, unknown.targetPackage)
    }

    @Test fun launchSpecToStringNeverLeaksPhoneOrText() {
        val secretText = "SECRET_SCAM_BODY_XYZ"
        val spec = FamilyEmergencyHelper.buildMessageSpec(FamilyContact.METHOD_SMS, "09098765432", secretText)
        assertFalse(spec.toString().contains("5432"))
        assertFalse(spec.toString().contains(secretText))
    }
}
