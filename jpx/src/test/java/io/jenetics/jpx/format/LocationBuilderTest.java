/*
 * Java GPX Library (@__identifier__@).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.jenetics.jpx.format;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import java.text.ParsePosition;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class LocationBuilderTest {

	@Test(dataProvider = "invalidCoordinates")
	public void validateAccumulatedCoordinate(
		final String coordinate,
		final double degrees,
		final double minutes,
		final double seconds,
		final String text
	) {
		final var builder = new LocationBuilder();
		if (coordinate.equals("Latitude")) {
			builder.addLatitude(degrees);
			builder.addLatitudeMinute(minutes);
			builder.addLatitudeSecond(seconds);
		} else {
			builder.addLongitude(degrees);
			builder.addLongitudeMinute(minutes);
			builder.addLongitudeSecond(seconds);
		}

		final var pos = new ParsePosition(text.length());
		final var error = expectThrows(
			ParseException.class, () -> builder.build(text, pos)
		);
		assertTrue(error.getMessage().startsWith(coordinate + " "));
		assertEquals(pos.getIndex(), text.length());
		assertEquals(pos.getErrorIndex(), text.length());
	}

	@DataProvider
	public Object[][] invalidCoordinates() {
		return new Object[][] {
			{"Latitude", 90, 0.001, 0, "+9000.001"},
			{"Latitude", -90, 0, 0.01, "-900000.01"},
			{"Longitude", 180, 0, 0.01, "+1800000.01"},
			{"Longitude", -180, 0.001, 0, "-18000.001"},
			{"Latitude", Double.NaN, 0, 0, "NaN"},
			{"Longitude", Double.NEGATIVE_INFINITY, 0, 0, "-Infinity"}
		};
	}
}
