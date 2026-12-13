package com.example

import com.example.data.BookingStatus
import com.example.data.DiagnosticCatalog
import com.example.data.UserRole
import com.example.ui.AuthValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun login_validation_catches_invalid_email_and_short_password() {
    val (emailErr, passErr) = AuthValidator.validateLogin("bad-email", "123")
    assertNotNull(emailErr)
    assertNotNull(passErr)

    val (validEmailErr, validPassErr) = AuthValidator.validateLogin("patient@asml.lab", "Secret@123")
    assertNull(validEmailErr)
    assertNull(validPassErr)
  }

  @Test
  fun registration_validation_checks_password_match_and_required_fields() {
    val mismatchErr = AuthValidator.validateRegistration(
      fullName = "Sara Khan",
      email = "sara@example.com",
      phone = "5551234567",
      address = "12 Pine Street, Downtown",
      age = "29",
      password = "Secret@1",
      confirmPassword = "Different@1",
    )
    assertNotNull(mismatchErr)

    val okErr = AuthValidator.validateRegistration(
      fullName = "Sara Khan",
      email = "sara@example.com",
      phone = "5551234567",
      address = "12 Pine Street, Downtown",
      age = "29",
      password = "Secret@1",
      confirmPassword = "Secret@1",
    )
    assertNull(okErr)
  }

  @Test
  fun booking_status_transitions_and_catalog_parameters_are_valid() {
    assertEquals(BookingStatus.APPROVED, BookingStatus.PENDING_APPROVAL.nextStep())
    assertEquals(BookingStatus.PHLEBOTOMIST_DISPATCHED, BookingStatus.APPROVED.nextStep())
    assertEquals(BookingStatus.SAMPLE_COLLECTED, BookingStatus.PHLEBOTOMIST_DISPATCHED.nextStep())
    assertEquals(BookingStatus.IN_LAB_TESTING, BookingStatus.SAMPLE_COLLECTED.nextStep())
    assertEquals(BookingStatus.REPORT_READY, BookingStatus.IN_LAB_TESTING.nextStep())
    assertNull(BookingStatus.REPORT_READY.nextStep())

    assertTrue(DiagnosticCatalog.tests.all { it.parameters.isNotEmpty() })
  }

  @Test
  fun role_permissions_grant_admin_access_to_owner_and_admin_only() {
    assertTrue(UserRole.OWNER.hasAdminAccess)
    assertTrue(UserRole.ADMIN.hasAdminAccess)
    assertFalse(UserRole.CUSTOMER.hasAdminAccess)
  }
}
