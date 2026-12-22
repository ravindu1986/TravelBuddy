package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.TourPlanningRepository
import com.example.domain.model.PlaceGeoPoint
import com.example.domain.model.VisitingPlace
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `google maps directions url includes origin waypoints and destination`() {
    val places = listOf(
      VisitingPlace(1L, 1L, "Colombo", 0, 0, "", 0),
      VisitingPlace(2L, 1L, "Kandy", 1, 1, "", 1),
      VisitingPlace(3L, 1L, "Ella", 2, 2, "", 2)
    )
    val geoMap = mapOf(
      1L to PlaceGeoPoint(1L, "Colombo", "Colombo", 6.9271, 79.8612),
      2L to PlaceGeoPoint(2L, "Kandy", "Kandy", 7.2906, 80.6337),
      3L to PlaceGeoPoint(3L, "Ella", "Ella", 6.8667, 81.0466)
    )
    val url = TourPlanningRepository.buildGoogleMapsDirectionsUrl(places, geoMap)
    assertNotNull(url)
    assertTrue(url!!.contains("https://www.google.com/maps/dir/?api=1"))
    assertTrue(url.contains("origin="))
    assertTrue(url.contains("destination="))
    assertTrue(url.contains("waypoints="))
    assertTrue(url.contains("travelmode=driving"))
  }
}
